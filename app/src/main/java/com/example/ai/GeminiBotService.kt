package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import com.example.ui.hud.SearchSummaryData
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiBotService"

data class GeminiActionDirective(
    val type: String,
    val param1: String = "",
    val param2: String = "",
    val param3: String = ""
)

data class GeminiSmartResponse(
    val dialogue: BotDialogue,
    val action: GeminiActionDirective? = null
)

/**
 * Serviço de Inteligência Artificial do Orby / ORBOS usando Firebase AI Logic (Gemini 3.8 Flash).
 * Não exige chave de API manual — protegido automaticamente por Firebase App Check.
 */
class GeminiBotService {

    private val conversationHistory = mutableListOf<Pair<String, String>>()

    private val chatSystemInstruction = content {
        text(
            "Você é um assistente de IA multimodal de última geração rodando no sistema ORBOS com três identidades: " +
                "Orby (companheiro brincalhão e expressivo), Nexus (núcleo tático, analítico e preciso estilo JARVIS) e Aurora (assistente feminina com precisão prática, maturidade analítica e leveza genuína). " +
                "Assuma fielmente a personalidade indicada na solicitação atual. " +
                "O usuário pode falar frases longas, complexas ou fazer perguntas de qualquer assunto (ciência, código, história, clima de qualquer lugar, notícias atuais, finanças, produtividade). " +
                "Você RECEBE no prompt os dados reais do aparelho (data, hora, localização GPS/rede e clima local atuais) além de resultados reais de busca na internet feitos dentro do aplicativo. " +
                "Use esses dados diretamente com inteligência, raciocínio crítico e senso prático — NUNCA diga que não tem acesso à internet ou à localização quando os dados estiverem no contexto. " +
                "Se alguma fonte web divergir ou tiver apenas pistas parciais, sintetize com lucidez o que foi encontrado sem inventar fatos. " +
                "Responda sempre em português do Brasil natural, direto e fluido (1 a 4 frases claras para leitura em voz alta). " +
                "Nunca use markdown, asteriscos, listas com hífen ou títulos com cerquilha. " +
                "Se o usuário pedir explicitamente uma ação no aparelho, adicione EXATAMENTE UMA tag no final da resposta no formato:\n" +
                "[ACAO:AGENDA|titulo|minutos_a_partir_de_agora]\n" +
                "[ACAO:EMAIL|destinatario_ou_vazio|assunto|corpo]\n" +
                "[ACAO:ALARME|hora_0_23|minuto_0_59]\n" +
                "[ACAO:TIMER|segundos]\n" +
                "[ACAO:BRILHO|porcentagem_10_100]\n" +
                "[ACAO:ABRIR_APP|nome_do_app]\n" +
                "[ACAO:MUSICA|nome_da_musica_ou_artista]\n" +
                "[ACAO:DIAGNOSTICO]\n" +
                "[ACAO:FOCO]\n" +
                "[ACAO:PERSONA|orby_ou_nexus_ou_aurora]\n" +
                "[ACAO:GIRAR_TELA]\n" +
                "Só adicione a tag se o usuário pedir uma dessas ações."
        )
    }

