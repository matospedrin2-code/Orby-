package com.example.modules

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocalMemoryManager(private val context: Context) {

    private val fileNameMemoria = "memoria_assistente.json"
    private val fileNameLembretes = "lembretes_diarios.json"

    private fun getFileMemoria(): File = File(context.filesDir, fileNameMemoria)
    private fun getFileLembretes(): File = File(context.filesDir, fileNameLembretes)

    // ==========================================
    // 1. FATOS DA MEMÓRIA (CHAVE-VALOR)
    // ==========================================
    @Synchronized
    fun carregarMemoria(): Map<String, String> {
        val file = getFileMemoria()
        if (!file.exists()) return emptyMap()
        return try {
            val content = file.readText(Charsets.UTF_8)
            val json = JSONObject(content)
            val map = mutableMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = json.optString(key)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    @Synchronized
    fun lembrarFato(chave: String, valor: String): Boolean {
        return try {
            val current = carregarMemoria().toMutableMap()
            current[chave.trim().lowercase()] = valor.trim()
            val json = JSONObject()
            for ((k, v) in current) {
                json.put(k, v)
            }
            getFileMemoria().writeText(json.toString(4), Charsets.UTF_8)
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun consultarMemoria(chave: String): String {
        val dados = carregarMemoria()
        return dados[chave.trim().lowercase()] ?: "Informação não encontrada na minha memória."
    }

    // ==========================================
    // 2. LEMBRETES DIÁRIOS
    // ==========================================
    private fun getTodayDateStr(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    @Synchronized
    fun salvarLembrete(tarefa: String, data: String? = null): Boolean {
        if (tarefa.isBlank()) return false
        val targetDate = if (data.isNullOrBlank()) getTodayDateStr() else data.trim()
        val file = getFileLembretes()
        return try {
            val root = if (file.exists()) {
                try {
                    JSONObject(file.readText(Charsets.UTF_8))
                } catch (_: Exception) {
                    JSONObject()
                }
            } else {
                JSONObject()
            }

            val array = if (root.has(targetDate)) {
                root.getJSONArray(targetDate)
            } else {
                JSONArray().also { root.put(targetDate, it) }
            }

            array.put(tarefa.trim())
            file.writeText(root.toString(4), Charsets.UTF_8)
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun consultarLembretes(data: String? = null): List<String> {
        val targetDate = if (data.isNullOrBlank()) getTodayDateStr() else data.trim()
        val file = getFileLembretes()
        if (!file.exists()) return emptyList()
        return try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            if (!root.has(targetDate)) return emptyList()
            val array = root.getJSONArray(targetDate)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun apagarFato(chave: String): Boolean {
        return try {
            val current = carregarMemoria().toMutableMap()
            current.remove(chave.trim().lowercase())
            val json = JSONObject()
            for ((k, v) in current) {
                json.put(k, v)
            }
            getFileMemoria().writeText(json.toString(4), Charsets.UTF_8)
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun limparLembretes(): Boolean {
        return try {
            val file = getFileLembretes()
            if (file.exists()) {
                file.delete()
            } else true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun limparTodaMemoria(): Boolean {
        val memOk = try {
            val file = getFileMemoria()
            if (file.exists()) file.delete() else true
        } catch (_: Exception) {
            false
        }
        val remOk = limparLembretes()
        return memOk && remOk
    }

    @Synchronized
    fun limparMemoriaLegadaUmaVez() {
        try {
            val prefs = context.getSharedPreferences("orbos_memory_maintenance", Context.MODE_PRIVATE)
            val alreadyWiped = prefs.getBoolean("v2_ai_logic_wipe_done", false)
            if (!alreadyWiped) {
                limparTodaMemoria()
                prefs.edit().putBoolean("v2_ai_logic_wipe_done", true).apply()
            }
        } catch (_: Exception) {}
    }
}
