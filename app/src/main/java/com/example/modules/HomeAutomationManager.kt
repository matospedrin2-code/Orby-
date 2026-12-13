package com.example.modules

class HomeAutomationManager {

    private val estadoDispositivos = mutableMapOf<String, String>()

    @Synchronized
    fun gerenciarCasa(comodo: String, acao: String): String {
        val c = comodo.lowercase().trim()
        val a = acao.lowercase().trim()

        val comandosValidos = listOf("ligar", "desligar", "abrir", "fechar", "ativar", "desativar")
        val acaoIdentificada = comandosValidos.firstOrNull { a.contains(it) }

        return if (acaoIdentificada != null) {
            val status = when (acaoIdentificada) {
                "ligar", "ativar" -> "LIGADO"
                "desligar", "desativar" -> "DESLIGADO"
                "abrir" -> "ABERTO"
                "fechar" -> "FECHADO"
                else -> acaoIdentificada.uppercase()
            }
            estadoDispositivos[c] = status
            "Sucesso: ${status} dispositivo no cômodo '$c'."
        } else {
            "Comando inválido '$acao' para o cômodo '$c'."
        }
    }

    @Synchronized
    fun getStatus(): Map<String, String> {
        return estadoDispositivos.toMap()
    }
}
