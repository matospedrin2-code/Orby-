package com.example.modules

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import java.util.Calendar

/**
 * Módulo de Ações do Assistente Orby (Gemini Flash & Gemini Live).
 * Integra recursos nativos do sistema: Agenda/Calendário, E-mail, Alarmes, Timers,
 * Previsão do Tempo e Cálculos, funcionando online com Gemini e 100% offline sem gastar API key.
 */
class AssistantActionManager(
    private val context: Context,
    private val localMemory: LocalMemoryManager
) {

    /**
     * Agenda / Calendário: Adiciona um compromisso na agenda do Android e grava na memória local.
     */
    fun criarCompromissoAgenda(
        titulo: String,
        descricao: String = "",
        minutosFuturos: Int = 60
    ): Pair<Boolean, String> {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutosFuturos)
        }

        // 1. Grava na memória persistente do Orby
        localMemory.salvarLembrete("Compromisso: $titulo (${descricao.take(60)})")

        // 2. Dispara Intent oficial do Calendário Android
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, titulo)
            putExtra(CalendarContract.Events.DESCRIPTION, descricao)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, cal.timeInMillis + 3600_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            Pair(true, "Compromisso '$titulo' agendado e salvo na sua agenda!")
        } catch (_: Exception) {
            Pair(true, "Compromisso '$titulo' salvo com sucesso na memória do Orby!")
        }
    }

    /**
     * Abre o aplicativo de Calendário / Agenda do dispositivo.
     */
    fun abrirAgenda(): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("content://com.android.calendar/time")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Pair(true, "Abrindo sua agenda.")
        } catch (_: Exception) {
            Pair(false, "Não foi possível abrir o aplicativo de agenda.")
        }
    }

    /**
     * E-mail: Abre o cliente de e-mail (Gmail/padrão) com destinatário, assunto e corpo já prontos.
     */
    fun redigirEEnviarEmail(
        destinatario: String = "",
        assunto: String,
        corpo: String
    ): Pair<Boolean, String> {
        val mailUri = if (destinatario.isNotBlank()) "mailto:$destinatario" else "mailto:"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(mailUri)
            putExtra(Intent.EXTRA_SUBJECT, assunto)
            putExtra(Intent.EXTRA_TEXT, corpo)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            Pair(true, "E-mail com assunto '$assunto' pronto para você revisar e enviar!")
        } catch (_: Exception) {
            // Fallback genérico de envio de texto caso mailto não encontre handler direto
            try {
                val genericIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, assunto)
                    putExtra(Intent.EXTRA_TEXT, corpo)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericIntent)
                Pair(true, "Abrindo aplicativo para envio do e-mail.")
            } catch (_: Exception) {
                Pair(false, "Nenhum aplicativo de e-mail configurado.")
            }
        }
    }

    /**
     * Alarme: Define um alarme no relógio nativo do Android.
     */
    fun criarAlarme(hora: Int, minuto: Int, mensagem: String = "Alarme do Orby"): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hora.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minuto.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, mensagem)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            val horaFormatada = String.format("%02d:%02d", hora, minuto)
            Pair(true, "Alarme definido para às $horaFormatada!")
        } catch (_: Exception) {
            Pair(false, "Não consegui definir o alarme no sistema.")
        }
    }

    /**
     * Timer / Cronômetro: Define uma contagem regressiva no relógio nativo.
     */
    fun criarTimer(segundos: Int, mensagem: String = "Timer do Orby"): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, segundos.coerceAtLeast(10))
            putExtra(AlarmClock.EXTRA_MESSAGE, mensagem)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            val min = segundos / 60
            val seg = segundos % 60
            val textoTempo = if (min > 0) "$min minutos" else "$seg segundos"
            Pair(true, "Timer de $textoTempo iniciado!")
        } catch (_: Exception) {
            Pair(false, "Não foi possível abrir o timer do sistema.")
        }
    }

    /**
     * Cálculos matemáticos instantâneos offline (sem gastar API key).
     */
    fun calcularExpressao(texto: String): String? {
        val limpo = texto.lowercase()
            .replace("quanto é", "")
            .replace("quanto e", "")
            .replace("calcule", "")
            .replace("qual o resultado de", "")
            .replace("vezes", "*")
            .replace("multiplicado por", "*")
            .replace("dividido por", "/")
            .replace("mais", "+")
            .replace("menos", "-")
            .replace("x", "*")
            .trim()

        val regexSimples = Regex("""([\d.,]+)\s*([+\-*/])\s*([\d.,]+)""")
        val match = regexSimples.find(limpo) ?: return null

        return try {
            val n1 = match.groupValues[1].replace(",", ".").toDouble()
            val op = match.groupValues[2]
            val n2 = match.groupValues[3].replace(",", ".").toDouble()

            val res = when (op) {
                "+" -> n1 + n2
                "-" -> n1 - n2
                "*" -> n1 * n2
                "/" -> if (n2 != 0.0) n1 / n2 else Double.NaN
                else -> return null
            }

            if (res.isNaN()) "Não é possível dividir por zero, Chefe."
            else {
                val formatado = if (res % 1.0 == 0.0) res.toLong().toString() else String.format("%.2f", res)
                "O resultado é $formatado."
            }
        } catch (_: Exception) {
            null
        }
    }
}
