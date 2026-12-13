package com.example.speech

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Motor Acústico de Lip-Sync Sincronizado com a Sonoridade e Fonética Real das Palavras e Frases em Português.
 * Mapeia sílabas, vogais e consoantes em modulações labiais em tempo real (abre e fecha ritmado e expressivo).
 */
class AcousticLipSyncEngine {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var syncJob: Job? = null
    private var wordJob: Job? = null

    private val _mouthAmplitude = MutableStateFlow(0f)
    val mouthAmplitude: StateFlow<Float> = _mouthAmplitude.asStateFlow()

    private var currentText: String = ""
    private var currentSpeechRate: Float = 1.10f
    private var hasReceivedRangeCallback: Boolean = false

    data class PhoneticKeyframe(
        val targetAmplitude: Float,
        val durationMs: Long
    )

    /**
     * Prepara a fala do texto.
     */
    fun prepareText(text: String, speechRate: Float = 1.10f) {
        stopSpeaking()
        currentText = text.trim()
        currentSpeechRate = speechRate
        hasReceivedRangeCallback = false
    }

    /**
     * Inicia a reprodução labial sincronizada no exato instante em que o áudio do sintetizador TTS começa a tocar.
     */
    fun startSpeaking(text: String, speechRate: Float = 1.10f) {
        stopSpeaking()
        currentText = text.trim()
        currentSpeechRate = speechRate
        hasReceivedRangeCallback = false

        if (currentText.isBlank()) return

        val keyframes = buildPhoneticTimeline(currentText, currentSpeechRate)
        if (keyframes.isEmpty()) return

        syncJob = scope.launch {
            var currentAmp = 0.05f
            for (kf in keyframes) {
                if (!isActive) break

                val targetAmp = kf.targetAmplitude
                val steps = maxOf(1, (kf.durationMs / 16).toInt())
                val stepDuration = maxOf(10L, kf.durationMs / steps)

                for (s in 0 until steps) {
                    if (!isActive) break
                    currentAmp += (targetAmp - currentAmp) * 0.42f
                    _mouthAmplitude.value = currentAmp.coerceIn(0f, 1f)
                    delay(stepDuration)
                }
            }

            // Suavemente fecha a boquinha ao concluir a frase
            while (isActive && currentAmp > 0.02f) {
                currentAmp *= 0.65f
                _mouthAmplitude.value = currentAmp
                delay(16)
            }
            _mouthAmplitude.value = 0f
        }
    }

    /**
     * Sincronização direta de alta precisão disparada pelo Android TTS a cada palavra reproduzida no alto-falante.
     */
    fun onWordRangeStart(start: Int, end: Int) {
        if (currentText.isBlank() || start >= currentText.length) return
        hasReceivedRangeCallback = true

        // Interrompe o timeline global e foca na palavra atual com precisão milimétrica
        syncJob?.cancel()
        wordJob?.cancel()

        val safeEnd = minOf(end, currentText.length)
        val word = currentText.substring(start, safeEnd)
        val wordKeyframes = buildPhoneticTimeline(word, currentSpeechRate)

        wordJob = scope.launch {
            var currentAmp = _mouthAmplitude.value
            for (kf in wordKeyframes) {
                if (!isActive) break

                val targetAmp = kf.targetAmplitude
                val steps = maxOf(1, (kf.durationMs / 16).toInt())
                val stepDuration = maxOf(10L, kf.durationMs / steps)

                for (s in 0 until steps) {
                    if (!isActive) break
                    currentAmp += (targetAmp - currentAmp) * 0.45f
                    _mouthAmplitude.value = currentAmp.coerceIn(0f, 1f)
                    delay(stepDuration)
                }
            }

            // Transição suave entre palavras: lábios se aproximam suavemente
            while (isActive && currentAmp > 0.06f) {
                currentAmp *= 0.70f
                _mouthAmplitude.value = currentAmp
                delay(16)
            }
        }
    }

    /**
     * Atualiza a abertura labial em tempo real diretamente com a energia RMS do áudio PCM do Gemini.
     */
    fun updateLiveAudioAmplitude(rawNormalizedAmplitude: Float) {
        syncJob?.cancel()
        syncJob = null
        wordJob?.cancel()
        wordJob = null
        val target = rawNormalizedAmplitude.coerceIn(0f, 1f)
        val current = _mouthAmplitude.value
        _mouthAmplitude.value = (current + (target - current) * 0.58f).coerceIn(0f, 1f)
    }

