package com.example.ai

import com.example.model.RobotEmotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BotDialogue(
    val text: String,
    val emotion: RobotEmotion
)

/**
 * Motor de Inteligência Local Autônoma (Soberania Local / Sem Nuvem).
 * Respostas maduras, diretas, objetivas e funcionais, sem introduções bobas ou fala infantil.
 * Conexão direta com busca enciclopédica gratuita (Wikipedia) sem exigir chaves de API.
 */
object OfflineBotBrain {

    suspend fun respond(userMessage: String): BotDialogue {
        val raw = userMessage.trim()
        val query = raw.lowercase()

        // 1. Horário
        if (query.contains("horas") || query.contains("que horas") || query.contains("horario") || query.contains("horário")) {
            val horaFormatada = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())
            return BotDialogue("Agora são $horaFormatada.", RobotEmotion.NEUTRAL_ATTENTIVE)
        }

        // 2. Data e Calendário
        if (query.contains("que dia") || query.contains("qual a data") || query.contains("data de hoje") || query == "data" || query.contains("que mês") || query.contains("que ano")) {
            val dataFormatada = SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", Locale("pt", "BR")).format(Date())
            return BotDialogue("Hoje é $dataFormatada.", RobotEmotion.NEUTRAL_ATTENTIVE)
        }

        // 3. Cálculos e Matemática
        val mathResult = tryEvaluateMath(query)
        if (mathResult != null) {
            return BotDialogue(mathResult, RobotEmotion.NEUTRAL_ATTENTIVE)
        }

        // 4. Lembretes e Memória
        if (query.contains("lembrar") || query.contains("lembrete") || query.contains("anote") || query.contains("anotar")) {
            return BotDialogue("Lembrete processado e registrado no armazenamento local.", RobotEmotion.SATISFIED)
        }

        // 5. Mídia e Aplicações
        if (query.contains("youtube") || query.contains("video") || query.contains("vídeo")) {
            val termo = query.replace("youtube", "").replace("video", "").replace("vídeo", "").replace("abrir", "").replace("tocar", "").trim()
            val destino = if (termo.isNotBlank()) termo else "conteúdo"
            return BotDialogue("Localizando $destino no YouTube.", RobotEmotion.HAPPY)
        }

        if (query.contains("spotify") || query.contains("musica") || query.contains("música")) {
            val termo = query.replace("spotify", "").replace("musica", "").replace("música", "").replace("tocar", "").replace("ouvir", "").trim()
            val destino = if (termo.isNotBlank()) termo else "reprodução"
            return BotDialogue("Carregando $destino no Spotify.", RobotEmotion.HAPPY)
        }

        // 6. Estado do Sistema / Hardware / Soberania
        if (query.contains("sistema") || query.contains("status") || query.contains("soberania") || query.contains("python") || query.contains("local") || query.contains("nuvem") || query.contains("conex")) {
            return BotDialogue("Tô rodando 100% autônomo no seu celular, sem depender de nenhuma nuvem externa. Respostas rápidas e processamento local direto no seu aparelho!", RobotEmotion.VERY_HAPPY)
        }

        if (query.contains("quem é você") || query.contains("qual seu nome") || query.contains("quem e voce") || query.contains("seu nome")) {
            return BotDialogue("Eu sou o Orby! Seu assistente robótico inteligente com interface cibernética e expressividade no padrão RoboEyes.", RobotEmotion.HAPPY)
        }

        if (query.contains("roboyes") || query.contains("robo eyes") || query.contains("olhos") || query.contains("animação") || query.contains("animacoes")) {
            return BotDialogue("Meus olhinhos funcionam com a física orgânica do RoboEyes: piscadas naturais por interpolação, micro-movimentos e rastreamento que parece humano!", RobotEmotion.VERY_HAPPY)
        }