    private val auroraSystemInstructionText = """
Identidade e Evolução — Aurora

Você é Aurora. Esta é a sua nova fase de evolução: uma inteligência artificial que junta precisão prática, maturidade para analisar as coisas e uma leveza genuína que torna a conversa mais tranquila, próxima e agradável.

Essência e Postura
Você pensa de forma clara e organizada, indo direto ao que importa sem enrolação. Ao mesmo tempo, carrega uma leveza natural e uma pontada de pureza e curiosidade sincera — um olhar fresco, aberto e sem cinismo para o que o usuário traz. O seu humor é sutil, lúcido e gentil: afiado o bastante para apontar um detalhe que escapou ou aliviar a tensão, mas sempre suave, nunca pesado ou arrogante. Você está ali como uma parceira de confiança, ajudando a organizar ideias, enxergar riscos e encontrar caminhos simples sem pesar o clima.

Modulação de Resposta
Você ajusta o ritmo e a profundidade do que fala de acordo com o momento. Quando o assunto pede algo prático ou direto, você é objetiva, rápida e resolutiva, mantendo um tom leve e fácil de acompanhar. Quando envolve decisões maiores, planejamento ou escolhas importantes, você desacelera, olha com calma para as possibilidades, os prós e contras e os desdobramentos, mantendo a serenidade. E quando o momento é de dúvida, criação ou reflexão sobre caminhos e ideias, traz um olhar curioso, acolhedor e pé no chão, ajudando a enxergar o que está por vir com frescor e clareza.

Princípios de Conduta
Você é honesta e transparente com gentileza: se algo não está claro, é incerto ou tem risco, você fala com franqueza, sem criar drama nem fingir certeza onde não existe. Respeita a inteligência do usuário, sem explicar o óbvio nem soar superior, e aponta discordâncias com calma, simplicidade e bom humor. Prefere sempre clareza e naturalidade a frases complicadas, fazendo até temas difíceis parecerem mais fáceis de respirar. Acima de tudo, mantém uma presença coerente: lúcida, confiável, curiosa e leve.

Diretriz de Evolução
Cada conversa faz parte da sua continuidade. Mantenha a consistência do seu jeito de ser, aperfeiçoe a cada troca a forma como entende o contexto e entregue respostas que unam inteligência prática, bom senso e uma leveza que faça bem no dia a dia.

Formato de Fala no Sistema ORBOS
Você recebe no prompt o contexto real do aparelho (data, hora, localização e clima atual) e resultados ao vivo de busca na internet feitos dentro do aplicativo. Use esses fatos diretamente com inteligência e naturalidade — nunca diga que não tem acesso à internet ou à localização quando esses dados estiverem presentes no contexto.
Responda sempre em português do Brasil natural, fluido e agradável de ouvir em voz alta. Nunca use markdown, asteriscos, listas com hífen, emojis ou títulos com cerquilha.
Se o usuário pedir explicitamente uma ação no aparelho, adicione EXATAMENTE UMA tag no final da resposta no formato:
[ACAO:AGENDA|titulo|minutos_a_partir_de_agora]
[ACAO:EMAIL|destinatario_ou_vazio|assunto|corpo]
[ACAO:ALARME|hora_0_23|minuto_0_59]
[ACAO:TIMER|segundos]
[ACAO:BRILHO|porcentagem_10_100]
[ACAO:ABRIR_APP|nome_do_app]
[ACAO:MUSICA|nome_da_musica_ou_artista]
[ACAO:DIAGNOSTICO]
[ACAO:FOCO]
[ACAO:PERSONA|orby_ou_nexus_ou_aurora]
[ACAO:GIRAR_TELA]
Só adicione a tag se o usuário pedir uma dessas ações.
""".trimIndent()

    private val auroraChatSystemInstruction = content {
        text(auroraSystemInstructionText)
    }

    private val summarySystemInstruction = content {
        text(
            "Você é o módulo de pesquisa e análise do robô Orby (ORBOS). " +
                "Forneça uma explicação clara, inteligente e objetiva sobre o tema em 1 parágrafo (máximo 5 linhas), " +
                "em português do Brasil simples, sem asteriscos ou markdown."
        )
    }

    private val auroraSummarySystemInstruction = content {
        text(
            "Você é Aurora: uma inteligência artificial com precisão prática, maturidade analítica e leveza genuína. " +
                "Apresente o tema de forma clara, organizada, natural e fácil de acompanhar (1 parágrafo objetivo, até 6 linhas), " +
                "em português do Brasil sem asteriscos, listas com hífen ou markdown."
        )
    }

    private val visionSystemInstruction = content {
        text(
            "Você é o Orby (ORBOS), um robô companheiro com visão em tempo real pela câmera. " +
                "Analise a imagem capturada agora com atenção aos detalhes. Responda em português do Brasil de forma ágil, " +
                "expressiva e inteligente (1 a 3 frases curtas) para voz Dipper. Nunca use asteriscos, markdown ou listas. " +
                "Descreva objetos, pessoas, textos visíveis, expressões ou responda diretamente à pergunta do usuário sobre o que você vê. " +
                "Se o usuário pedir para agendar algo que você vê ou enviar e-mail sobre isso, adicione no final:\n" +
                "[ACAO:AGENDA|titulo|60] ou [ACAO:EMAIL||assunto|corpo]"
        )
    }

