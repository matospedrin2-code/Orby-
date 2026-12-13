package com.example.speech

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "SpeechInputManager"

class SpeechInputManager(
    private val context: Context,
    private val onSpeechRecognized: (String) -> Unit,
    private val onListeningStarted: () -> Unit,
    private val onListeningEnded: () -> Unit,
    private val onRmsChanged: ((Float) -> Unit)? = null
) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var shouldKeepListening = false
    private val scope = CoroutineScope(Dispatchers.Main)
    private var restartJob: Job? = null
    private var muteRestoreJob: Job? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var lastPartialText: String = ""
    private var consecutiveSilentErrors = 0
    private val mutedStreamsByUs = mutableSetOf<Int>()

    /**
     * Quando em modo vigilância silenciosa, o microfone não ativa a interface visual para ruídos ambientes,
     * mas continua acordando se ouvir o nome do assistente.
     */
    var isVigilanceMode: Boolean = false

    init {
        initRecognizer()
    }

    private fun initRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.w(TAG, "SpeechRecognizer indisponível neste dispositivo.")
            return
        }

        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    lastPartialText = ""
                    if (!isVigilanceMode) {
                        onListeningStarted()
                    }
                }

                override fun onBeginningOfSpeech() {
                    consecutiveSilentErrors = 0
                    if (!isVigilanceMode) {
                        onListeningStarted()
                    }
                }

                override fun onRmsChanged(rmsdB: Float) {
                    onRmsChanged?.invoke(rmsdB)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                    if (!isVigilanceMode) {
                        onListeningEnded()
                    }
                }

                override fun onError(error: Int) {
                    isListening = false
                    val recoveredPartial = lastPartialText.trim()
                    lastPartialText = ""

                    if (!isVigilanceMode) {
                        onListeningEnded()
                    }

                    // Se o recognizer captou palavras parciais antes de encerrar por silêncio, entrega ao assistente!
                    if (recoveredPartial.length >= 2 &&
                        (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    ) {
                        consecutiveSilentErrors = 0
                        onSpeechRecognized(recoveredPartial)
                        return
                    }

                    if (!shouldKeepListening) return

                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            shouldKeepListening = false
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            try {
                                speechRecognizer?.cancel()
                            } catch (_: Exception) {}
                            scheduleRestart(900)
                        }
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            // Evita loop infinito de apito a cada 250ms quando o usuário não está falando
                            consecutiveSilentErrors++
                            if (consecutiveSilentErrors <= 2) {
                                scheduleRestart(1600)
                            } else {
                                // Entra em espera silenciosa até o usuário tocar no microfone novamente
                                shouldKeepListening = false
                            }
                        }
                        SpeechRecognizer.ERROR_CLIENT -> {
                            consecutiveSilentErrors++
                            if (consecutiveSilentErrors <= 2) {
                                scheduleRestart(1400)
                            } else {
                                shouldKeepListening = false
                            }
                        }
                        else -> {
                            consecutiveSilentErrors++
                            if (consecutiveSilentErrors <= 2) {
                                scheduleRestart(2000)
                            } else {
                                shouldKeepListening = false
                            }
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    consecutiveSilentErrors = 0
                    lastPartialText = ""
                    if (!isVigilanceMode) {
                        onListeningEnded()
                    }

                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val segment = matches?.firstOrNull { match ->
                        val m = match.lowercase()
                        m.contains("orby") || m.contains("orbi") || m.contains("orbe") || m.contains("robô") || m.contains("robo") ||
                            m.contains("nexus") || m.contains("nexos") || m.contains("nexo") ||
                            m.contains("aurora") || m.contains("sexta-feira") || m.contains("sexta feira") ||
                            m.contains("hora") || m.contains("conex") || m.contains("pesquis") ||
                            m.contains("música") || m.contains("musica") || m.contains("agenda") ||
                            m.contains("email") || m.contains("e-mail") || m.contains("tempo") || m.contains("clima")
                    } ?: matches?.firstOrNull() ?: ""

                    val trimmedSegment = segment.trim()
                    if (trimmedSegment.isNotBlank()) {
                        // Entrega imediatamente para não ser cancelada por reinícios do reconhecedor
                        onSpeechRecognized(trimmedSegment)
                    } else if (shouldKeepListening) {
                        scheduleRestart(1400)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        lastPartialText = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    /**
     * Inicia escuta contínua moderada (sem loop agressivo de apitos).
     */
    fun startContinuousListening() {
        consecutiveSilentErrors = 0
        shouldKeepListening = true
        startListeningOnce()
    }

    /**
     * Ativa escuta imediata quando o usuário toca no botão de microfone.
     */
    fun startManualListeningSession() {
        restartJob?.cancel()
        consecutiveSilentErrors = 0
        shouldKeepListening = true
        lastPartialText = ""
        if (isListening) {
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {}
            isListening = false
        }
        startListeningOnce()
    }

    private fun startListeningOnce() {
        if (isListening || !shouldKeepListening) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        if (speechRecognizer == null) {
            initRecognizer()
        }

        try {
            suppressSystemBeepTemporarily(550L)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2600L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
            }

            speechRecognizer?.startListening(intent)
            isListening = true
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao iniciar SpeechRecognizer", e)
            isListening = false
            restoreSystemBeepStreams()
            scheduleRestart(1500)
        }
    }

    fun pauseListening() {
        shouldKeepListening = false
        restartJob?.cancel()
        lastPartialText = ""
        try {
            suppressSystemBeepTemporarily(350L)
            speechRecognizer?.cancel()
        } catch (_: Exception) {}
        isListening = false
    }

    fun resumeListening() {
        consecutiveSilentErrors = 0
        shouldKeepListening = true
        scheduleRestart(450)
    }

    private fun scheduleRestart(delayMs: Long = 1400) {
        restartJob?.cancel()
        if (!shouldKeepListening) return
        restartJob = scope.launch {
            delay(delayMs)
            if (shouldKeepListening && !isListening) {
                startListeningOnce()
            }
        }
    }

    /**
     * Silencia temporariamente os fluxos de sistema/notificação ao redor do start/cancel do
     * SpeechRecognizer para eliminar o "apito" irritante sem afetar o STREAM_MUSIC (TTS e Música).
     */
    private fun suppressSystemBeepTemporarily(durationMs: Long) {
        val am = audioManager ?: return
        val beepStreams = intArrayOf(
            AudioManager.STREAM_SYSTEM,
            AudioManager.STREAM_NOTIFICATION
        )
        beepStreams.forEach { stream ->
            try {
                if (!am.isStreamMute(stream)) {
                    am.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, 0)
                    mutedStreamsByUs.add(stream)
                }
            } catch (_: SecurityException) {
                // Alguns aparelhos exigem acesso DND para mexer em STREAM_NOTIFICATION
            } catch (_: Exception) {}
        }

        muteRestoreJob?.cancel()
        muteRestoreJob = scope.launch {
            delay(durationMs)
            restoreSystemBeepStreams()
        }
    }

    private fun restoreSystemBeepStreams() {
        val am = audioManager ?: return
        val iterator = mutedStreamsByUs.iterator()
        while (iterator.hasNext()) {
            val stream = iterator.next()
            try {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0)
            } catch (_: Exception) {}
            iterator.remove()
        }
    }

    fun destroy() {
        shouldKeepListening = false
        restartJob?.cancel()
        muteRestoreJob?.cancel()
        restoreSystemBeepStreams()
        lastPartialText = ""
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {}
    }
}