    /**
     * Encerra a fala e fecha a boca de forma suave.
     */
    fun stopSpeaking() {
        syncJob?.cancel()
        syncJob = null
        wordJob?.cancel()
        wordJob = null
        scope.launch {
            var currentAmp = _mouthAmplitude.value
            while (currentAmp > 0.02f) {
                currentAmp *= 0.60f
                _mouthAmplitude.value = currentAmp
                delay(16)
            }
            _mouthAmplitude.value = 0f
        }
    }

    /**
     * Analisa o texto foneticamente em português para extrair a sonoridade:
     * - Vogais abertas (A, O, E) -> Abertura ampla da boca (0.75 a 0.98)
     * - Vogais fechadas (I, U) -> Abertura intermediária (0.45 a 0.55)
     * - Consoantes bilabiais (M, B, P) -> Fechamento completo dos lábios (0.02)
     * - Pausas entre palavras e pontuação (vírgulas, pontos) -> Boca fechada em repouso (0.0)
     */
    private fun buildPhoneticTimeline(text: String, speechRate: Float): List<PhoneticKeyframe> {
        val list = mutableListOf<PhoneticKeyframe>()
        val rateFactor = (1.0f / speechRate.coerceIn(0.7f, 1.6f))
        val baseVowelMs = (100L * rateFactor).toLong().coerceAtLeast(55L)
        val baseConsonantMs = (60L * rateFactor).toLong().coerceAtLeast(30L)
        val basePauseMs = (160L * rateFactor).toLong().coerceAtLeast(80L)

        // Ataque inicial suave
        list.add(PhoneticKeyframe(0.12f, 30L))

        var i = 0
        while (i < text.length) {
            val c = text[i].lowercaseChar()

            when {
                // Pontuação: Pausa na fala onde os lábios se fecham naturalmente
                c == '.' || c == '!' || c == '?' -> {
                    list.add(PhoneticKeyframe(0.0f, basePauseMs + 100L))
                }
                c == ',' || c == ';' || c == ':' -> {
                    list.add(PhoneticKeyframe(0.0f, basePauseMs))
                }
                c == ' ' -> {
                    // Breve transição entre palavras: lábios quase se tocam
                    list.add(PhoneticKeyframe(0.04f, 40L))
                }

                // Vogais abertas - Máxima ressonância acústica (boca abre bem)
                c == 'a' || c == 'á' || c == 'à' || c == 'ã' || c == 'â' -> {
                    list.add(PhoneticKeyframe(0.95f, baseVowelMs))
                }
                c == 'o' || c == 'ó' || c == 'ô' || c == 'õ' -> {
                    list.add(PhoneticKeyframe(0.85f, baseVowelMs))
                }
                c == 'e' || c == 'é' || c == 'ê' -> {
                    list.add(PhoneticKeyframe(0.75f, baseVowelMs))
                }

                // Vogais agudas/fechadas
                c == 'i' || c == 'í' -> {
                    list.add(PhoneticKeyframe(0.48f, (baseVowelMs * 0.85f).toLong()))
                }
                c == 'u' || c == 'ú' -> {
                    list.add(PhoneticKeyframe(0.55f, (baseVowelMs * 0.85f).toLong()))
                }

                // Consoantes bilabiais (Os lábios se tocam e se fecham para articular o som!)
                c == 'm' || c == 'b' || c == 'p' -> {
                    list.add(PhoneticKeyframe(0.02f, baseConsonantMs))
                }

                // Consoantes labiodentais
                c == 'f' || c == 'v' -> {
                    list.add(PhoneticKeyframe(0.16f, baseConsonantMs))
                }

                // Consoantes dentais / alveolares (abertura média-baixa)
                c == 't' || c == 'd' || c == 's' || c == 'z' || c == 'n' || c == 'l' || c == 'r' -> {
                    list.add(PhoneticKeyframe(0.24f, baseConsonantMs))
                }

                // Consoantes velares / palatais
                c == 'c' || c == 'g' || c == 'k' || c == 'q' || c == 'x' || c == 'j' -> {
                    list.add(PhoneticKeyframe(0.38f, baseConsonantMs))
                }

                // Outros caracteres
                else -> {
                    list.add(PhoneticKeyframe(0.22f, baseConsonantMs))
                }
            }
            i++
        }

        // Fechamento final suave
        list.add(PhoneticKeyframe(0.0f, 50L))
        return list
    }
}