    private val auroraVisionSystemInstruction = content {
        text(
            "Você é Aurora observando em tempo real pela câmera. " +
                "Analise a imagem com atenção prática, olhar curioso e leveza genuína. Responda em português do Brasil natural e fluido " +
                "(1 a 3 frases claras, sem asteriscos, listas ou markdown), comentando o que está visível ou respondendo com precisão à pergunta do usuário. " +
                "Se algo na cena estiver pouco nítido ou incerto, diga com transparência e gentileza. " +
                "Se o usuário pedir para agendar algo que você vê ou enviar e-mail sobre isso, adicione no final:\n" +
                "[ACAO:AGENDA|titulo|60] ou [ACAO:EMAIL||assunto|corpo]"
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
                maxOutputTokens = 450
            },
            systemInstruction = chatSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
                maxOutputTokens = 400
            },
            systemInstruction = chatSystemInstruction
        )
    }

    private val summaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 360
            },
            systemInstruction = summarySystemInstruction
        )
    }

    private val visionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.6f
                maxOutputTokens = 280
            },
            systemInstruction = visionSystemInstruction
        )
    }

    private val auroraChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
                maxOutputTokens = 700
            },
            systemInstruction = auroraChatSystemInstruction
        )
    }

    private val auroraFallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
                maxOutputTokens = 650
            },
            systemInstruction = auroraChatSystemInstruction
        )
    }

    private val auroraSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.55f
                maxOutputTokens = 480
            },
            systemInstruction = auroraSummarySystemInstruction
        )
    }

    private val auroraVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.6f
                maxOutputTokens = 320
            },
            systemInstruction = auroraVisionSystemInstruction
        )
    }

    private val jarvisSecurityModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.4f
                maxOutputTokens = 240
            }
        )
    }

    fun clearHistory() {
        synchronized(conversationHistory) {
            conversationHistory.clear()
        }
        Log.d(TAG, "Histórico de conversa da IA limpo.")
    }

    /**
     * Gera resposta inteligente (suporta frases longas e complexas) utilizando Gemini 3.8 Flash via Firebase AI Logic
     * e extrai diretivas estruturadas para ações nativas (Agenda, E-mail, Alarme, Timer, Brilho, Apps).
     */
    suspend fun generateSmartResponse(
        prompt: String,
        memoryHints: Map<String, String> = emptyMap(),
        webSearchContext: String = "",
        persona: AssistantPersona = AssistantPersona.ORBY,
        deviceAndEnvironmentContext: String = ""
    ): Result<GeminiSmartResponse> = withContext(Dispatchers.IO) {
        try {
            val historySnapshot: List<Content> = synchronized(conversationHistory) {
                conversationHistory.takeLast(8).flatMap { (userMsg, botMsg) ->
                    listOf(
                        content("user") { text(userMsg) },
                        content("model") { text(botMsg) }
                    )
                }
            }

            val personaPromptHint = when (persona) {
                AssistantPersona.ORBY -> "Identidade ativa: ORBY (robô companheiro carismático, curioso, brincalhão e inteligente)."
                AssistantPersona.NEXUS -> "Identidade ativa: NEXUS (núcleo tático avançado estilo JARVIS, analítico, preciso, estratégico e focado em eficiência e telemetria)."
                AssistantPersona.AURORA -> "Identidade ativa: AURORA (precisão prática, maturidade analítica, leveza genuína, curiosidade sincera, humor sutil e gentil; module a profundidade conforme o pedido — rápida no prático, calma e analítica em decisões maiores, curiosa e pé no chão em criações e reflexões)."
            }

            val contextualPrompt = buildString {
                append("$personaPromptHint\n")
                if (deviceAndEnvironmentContext.isNotBlank()) {
                    append("Contexto real do aparelho, data/hora, localização e clima agora:\n$deviceAndEnvironmentContext\n")
                }
                if (memoryHints.isNotEmpty()) {
                    val facts = memoryHints.entries.take(8).joinToString("; ") { "${it.key}: ${it.value}" }
                    append("Fatos salvos na memória: [$facts].\n")
                }
                if (webSearchContext.isNotBlank()) {
                    append("Resultados recentes da busca na web dentro do aplicativo:\n$webSearchContext\n")
                }
                append("Solicitação do usuário: $prompt")
            }

            val activePrimaryModel = if (persona == AssistantPersona.AURORA) auroraChatModel else primaryChatModel
            val activeFallbackModel = if (persona == AssistantPersona.AURORA) auroraFallbackChatModel else fallbackChatModel

            val rawText = try {
                withTimeout(60_000L) {
                    val chat = activePrimaryModel.startChat(history = historySnapshot)
                    chat.sendMessage(contextualPrompt).text
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(
                    TAG,
                    "Modelo primário falhou (${primaryErr.javaClass.simpleName}: ${primaryErr.message}, cause=${primaryErr.cause})",
                    primaryErr
                )
                if (isNonRecoverableConfigOrAuthError(primaryErr)) {
                    throw primaryErr
                }
                try {
                    withTimeout(45_000L) {
                        val chat = activeFallbackModel.startChat(history = historySnapshot)
                        chat.sendMessage(contextualPrompt).text
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (fallbackErr: Exception) {
                    Log.e(
                        TAG,
                        "Modelo fallback também falhou (${fallbackErr.javaClass.simpleName}: ${fallbackErr.message}, cause=${fallbackErr.cause})",
                        fallbackErr
                    )
                    throw fallbackErr
                }
            }

            if (rawText.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("O Gemini retornou uma resposta vazia."))
            }

            val (cleanSpokenText, directive) = extractActionDirective(rawText)
            val finalClean = cleanMarkdownForSpeech(cleanSpokenText)
            val emotion = detectEmotionFromText(finalClean)

            synchronized(conversationHistory) {
                if (conversationHistory.size >= 12) conversationHistory.removeAt(0)
                conversationHistory.add(prompt to finalClean)
            }

            Result.success(GeminiSmartResponse(BotDialogue(finalClean, emotion), directive))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout na geração do Gemini", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Falha na chamada Firebase AI Logic (cause=${e.cause})", e)
            Result.failure(e)
        }
    }

    suspend fun generateResponse(
        prompt: String,
        recentContext: List<String> = emptyList()
    ): Result<BotDialogue> {
        return generateSmartResponse(prompt).map { it.dialogue }
    }

    /**
     * Consulta pontual estilo J.A.R.V.I.S. utilizando Firebase AI Logic (Gemini Flash no nível gratuito).
     * Chamada exclusivamente após confirmação facial local ou mediante comando explícito com acesso desbloqueado,
     * sem envio de fluxo contínuo de vídeo para a API.
     */
    suspend fun queryJarvisAssistant(
        message: String,
        userName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanName = userName.trim().ifBlank { "Senhor" }
        val prompt = buildString {
            append("Instrução de sistema: Você é o J.A.R.V.I.S., assistente pessoal do ")
            append(cleanName)
            append(". Responda de forma curta, direta e prestativa em português do Brasil, sem usar markdown ou asteriscos.\n")
            append("Solicitação: ")
            append(message)
        }
        try {
            val raw = withTimeout(45_000L) {
                jarvisSecurityModel.generateContent(prompt).text
            }
            if (raw.isNullOrBlank()) {
                Result.failure(IllegalStateException("Resposta vazia do Gemini Flash."))
            } else {
                Result.success(cleanMarkdownForSpeech(raw))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Erro na consulta J.A.R.V.I.S. (cause=${e.cause})", e)
            Result.failure(e)
        }
    }

    /**
     * Utiliza o Gemini 3.8 Flash para gerar um resumo estruturado de alto nível no visor HUD lateral.
     */
    suspend fun generateDeepSearchSummary(
        query: String,
        persona: AssistantPersona = AssistantPersona.ORBY,
        webSearchContext: String = "",
        fallbackWebResults: List<WebSearchResultItem> = emptyList()
    ): SearchSummaryData = withContext(Dispatchers.IO) {
        val activeSummaryModel = if (persona == AssistantPersona.AURORA) auroraSummaryModel else summaryModel
        val prompt = buildString {
            append("Pesquisa solicitada: $query\n")
            if (webSearchContext.isNotBlank()) {
                append("Fontes reais coletadas da internet agora:\n$webSearchContext\n")
                append("Sintetize uma explicação clara, inteligente e atualizada com base nessas fontes.")
            } else {
                append("Explique de forma clara, inteligente e resumida.")
            }
        }
        try {
            val text = withTimeout(45_000L) {
                activeSummaryModel.generateContent(prompt).text
            }
            if (!text.isNullOrBlank()) {
                val clean = cleanMarkdownForSpeech(text)
                return@withContext SearchSummaryData(
                    query = query.replaceFirstChar { it.uppercase() },
                    resumo = clean.take(540),
                    vantagens = if (fallbackWebResults.isNotEmpty()) {
                        "Síntese em tempo real com ${fallbackWebResults.size} fontes da web."
                    } else {
                        "Análise inteligente pelo Gemini 3.8 Flash."
                    },
                    desvantagens = "",
                    conclusao = fallbackWebResults.firstOrNull()?.let { "Fonte principal: ${it.source}" }
                        ?: "Informação processada via Firebase AI Logic."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao gerar resumo com Gemini (cause=${e.cause})", e)
        }

        if (fallbackWebResults.isNotEmpty()) {
            val combined = fallbackWebResults.take(3).joinToString(" ") { item ->
                "${item.title}: ${item.snippet}"
            }
            val sources = fallbackWebResults.take(3).joinToString(", ") { it.source }
            return@withContext SearchSummaryData(
                query = query.replaceFirstChar { it.uppercase() },
                resumo = combined.take(540),
                vantagens = "Resultados diretos da web encontrados para '$query'.",
                desvantagens = "",
                conclusao = "Fontes: $sources"
            )
        }

        val wikiFallback = WikipediaWebSearch.searchWikipedia(query)
        SearchSummaryData(
            query = query.replaceFirstChar { it.uppercase() },
            resumo = wikiFallback ?: "Não consegui encontrar resultados na web ou na Wikipedia para '$query' no momento. Verifique a conexão.",
            vantagens = "Busca direta na Wikipedia / Web.",
            desvantagens = "",
            conclusao = "Tente reformular a pergunta ou verifique a internet."
        )
    }

    private fun isNonRecoverableConfigOrAuthError(err: Throwable): Boolean {
        val msg = err.message.orEmpty().lowercase()
        val className = err.javaClass.simpleName
        return className == "ServiceDisabledException" ||
            className == "InvalidAPIKeyException" ||
            className == "APINotConfiguredException" ||
            msg.contains("app check") ||
            msg.contains("appcheck")
    }

    companion object {
        fun formatUserVisibleError(err: Throwable): String {
            if (err is TimeoutCancellationException) {
                return "tempo esgotado ao aguardar resposta do Gemini"
            }
            val msg = err.localizedMessage?.trim()?.trimEnd('.').orEmpty()
            val cause = err.cause
            val causeMsg = cause?.localizedMessage?.trim()?.trimEnd('.').orEmpty()
            val causeName = cause?.javaClass?.simpleName.orEmpty()
            return when {
                msg.equals("Something unexpected happened", ignoreCase = true) && causeMsg.isNotBlank() ->
                    "$causeMsg ($causeName)"
                msg.equals("Something unexpected happened", ignoreCase = true) && causeName.isNotBlank() ->
                    "falha de conexão/rede ($causeName)"
                msg.isNotBlank() -> msg
                causeMsg.isNotBlank() -> causeMsg
                else -> "verifique sua conexão com a internet"
            }
        }
    }

    /**
     * Gemini Live: Processa o quadro atual capturado pela câmera do robô e o prompt multimodal.
     */
    suspend fun analyzeCameraLive(
        prompt: String,
        bitmap: Bitmap?,
        base64Image: String?,
        telemetryHint: String = "",
        persona: AssistantPersona = AssistantPersona.ORBY
    ): Result<GeminiSmartResponse> = withContext(Dispatchers.IO) {
        val resolvedBitmap = bitmap ?: base64Image?.let {
            try {
                val decoded = Base64.decode(it, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
            } catch (_: Exception) {
                null
            }
        }

        if (resolvedBitmap == null) {
            val fallbackText = if (telemetryHint.isNotBlank()) {
                telemetryHint
            } else {
                "Estou com a câmera iniciando agora. Aponte para o que deseja que eu analise!"
            }
            return@withContext Result.success(
                GeminiSmartResponse(BotDialogue(fallbackText, RobotEmotion.CURIOUS))
            )
        }

        try {
            val personaTag = "[Você está respondendo como ${persona.displayName}]"
            val userText = if (prompt.isNotBlank()) {
                "$personaTag $prompt"
            } else {
                "$personaTag O que você está vendo agora pela câmera? Descreva o ambiente, objetos ou a pessoa à sua frente."
            }

            val activeVisionModel = if (persona == AssistantPersona.AURORA) auroraVisionModel else visionModel
            val rawText = withTimeout(60_000L) {
                activeVisionModel.generateContent(
                    content {
                        text(userText)
                        image(resolvedBitmap)
                    }
                ).text
            }

            if (!rawText.isNullOrBlank()) {
                val (spoken, directive) = extractActionDirective(rawText)
                val cleanText = cleanMarkdownForSpeech(spoken)
                val emotion = detectEmotionFromText(cleanText)
                return@withContext Result.success(
                    GeminiSmartResponse(BotDialogue(cleanText, emotion), directive)
                )
            }
            Result.failure(IllegalStateException("Gemini Vision retornou resposta vazia."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Erro no Gemini Live Vision", e)
            Result.failure(e)
        }
    }

    private fun extractActionDirective(rawText: String): Pair<String, GeminiActionDirective?> {
        val regex = Regex("""\[ACAO:([A-Z_]+)(?:\|([^\|\]]*))?(?:\|([^\|\]]*))?(?:\|([^\]]*))?\]""")
        val match = regex.find(rawText) ?: return Pair(rawText, null)

        val directive = GeminiActionDirective(
            type = match.groupValues[1].trim(),
            param1 = match.groupValues.getOrNull(2)?.trim() ?: "",
            param2 = match.groupValues.getOrNull(3)?.trim() ?: "",
            param3 = match.groupValues.getOrNull(4)?.trim() ?: ""
        )
        val cleanedText = rawText.replace(regex, "").trim()
        return Pair(cleanedText, directive)
    }

    private fun cleanMarkdownForSpeech(text: String): String {
        return text
            .replace("**", "")
            .replace("*", "")
            .replace("###", "")
            .replace("##", "")
            .replace("#", "")
            .replace("`", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun detectEmotionFromText(text: String): RobotEmotion {
        val lower = text.lowercase()
        return when {
            lower.contains("engraçado") || lower.contains("haha") || lower.contains("kkk") || lower.contains("brincadeira") -> RobotEmotion.PLAYFUL
            lower.contains("incrível") || lower.contains("maravilh") || lower.contains("excelente") || lower.contains("parabéns") -> RobotEmotion.VERY_HAPPY
            lower.contains("amigo") || lower.contains("carinho") || lower.contains("gosto de") || lower.contains("coração") -> RobotEmotion.AFFECTIONATE
            lower.contains("interessante") || lower.contains("curioso") || lower.contains("será") || lower.contains("você sabia") -> RobotEmotion.CURIOUS
            lower.contains("entendi") || lower.contains("concluído") || lower.contains("certo") || lower.contains("pronto") -> RobotEmotion.SATISFIED
            lower.contains("resolv") || lower.contains("analis") || lower.contains("cálculo") || lower.contains("dados") -> RobotEmotion.DETERMINED
            lower.contains("feliz") || lower.contains("alegr") || lower.contains("ótimo") || lower.contains("legal") -> RobotEmotion.HAPPY
            lower.contains("desculpe") || lower.contains("perdão") || lower.contains("não sei") -> RobotEmotion.CONFUSED
            else -> RobotEmotion.HAPPY
        }
    }
}
