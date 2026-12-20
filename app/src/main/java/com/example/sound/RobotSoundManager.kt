package com.example.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.ai.GeminiTtsEngine
import com.example.ai.GeneratedGeminiAudio
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "RobotSoundManager"

class RobotSoundManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // Sons sintéticos de botões e efeitos desligados por padrão para não gerar apitos incômodos
    var isSoundEnabled: Boolean = false
    var isTtsEnabled: Boolean = true
    var isVibrationEnabled: Boolean = true
    var useGeminiVoices: Boolean = true

    // Timbre padrão neutro (1.0f) preserva a voz humana real do Gemini sem distorção robótica
    var voicePitch: Float = 1.0f
    var voiceSpeed: Float = 1.0f

    var availableVoices: List<Voice> = emptyList()
        private set
    var selectedVoiceName: String = GeminiTtsEngine.labelFor(AssistantPersona.ORBY, "Puck")
        private set
    var activeGeminiVoiceId: String = GeminiTtsEngine.defaultVoiceFor(AssistantPersona.ORBY)
        private set

    private val personaVoiceOverrides = ConcurrentHashMap<AssistantPersona, String>()
    private var defaultOrbyDipperVoice: Voice? = null
    private var dominantNexusCharonVoice: Voice? = null
    private var femaleAuroraVoice: Voice? = null
    private var currentPersona: AssistantPersona = AssistantPersona.ORBY

    private val speechTokenGenerator = AtomicLong(0L)
    private var activeSpeechJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    private data class PendingSpeechRequest(
        val text: String,
        val emotion: RobotEmotion,
        val onStart: (() -> Unit)?,
        val onWordRange: ((Int, Int) -> Unit)?,
        val onLiveAmplitude: ((Float) -> Unit)?,
        val onDone: (() -> Unit)?
    )

    private var pendingSpeech: PendingSpeechRequest? = null

    init {
        applyPersonaVoice(AssistantPersona.ORBY)
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val ptLocale = Locale.forLanguageTag("pt-BR")
            tts?.setLanguage(ptLocale)

            try {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts?.setAudioAttributes(audioAttributes)
            } catch (_: Exception) {}

            val allSystemVoices = tts?.voices?.toList() ?: emptyList()
            val ptVoices = allSystemVoices.filter {
                it.locale.language.equals("pt", ignoreCase = true)
            }.sortedByDescending { it.quality }
            availableVoices = ptVoices

            defaultOrbyDipperVoice = ptVoices.firstOrNull { voice ->
                voice.name.lowercase().contains("dipper")
            } ?: ptVoices.firstOrNull { voice ->
                val name = voice.name.lowercase()
                (name.contains("neural") || name.contains("wavenet")) && voice.locale.country.equals("BR", ignoreCase = true)
            } ?: ptVoices.firstOrNull()

            dominantNexusCharonVoice = ptVoices.firstOrNull { voice ->
                voice.name.lowercase().contains("orus")
            } ?: ptVoices.firstOrNull { voice ->
                val n = voice.name.lowercase()
                n.contains("wavenet-b") || n.contains("neural2-b") || n.contains("pt-br-x-d-local") || n.contains("pt-br-x-b-local")
            } ?: defaultOrbyDipperVoice

            femaleAuroraVoice = ptVoices.firstOrNull { voice ->
                val n = voice.name.lowercase()
                n.contains("aoede") || n.contains("kore") || n.contains("leda") || n.contains("zephyr") ||
                    n.contains("wavenet-a") || n.contains("wavenet-c") || n.contains("neural2-a") || n.contains("neural2-c") ||
                    n.contains("female") || n.contains("feminina")
            } ?: defaultOrbyDipperVoice

            isTtsReady = true
            applyFallbackTtsVoiceForPersona(currentPersona)

            pendingSpeech?.let { queued ->
                pendingSpeech = null
                speak(
                    text = queued.text,
                    emotion = queued.emotion,
                    onStart = queued.onStart,
                    onWordRange = queued.onWordRange,
                    onLiveAmplitude = queued.onLiveAmplitude,
                    onDone = queued.onDone
                )
            }
        } else {
            Log.e(TAG, "Falha ao inicializar TextToSpeech fallback: status=$status")
            pendingSpeech?.onDone?.invoke()
            pendingSpeech = null
        }
    }

    fun applyPersonaVoice(persona: AssistantPersona) {
        currentPersona = persona
        val geminiId = personaVoiceOverrides[persona] ?: GeminiTtsEngine.defaultVoiceFor(persona)
        activeGeminiVoiceId = geminiId
        selectedVoiceName = GeminiTtsEngine.labelFor(persona, geminiId)

        voicePitch = 1.0f
        voiceSpeed = 1.0f

        applyFallbackTtsVoiceForPersona(persona)
    }

    private fun applyFallbackTtsVoiceForPersona(persona: AssistantPersona) {
        if (!isTtsReady) return
        val fallbackVoice = when (persona) {
            AssistantPersona.ORBY -> defaultOrbyDipperVoice
            AssistantPersona.NEXUS -> dominantNexusCharonVoice
            AssistantPersona.AURORA -> femaleAuroraVoice
        }
        fallbackVoice?.let { tts?.voice = it }
        val fallbackPitch = when (persona) {
            AssistantPersona.ORBY -> 1.12f
            AssistantPersona.NEXUS -> 0.98f
            AssistantPersona.AURORA -> 1.06f
        }
        tts?.setPitch(fallbackPitch)
        tts?.setSpeechRate(1.03f)
    }

    fun setGeminiVoice(voiceId: String) {
        personaVoiceOverrides[currentPersona] = voiceId
        activeGeminiVoiceId = voiceId
        selectedVoiceName = GeminiTtsEngine.labelFor(currentPersona, voiceId)
    }

    fun playPersonaMorphChime(persona: AssistantPersona) {
        if (!isSoundEnabled) return
        scope.launch {
            when (persona) {
                AssistantPersona.ORBY -> playArpeggio(listOf(523, 659, 880, 1046), 42)
                AssistantPersona.NEXUS -> {
                    playGlide(320, 1280, 110)
                    playTones(listOf(659, 987), 55)
                }
                AssistantPersona.AURORA -> playArpeggio(listOf(587, 784, 987, 1318, 1568), 45)
            }
        }
        vibrate(20)
    }

    fun setCustomVoice(voiceName: String) {
        val geminiMatch = GeminiTtsEngine.AVAILABLE_VOICES.firstOrNull {
            it.id.equals(voiceName, ignoreCase = true)
        }
        if (geminiMatch != null) {
            setGeminiVoice(geminiMatch.id)
            return
        }
        val voice = availableVoices.firstOrNull { it.name == voiceName }
        if (voice != null) {
            tts?.voice = voice
            selectedVoiceName = voice.name
        }
    }

    fun playBootChime() {
        if (!isSoundEnabled) return
        scope.launch {
            playTones(listOf(440, 554, 659, 880, 1108), 80)
        }
    }

    /**
     * Assinaturas sonoras das expressões (silenciadas quando isSoundEnabled = false).
     */
    fun playEmotionSound(emotion: RobotEmotion) {
        if (!isSoundEnabled) return
        scope.launch {
            when (emotion) {
                RobotEmotion.NEUTRAL_ATTENTIVE, RobotEmotion.NEUTRAL -> playTones(listOf(587, 880), 40)
                RobotEmotion.HAPPY -> playTones(listOf(523, 659, 784), 50)
                RobotEmotion.VERY_HAPPY -> playTones(listOf(523, 659, 784, 1046, 1318), 35)
                RobotEmotion.SURPRISED -> playGlide(350, 1200, 130)
                RobotEmotion.ANGRY -> playGrumpy(listOf(240, 200, 160), 60)
                RobotEmotion.SAD -> playTones(listOf(659, 587, 523, 440), 70)
                RobotEmotion.SLEEPING -> playTones(listOf(392, 330, 262), 110)
                RobotEmotion.CALLED_ATTENTION -> playTones(listOf(880, 1318), 65)
                RobotEmotion.PLAYFUL -> playBoing(600, 1100, 70)
                RobotEmotion.CONFUSED -> playWahWah()
                RobotEmotion.ENCHANTED -> playArpeggio(listOf(587, 880, 1174, 1480, 1760), 40)
                RobotEmotion.UPSET -> playTones(listOf(330, 240), 60)
                RobotEmotion.EMBARRASSED -> playTones(listOf(659, 880, 784), 45)
                RobotEmotion.EXCITED -> playTrill(880, 1318, 5)
                RobotEmotion.DETERMINED -> playTones(listOf(440, 554, 659, 880), 50)
                RobotEmotion.HAPPY_SURPRISE -> {
                    playGlide(440, 1100, 80)
                    playTones(listOf(1046, 1318), 45)
                }
                RobotEmotion.CRYING -> playTones(listOf(587, 523, 440, 392), 90)
                RobotEmotion.WORRIED -> playVibratoTone(440, 140)
                RobotEmotion.SKEPTICAL -> playTones(listOf(440, 415), 80)
                RobotEmotion.AFFECTIONATE, RobotEmotion.AFFECTIONATE_HEART -> playHeartbeat()
                RobotEmotion.HEARTS_HAPPY -> playArpeggio(listOf(523, 659, 784, 1046, 1318), 35)
                RobotEmotion.CURIOUS -> playGlide(440, 880, 90)
                RobotEmotion.DIZZY -> playDizzySpiral(250)
                RobotEmotion.TIRED -> playGlide(520, 260, 140)
                RobotEmotion.CONFUSED_SURPRISE -> {
                    playGlide(400, 950, 70)
                    playWahWah()
                }
                RobotEmotion.UNDECIDED -> playTones(listOf(440, 494, 440), 60)
                RobotEmotion.SATISFIED -> playTones(listOf(523, 659, 784), 50)
                RobotEmotion.WORRIED_CONFUSED -> playTones(listOf(440, 370, 330), 80)
                RobotEmotion.NERVOUS -> playTrill(440, 494, 7)
                RobotEmotion.DISTRESSED -> playTones(listOf(784, 659, 523, 392), 80)
                RobotEmotion.STRAINING -> playVibratoTone(294, 180)
                RobotEmotion.BLOWING_KISS -> playKissSound()
                RobotEmotion.SHY_AFFECTIONATE -> playTones(listOf(659, 784, 880), 50)
                RobotEmotion.PEACEFUL_SLEEP -> playSleepHum()
                RobotEmotion.CRYING_HARD -> {
                    playTearDrip(listOf(880, 784))
                    playTones(listOf(587, 440, 330), 100)
                }
                RobotEmotion.HAPPY_EMBARRASSED -> playTones(listOf(587, 784, 880, 1046), 40)
                RobotEmotion.DEEP_SLEEP -> playSleepHum()
                RobotEmotion.SKEPTICAL_LOOK -> playTones(listOf(494, 440), 75)
                RobotEmotion.FUNNY_SLEEP -> {
                    playSleepHum()
                    playBoing(300, 600, 60)
                }
                RobotEmotion.SCARED -> playGlide(260, 880, 90)
                RobotEmotion.PERPLEXED -> playTones(listOf(659, 523, 440), 60)
                RobotEmotion.INSECURE -> playVibratoTone(370, 120)
                RobotEmotion.DAZED -> playDizzySpiral(200)
                RobotEmotion.LISTENING -> {}
                RobotEmotion.FRUSTRATED -> playTones(listOf(300, 200, 150), 50)
                RobotEmotion.CONTENT -> playTones(listOf(523, 659, 784, 1046), 60)
                RobotEmotion.DISCOURAGED -> playGlide(520, 310, 150)
                RobotEmotion.SAD_WORRIED -> playTones(listOf(587, 523, 440), 75)
                RobotEmotion.IDLE_READY, RobotEmotion.WAITING, RobotEmotion.INDIFFERENT -> playTones(listOf(440, 880), 40)
                RobotEmotion.LAUGHING_HARD -> playLaughingGiggle()
                RobotEmotion.FRIENDLY_SMILE, RobotEmotion.GREETING_HAPPY -> playTones(listOf(523, 659, 784), 55)
                else -> playTones(listOf(523, 659), 40)
            }
        }
        vibrate(18)
    }

    fun playKissSound() {
        if (!isSoundEnabled) return
        scope.launch {
            playGlide(700, 1400, 50)
            playTones(listOf(1318, 1760), 40)
        }
        vibrate(25)
    }

    fun playPetSound() {
        if (!isSoundEnabled) return
        scope.launch {
            playTones(listOf(880, 1174, 1396), 35)
        }
        vibrate(20)
    }

    fun speak(
        text: String,
        emotion: RobotEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
        onStart: (() -> Unit)? = null,
        onWordRange: ((start: Int, end: Int) -> Unit)? = null,
        onLiveAmplitude: ((Float) -> Unit)? = null,
        onDone: (() -> Unit)? = null
    ) {
        if (!isTtsEnabled || text.isBlank()) {
            onDone?.invoke()
            return
        }

        val cleanSpeechText = formatTextForNaturalSpeech(text)
        if (cleanSpeechText.isBlank()) {
            onDone?.invoke()
            return
        }

        stopCurrentAudioPlaybackOnly()
        val token = speechTokenGenerator.incrementAndGet()
        val personaSnapshot = currentPersona
        val geminiVoiceSnapshot = personaVoiceOverrides[personaSnapshot] ?: GeminiTtsEngine.defaultVoiceFor(personaSnapshot)

        if (useGeminiVoices) {
            activeSpeechJob = scope.launch {
                val sentencePair = splitLeadingSentenceForFastStart(cleanSpeechText)
                if (sentencePair == null) {
                    val ttsResult = GeminiTtsEngine.synthesizeSpeech(
                        text = cleanSpeechText,
                        persona = personaSnapshot,
                        voiceId = geminiVoiceSnapshot,
                        emotion = emotion
                    )
                    if (!isActive || token != speechTokenGenerator.get()) return@launch

                    val audio = ttsResult.getOrNull()
                    if (audio != null && audio.bytes.isNotEmpty()) {
                        playGeneratedGeminiAudio(
                            audio = audio,
                            token = token,
                            onStart = onStart,
                            onLiveAmplitude = onLiveAmplitude,
                            onDone = onDone
                        )
                        return@launch
                    }

                    Log.w(TAG, "Gemini TTS indisponível; usando fallback local: ${ttsResult.exceptionOrNull()?.message}")
                } else {
                    val (firstChunk, restChunk) = sentencePair
                    val firstDeferred = async {
                        GeminiTtsEngine.synthesizeSpeech(
                            text = firstChunk,
                            persona = personaSnapshot,
                            voiceId = geminiVoiceSnapshot,
                            emotion = emotion
                        )
                    }
                    val restDeferred = async {
                        GeminiTtsEngine.synthesizeSpeech(
                            text = restChunk,
                            persona = personaSnapshot,
                            voiceId = geminiVoiceSnapshot,
                            emotion = emotion
                        )
                    }

                    val firstAudio = firstDeferred.await().getOrNull()
                    if (!isActive || token != speechTokenGenerator.get()) {
                        restDeferred.cancel()
                        return@launch
                    }

                    if (firstAudio != null && firstAudio.bytes.isNotEmpty()) {
                        var startedNotified = false
                        playGeneratedGeminiAudio(
                            audio = firstAudio,
                            token = token,
                            onStart = {
                                if (!startedNotified) {
                                    startedNotified = true
                                    onStart?.invoke()
                                }
                            },
                            onLiveAmplitude = onLiveAmplitude,
                            onDone = null
                        )
                        if (!isActive || token != speechTokenGenerator.get()) return@launch

                        val restAudio = restDeferred.await().getOrNull()
                        if (!isActive || token != speechTokenGenerator.get()) return@launch
                        if (restAudio != null && restAudio.bytes.isNotEmpty()) {
                            playGeneratedGeminiAudio(
                                audio = restAudio,
                                token = token,
                                onStart = null,
                                onLiveAmplitude = onLiveAmplitude,
                                onDone = onDone
                            )
                        } else {
                            withContext(Dispatchers.Main) {
                                if (token == speechTokenGenerator.get()) onDone?.invoke()
                            }
                        }
                        return@launch
                    } else {
                        restDeferred.cancel()
                    }
                }

                // Fallback transparente para TTS local apenas se a síntese Gemini estiver indisponível (ex.: sem rede)
                if (token == speechTokenGenerator.get()) {
                    withContext(Dispatchers.Main) {
                        speakWithSystemTtsFallback(
                            cleanSpeechText = cleanSpeechText,
                            emotion = emotion,
                            token = token,
                            onStart = onStart,
                            onWordRange = onWordRange,
                            onLiveAmplitude = onLiveAmplitude,
                            onDone = onDone
                        )
                    }
                }
            }
            return
        }

        speakWithSystemTtsFallback(
            cleanSpeechText = cleanSpeechText,
            emotion = emotion,
            token = token,
            onStart = onStart,
            onWordRange = onWordRange,
            onLiveAmplitude = onLiveAmplitude,
            onDone = onDone
        )
    }

    private fun splitLeadingSentenceForFastStart(text: String): Pair<String, String>? {
        if (text.length < 85) return null
        val match = Regex("""^(.{22,165}?[.!?])(?:\s+(.+))$""").find(text) ?: return null
        val first = match.groupValues[1].trim()
        val rest = match.groupValues[2].trim()
        if (first.isBlank() || rest.length < 18) return null
        return first to rest
    }

    private suspend fun playGeneratedGeminiAudio(
        audio: GeneratedGeminiAudio,
        token: Long,
        onStart: (() -> Unit)?,
        onLiveAmplitude: ((Float) -> Unit)?,
        onDone: (() -> Unit)?
    ) = withContext(Dispatchers.IO) {
        val mime = audio.mimeType.lowercase()
        val isWavHeader = audio.bytes.size > 44 &&
            audio.bytes[0] == 'R'.code.toByte() &&
            audio.bytes[1] == 'I'.code.toByte() &&
            audio.bytes[2] == 'F'.code.toByte() &&
            audio.bytes[3] == 'F'.code.toByte()

        if (isWavHeader || mime.contains("pcm") || mime.contains("l16") || mime.contains("wav")) {
            val (pcmBytes, baseSampleRate, channelCount) = if (isWavHeader) {
                parseWavPayload(audio.bytes)
            } else {
                Triple(audio.bytes, parseRateFromMime(mime, defaultRate = 24000), 1)
            }
            playPcmStream(
                pcmBytes = pcmBytes,
                baseSampleRate = baseSampleRate,
                channelCount = channelCount,
                token = token,
                onStart = onStart,
                onLiveAmplitude = onLiveAmplitude,
                onDone = onDone
            )
        } else {
            playCompressedAudioViaMediaPlayer(
                bytes = audio.bytes,
                mimeType = mime,
                token = token,
                onStart = onStart,
                onDone = onDone
            )
        }
    }

    private fun parseRateFromMime(mime: String, defaultRate: Int): Int {
        val match = Regex("rate=(\\d+)").find(mime)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: defaultRate
    }

    private fun parseWavPayload(wav: ByteArray): Triple<ByteArray, Int, Int> {
        return try {
            val channels = ((wav[22].toInt() and 0xFF) or ((wav[23].toInt() and 0xFF) shl 8)).coerceIn(1, 2)
            val sampleRate = ((wav[24].toInt() and 0xFF) or
                ((wav[25].toInt() and 0xFF) shl 8) or
                ((wav[26].toInt() and 0xFF) shl 16) or
                ((wav[27].toInt() and 0xFF) shl 24)).coerceIn(8000, 48000)

            var pos = 12
            while (pos + 8 <= wav.size) {
                val id = String(wav, pos, 4, Charsets.US_ASCII)
                val size = (wav[pos + 4].toInt() and 0xFF) or
                    ((wav[pos + 5].toInt() and 0xFF) shl 8) or
                    ((wav[pos + 6].toInt() and 0xFF) shl 16) or
                    ((wav[pos + 7].toInt() and 0xFF) shl 24)
                val start = pos + 8
                if (id == "data" && start < wav.size) {
                    val end = min(wav.size, start + size.coerceAtLeast(0))
                    return Triple(wav.copyOfRange(start, end), sampleRate, channels)
                }
                pos = start + size.coerceAtLeast(0)
            }
            Triple(wav.copyOfRange(44, wav.size), sampleRate, channels)
        } catch (_: Exception) {
            Triple(wav, 24000, 1)
        }
    }

    private suspend fun playPcmStream(
        pcmBytes: ByteArray,
        baseSampleRate: Int,
        channelCount: Int,
        token: Long,
        onStart: (() -> Unit)?,
        onLiveAmplitude: ((Float) -> Unit)?,
        onDone: (() -> Unit)?
    ) {
        if (pcmBytes.size < 2 || token != speechTokenGenerator.get()) {
            withContext(Dispatchers.Main) { onDone?.invoke() }
            return
        }

        val pitchAdjustedRate = (baseSampleRate * voicePitch.coerceIn(0.84f, 1.18f)).toInt().coerceIn(8000, 48000)
        val channelMask = if (channelCount >= 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
        val minBuf = AudioTrack.getMinBufferSize(pitchAdjustedRate, channelMask, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(4096)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(pitchAdjustedRate)
                        .setChannelMask(channelMask)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao inicializar AudioTrack Gemini TTS: ${e.message}", e)
            withContext(Dispatchers.Main) { onDone?.invoke() }
            return
        }

        activeAudioTrack = track
        try {
            withContext(Dispatchers.Main) {
                if (token == speechTokenGenerator.get()) {
                    onStart?.invoke()
                }
            }
            track.play()

            // Escreve em blocos de ~40ms para sincronizar lábios diretamente com a onda real da fala
            val chunkSize = ((pitchAdjustedRate * 2 * channelCount) / 25).let { it - (it % 2) }.coerceIn(512, 4096)
            var offset = 0
            while (offset < pcmBytes.size && token == speechTokenGenerator.get()) {
                val toWrite = min(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, toWrite)
                if (written <= 0) break

                if (onLiveAmplitude != null) {
                    val amp = computeNormalizedPcmRms(pcmBytes, offset, written)
                    withContext(Dispatchers.Main) {
                        if (token == speechTokenGenerator.get()) {
                            onLiveAmplitude.invoke(amp)
                        }
                    }
                }
                offset += written
            }

            // Aguarda um instante curto para o buffer final soar até o último fonema
            if (token == speechTokenGenerator.get()) {
                kotlinx.coroutines.delay(40)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro durante reprodução PCM Gemini TTS: ${e.message}")
        } finally {
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
            try {
                track.stop()
            } catch (_: Exception) {}
            try {
                track.release()
            } catch (_: Exception) {}

            withContext(Dispatchers.Main) {
                onLiveAmplitude?.invoke(0f)
                if (token == speechTokenGenerator.get()) {
                    onDone?.invoke()
                }
            }
        }
    }

    private fun computeNormalizedPcmRms(bytes: ByteArray, offset: Int, length: Int): Float {
        var sumSq = 0.0
        var samples = 0
        var i = offset
        val limit = offset + length - 1
        while (i < limit) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val norm = sample / 32768.0
            sumSq += norm * norm
            samples++
            i += 2
        }
        if (samples == 0) return 0f
        val rms = sqrt(sumSq / samples).toFloat()
        return (rms * 3.4f).coerceIn(0f, 1f)
    }

    private suspend fun playCompressedAudioViaMediaPlayer(
        bytes: ByteArray,
        mimeType: String,
        token: Long,
        onStart: (() -> Unit)?,
        onDone: (() -> Unit)?
    ) = withContext(Dispatchers.IO) {
        val ext = when {
            mimeType.contains("mpeg") || mimeType.contains("mp3") -> "mp3"
            mimeType.contains("ogg") || mimeType.contains("opus") -> "ogg"
            mimeType.contains("aac") -> "aac"
            else -> "wav"
        }
        val tempFile = File(context.cacheDir, "gemini_tts_${System.nanoTime()}.$ext")
        try {
            tempFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                prepare()
            }
            activeMediaPlayer = player
            if (token != speechTokenGenerator.get()) {
                player.release()
                tempFile.delete()
                return@withContext
            }
            withContext(Dispatchers.Main) {
                onStart?.invoke()
            }
            player.setOnCompletionListener {
                if (activeMediaPlayer === player) activeMediaPlayer = null
                runCatching { player.release() }
                tempFile.delete()
                scope.launch(Dispatchers.Main) {
                    if (token == speechTokenGenerator.get()) {
                        onDone?.invoke()
                    }
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (activeMediaPlayer === player) activeMediaPlayer = null
                runCatching { player.release() }
                tempFile.delete()
                scope.launch(Dispatchers.Main) {
                    if (token == speechTokenGenerator.get()) {
                        onDone?.invoke()
                    }
                }
                true
            }
            player.start()
        } catch (e: Exception) {
            tempFile.delete()
            Log.e(TAG, "Erro ao reproduzir áudio comprimido Gemini TTS: ${e.message}")
            withContext(Dispatchers.Main) {
                if (token == speechTokenGenerator.get()) {
                    onDone?.invoke()
                }
            }
        }
    }

    private fun speakWithSystemTtsFallback(
        cleanSpeechText: String,
        emotion: RobotEmotion,
        token: Long,
        onStart: (() -> Unit)?,
        onWordRange: ((start: Int, end: Int) -> Unit)?,
        onLiveAmplitude: ((Float) -> Unit)?,
        onDone: (() -> Unit)?
    ) {
        if (!isTtsReady) {
            pendingSpeech = PendingSpeechRequest(cleanSpeechText, emotion, onStart, onWordRange, onLiveAmplitude, onDone)
            return
        }
        applyFallbackTtsVoiceForPersona(currentPersona)
        val utteranceId = "ORBY_$token"
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                if (id == utteranceId && token == speechTokenGenerator.get()) {
                    scope.launch(Dispatchers.Main) { onStart?.invoke() }
                }
            }

            override fun onRangeStart(id: String?, start: Int, end: Int, frame: Int) {
                if (id == utteranceId && token == speechTokenGenerator.get()) {
                    scope.launch(Dispatchers.Main) { onWordRange?.invoke(start, end) }
                }
            }

            override fun onDone(id: String?) {
                if (id == utteranceId && token == speechTokenGenerator.get()) {
                    scope.launch(Dispatchers.Main) { onDone?.invoke() }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId && token == speechTokenGenerator.get()) {
                    scope.launch(Dispatchers.Main) { onDone?.invoke() }
                }
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId && token == speechTokenGenerator.get()) {
                    Log.e(TAG, "Erro TTS fallback utterance=$id code=$errorCode")
                    scope.launch(Dispatchers.Main) { onDone?.invoke() }
                }
            }
        })

        val res = tts?.speak(cleanSpeechText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res == TextToSpeech.ERROR) {
            Log.e(TAG, "tts.speak retornou ERROR para texto")
            scope.launch(Dispatchers.Main) {
                if (token == speechTokenGenerator.get()) onDone?.invoke()
            }
        }
    }

    private fun formatTextForNaturalSpeech(rawText: String): String {
        return rawText
            .replace("**", "")
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .replace("•", "")
            .replace("Wi-Fi", "Uai Fai")
            .replace("wifi", "uai fai")
            .replace("wi-fi", "uai fai")
            .replace("km/h", " quilômetros por hora ")
            .replace("%", " por cento ")
            .replace("°C", " graus Celsius ")
            .replace("ºC", " graus Celsius ")
            .replace("°", " graus ")
            .replace(Regex("(?<=\\d):(?=\\d)"), " e ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stopCurrentAudioPlaybackOnly() {
        pendingSpeech = null
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        activeAudioTrack?.let { trk ->
            activeAudioTrack = null
            runCatching { trk.pause() }
            runCatching { trk.flush() }
            runCatching { trk.stop() }
            runCatching { trk.release() }
        }
        activeMediaPlayer?.let { mp ->
            activeMediaPlayer = null
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun stopSpeaking() {
        speechTokenGenerator.incrementAndGet()
        stopCurrentAudioPlaybackOnly()
    }

    private fun vibrate(durationMs: Long) {
        if (!isVibrationEnabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    private fun playTones(frequencies: List<Int>, durationMs: Int) {
        try {
            val sampleRate = 22050
            val totalSamples = frequencies.size * (sampleRate * durationMs / 1000)
            val audioData = ShortArray(totalSamples)
            var offset = 0
            for (freq in frequencies) {
                val count = sampleRate * durationMs / 1000
                for (i in 0 until count) {
                    val angle = 2.0 * PI * i / (sampleRate.toDouble() / freq)
                    val envelope = sin(PI * i / count)
                    val sample = (sin(angle) * 14000.0 * envelope).toInt().toShort()
                    audioData[offset++] = sample
                }
            }
            writeToAudioTrack(audioData, sampleRate)
        } catch (_: Exception) {}
    }

    private fun playArpeggio(frequencies: List<Int>, noteDurationMs: Int) {
        playTones(frequencies, noteDurationMs)
    }

    private fun playGlide(startFreq: Int, endFreq: Int, durationMs: Int) {
        try {
            val sampleRate = 22050
            val totalSamples = sampleRate * durationMs / 1000
            val audioData = ShortArray(totalSamples)
            var phase = 0.0
            for (i in 0 until totalSamples) {
                val progress = i.toDouble() / totalSamples
                val currentFreq = startFreq + (endFreq - startFreq) * progress
                phase += 2.0 * PI * currentFreq / sampleRate
                val envelope = sin(PI * progress)
                audioData[i] = (sin(phase) * 14000.0 * envelope).toInt().toShort()
            }
            writeToAudioTrack(audioData, sampleRate)
        } catch (_: Exception) {}
    }

    private fun playBoing(freq1: Int, freq2: Int, durationMs: Int) {
        playGlide(freq1, freq2, durationMs)
    }

    private fun playWahWah() {
        playGlide(550, 420, 100)
        playGlide(440, 360, 120)
    }

    private fun playGrumpy(frequencies: List<Int>, durationMs: Int) {
        playTones(frequencies, durationMs)
    }

    private fun playTrill(freq1: Int, freq2: Int, repeats: Int) {
        val freqs = mutableListOf<Int>()
        for (i in 0 until repeats) {
            freqs.add(freq1)
            freqs.add(freq2)
        }
        playTones(freqs, 25)
    }

    private fun playVibratoTone(baseFreq: Int, durationMs: Int) {
        try {
            val sampleRate = 22050
            val totalSamples = sampleRate * durationMs / 1000
            val audioData = ShortArray(totalSamples)
            var phase = 0.0
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val freq = baseFreq + 25.0 * sin(2.0 * PI * 9.0 * t)
                phase += 2.0 * PI * freq / sampleRate
                val envelope = sin(PI * i / totalSamples)
                audioData[i] = (sin(phase) * 13000.0 * envelope).toInt().toShort()
            }
            writeToAudioTrack(audioData, sampleRate)
        } catch (_: Exception) {}
    }

    private fun playHeartbeat() {
        scope.launch {
            playTones(listOf(300), 50)
            kotlinx.coroutines.delay(80)
            playTones(listOf(340), 60)
        }
    }

    private fun playTearDrip(frequencies: List<Int>) {
        playTones(frequencies, 50)
    }

    private fun playDizzySpiral(durationMs: Int) {
        try {
            val sampleRate = 22050
            val totalSamples = sampleRate * durationMs / 1000
            val audioData = ShortArray(totalSamples)
            var phase = 0.0
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val freq = 450.0 + 120.0 * sin(2.0 * PI * 12.0 * t)
                phase += 2.0 * PI * freq / sampleRate
                val envelope = sin(PI * i / totalSamples)
                audioData[i] = (sin(phase) * 13000.0 * envelope).toInt().toShort()
            }
            writeToAudioTrack(audioData, sampleRate)
        } catch (_: Exception) {}
    }

    private fun playSleepHum() {
        playTones(listOf(220, 196, 174), 160)
    }

    private fun playLaughingGiggle() {
        val chuckles = listOf(880, 1046, 880, 1046, 880, 1046, 1318)
        playTones(chuckles, 30)
    }

    private fun writeToAudioTrack(audioData: ShortArray, sampleRate: Int) {
        val minBufferSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val bufferSize = maxOf(minBufferSize, audioData.size * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(audioData, 0, audioData.size)
        track.play()
        scope.launch {
            kotlinx.coroutines.delay((audioData.size * 1000L / sampleRate) + 80L)
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }

    fun release() {
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
    }
}