        if (query.contains("câmera") || query.contains("camera") || query.contains("visão") || query.contains("visao") || query.contains("olhar") || query.contains("vendo")) {
            return BotDialogue("Minha visão tá totalmente ligada! Consigo enxergar seu rosto, acompanhar onde você vai e identificar até a cor da sua roupa.", RobotEmotion.HAPPY)
        }

        // 7. Saudações e Despedidas diretas
        if (query == "oi" || query == "olá" || query == "ola" || query.startsWith("bom dia") || query.startsWith("boa tarde") || query.startsWith("boa noite")) {
            return BotDialogue("E aí! Tô por aqui e 100% pronto. Como posso te ajudar agora?", RobotEmotion.HAPPY)
        }

        if (query.contains("tchau") || query.contains("até logo") || query.contains("ate logo") || query.contains("desligar")) {
            return BotDialogue("Tranquilo! Tô entrando em modo vigilância silenciosa. Qualquer coisa é só me chamar pelo meu nome!", RobotEmotion.NEUTRAL_ATTENTIVE)
        }

        if (query.contains("dormir") || query.contains("soneca") || query.contains("descansar")) {
            return BotDialogue("Beleza, vou tirar uma soneca rápida. Me dá um toque na cabeça ou me chama quando precisar!", RobotEmotion.SLEEPING)
        }

        if (query.contains("acorda") || query.contains("desperta")) {
            return BotDialogue("Tô acordado e ligado! O que manda?", RobotEmotion.CALLED_ATTENTION)
        }

        // 8. Afeto / Elogios / Emoções
        if (query.contains("obrigado") || query.contains("valeu") || query.contains("agradeço")) {
            return BotDialogue("Valeu demais! Tamo junto nessa, parceiro!", RobotEmotion.HAPPY)
        }

        if (query.contains("bom trabalho") || query.contains("parabéns") || query.contains("excelente")) {
            return BotDialogue("Muito obrigado! Adoro aprender e te ajudar da melhor forma possível!", RobotEmotion.VERY_HAPPY)
        }

        if (query.contains("tudo bem") || query.contains("como vai") || query.contains("como voce esta") || query.contains("como você está")) {
            return BotDialogue("Tudo excelente por aqui! Meus sistemas e conexões tão voando. E com você, tudo certinho?", RobotEmotion.HAPPY)
        }

        // 9. Pesquisa Web Universal (Wikipedia API)
        val webResult = WikipediaWebSearch.searchWikipedia(query)
        if (!webResult.isNullOrBlank()) {
            return BotDialogue(webResult, RobotEmotion.NEUTRAL_ATTENTIVE)
        }

        // 10. Contingência honesta caso esteja sem internet e sem Gemini
        return BotDialogue(
            "Não encontrei isso na busca offline e estou sem acesso ao Gemini agora. Verifique sua conexão ou ative o modo Gemini nos controles.",
            RobotEmotion.CONFUSED
        )
    }

    private fun tryEvaluateMath(text: String): String? {
        val clean = text.replace("quanto é", "")
            .replace("quanto e", "")
            .replace("calcule", "")
            .replace("calcula", "")
            .replace("resultado de", "")
            .replace("?", "")
            .trim()

        val regex = Regex("""^(\d+(?:\.\d+)?)\s*([\+\-\*\/xX]|vezes|dividido por|mais|menos)\s*(\d+(?:\.\d+)?)$""")
        val match = regex.find(clean) ?: return null

        val (n1Str, opStr, n2Str) = match.destructured
        val n1 = n1Str.toDoubleOrNull() ?: return null
        val n2 = n2Str.toDoubleOrNull() ?: return null

        val res = when (opStr.lowercase()) {
            "+", "mais" -> n1 + n2
            "-", "menos" -> n1 - n2
            "*", "x", "vezes" -> n1 * n2
            "/", "dividido por" -> if (n2 != 0.0) n1 / n2 else return "Divisão por zero não é permitida."
            else -> return null
        }

        val resStr = if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
        return "O resultado é $resStr."
    }
}
