package com.example.ai

import android.util.Log
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiTtsEngine"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"

data class GeminiVoiceOption(
    val id: String,
    val displayTitle: String,
    val styleHint: String
)

data class GeneratedGeminiAudio(
    val bytes: ByteArray,
    val mimeType: String,
    val voiceId: String
)

/**
 * Síntese de Voz Neural Nativa com Gemini 3.1 Flash TTS Preview via Firebase AI Logic.
 * Gera áudio humano e expressivo com vozes oficiais do Gemini combinando com a personalidade
 * de Orby (Puck), Nexus (Orus) e Aurora (Aoede), sem depender da voz robótica do aparelho.
 */
object GeminiTtsEngine {

    val AVAILABLE_VOICES = listOf(
        GeminiVoiceOption("Puck", "Puck • Alegre", "Voz animada, leve e divertida"),
        GeminiVoiceOption("Orus", "Orus • Sério", "Voz masculina madura, equilibrada e calma"),
        GeminiVoiceOption("Charon", "Charon • Grave", "Voz grave, tática e firme"),
        GeminiVoiceOption("Aoede", "Aoede • Natural", "Voz feminina natural, serena e acolhedora"),
        GeminiVoiceOption("Fenrir", "Fenrir • Forte", "Voz masculina expressiva e intensa"),
        GeminiVoiceOption("Kore", "Kore • Clara", "Voz feminina firme e nítida"),
        GeminiVoiceOption("Leda", "Leda • Jovem", "Voz feminina jovem e vibrante"),
        GeminiVoiceOption("Zephyr", "Zephyr • Suave", "Voz feminina brilhante e fluida")
    )

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    fun defaultVoiceFor(persona: AssistantPersona): String = when (persona) {
        AssistantPersona.ORBY -> "Puck"
        AssistantPersona.NEXUS -> "Orus"
        AssistantPersona.AURORA -> "Aoede"
    }

    fun labelFor(persona: AssistantPersona, voiceId: String): String {
        val optionName = AVAILABLE_VOICES.firstOrNull { it.id.equals(voiceId, ignoreCase = true) }?.displayTitle ?: voiceId
        return "${persona.displayName} • Gemini $optionName"
    }

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateModel(voiceId: String): GenerativeModel {
        return modelCache.getOrPut(voiceId) {
            Firebase.ai.generativeModel(
                modelName = GEMINI_TTS_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceId))
                }
            )
        }
    }

    suspend fun synthesizeSpeech(
        text: String,
        persona: AssistantPersona,
        voiceId: String = defaultVoiceFor(persona),
        emotion: RobotEmotion = RobotEmotion.NEUTRAL_ATTENTIVE
    ): Result<GeneratedGeminiAudio> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Texto vazio para síntese."))
        }

        val personaStyle = when (persona) {
            AssistantPersona.ORBY ->
                "Voz masculina jovem, simpática, brincalhona, expressiva e calorosa de companheiro inteligente em português do Brasil natural."
            AssistantPersona.NEXUS ->
                "Voz masculina madura, equilibrada, calma, firme e tática, com dicção natural e clara em português do Brasil, sem exagero no grave."
            AssistantPersona.AURORA ->
                "Voz feminina natural, madura, gentil, curiosa e leve, com entonação humana tranquila e espontânea em português do Brasil."
        }

        val emotionTone = when (emotion) {
            RobotEmotion.VERY_HAPPY, RobotEmotion.EXCITED, RobotEmotion.GREETING_HAPPY ->
                "Entonação animada, sorridente e empolgada."
            RobotEmotion.PLAYFUL, RobotEmotion.LAUGHING_HARD ->
                "Entonação bem-humorada, leve e divertida."
            RobotEmotion.AFFECTIONATE, RobotEmotion.AFFECTIONATE_HEART, RobotEmotion.SHY_AFFECTIONATE ->
                "Entonação carinhosa, próxima e acolhedora."
            RobotEmotion.DETERMINED, RobotEmotion.CURIOUS ->
                "Entonação interessada, clara e precisa."
            RobotEmotion.SAD, RobotEmotion.WORRIED, RobotEmotion.CONFUSED ->
                "Entonação suave, empática e tranquila."
            else ->
                "Entonação natural, fluida e conversacional."
        }

        val ttsPrompt = "Fale em português do Brasil com $personaStyle $emotionTone Texto exato:\n$cleanText"

        try {
            val model = getOrCreateModel(voiceId)
            val response = withTimeout(15_000L) {
                model.generateContent(ttsPrompt)
            }
            val audioPart = response.inlineDataParts.firstOrNull {
                it.mimeType.startsWith("audio/", ignoreCase = true)
            } ?: response.inlineDataParts.firstOrNull()

            if (audioPart != null && audioPart.inlineData.isNotEmpty()) {
                Result.success(
                    GeneratedGeminiAudio(
                        bytes = audioPart.inlineData,
                        mimeType = audioPart.mimeType,
                        voiceId = voiceId
                    )
                )
            } else {
                Result.failure(IllegalStateException("Gemini TTS não retornou faixa de áudio."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falha no Gemini TTS (voice=$voiceId): ${e.javaClass.simpleName}: ${e.message}")
            Result.failure(e)
        }
    }
}
