package com.example.modules

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings

/**
 * Módulo Universal de Abertura de Aplicativos do Celular (Android).
 * Refinado e com parser de comandos limpos para encontrar e abrir qualquer app instalado.
 */
class AppLauncherManager(private val context: Context) {

    /**
     * Remove palavras de controle e o nome do robô para isolar o nome do aplicativo.
     */
    fun limparTermoApp(textoUsuario: String): String {
        val palavrasRemover = listOf(
            "orby", "orbi", "abra", "abrir", "iniciar", "inicie", "executar", "execute",
            "o", "a", "os", "as", "no", "na", "aplicativo", "app", "de", "do", "da", "por", "favor"
        )
        var limpo = textoUsuario.lowercase().trim()
        for (p in palavrasRemover) {
            limpo = limpo.replace(Regex("\\b$p\\b"), " ")
        }
        return limpo.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Tenta abrir o aplicativo solicitado pelo usuário.
     */
    fun abrirApp(termoUsuario: String): Pair<Boolean, String> {
        val appAlvo = limparTermoApp(termoUsuario)
        if (appAlvo.isBlank()) return Pair(false, "")

        // 1. Mapeamento de Atalhos Diretos e Intents Nativos do Android
        when (appAlvo) {
            "camera", "câmera", "foto", "fotos" -> {
                val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return if (tentarIntent(intent)) Pair(true, "Câmera") else Pair(false, "Câmera")
            }
            "configurações", "configuracoes", "ajustes", "configurar" -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return if (tentarIntent(intent)) Pair(true, "Configurações") else Pair(false, "Configurações")
            }
            "calculadora" -> {
                val intent = Intent().apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_APP_CALCULATOR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tentarIntent(intent)) return Pair(true, "Calculadora")
            }
            "alarme", "relogio", "relógio", "despertador" -> {
                val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tentarIntent(intent)) return Pair(true, "Relógio")
            }
            "arquivos", "downloads", "documentos", "meus arquivos" -> {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse("content://media/external/file"), "*/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tentarIntent(intent)) return Pair(true, "Arquivos")
            }
            "navegador", "internet", "chrome", "google" -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tentarIntent(intent)) return Pair(true, "Navegador")
            }
        }

        // 2. Busca por Nome ou Pacote nos Aplicativos Instalados no Celular
        val pm = context.packageManager
        try {
            val intentMain = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolvedList = pm.queryIntentActivities(intentMain, 0)

            // Busca exata ou que contenha o nome solicitado
            for (resolveInfo in resolvedList) {
                val appLabel = resolveInfo.loadLabel(pm).toString().lowercase()
                val pkgName = resolveInfo.activityInfo.packageName.lowercase()

                if (appLabel == appAlvo || appLabel.contains(appAlvo) || pkgName.contains(appAlvo)) {
                    val launchIntent = pm.getLaunchIntentForPackage(resolveInfo.activityInfo.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        return Pair(true, resolveInfo.loadLabel(pm).toString())
                    }
                }
            }
        } catch (_: Exception) {}

        return Pair(false, appAlvo)
    }

    private fun tentarIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Lista os aplicativos instalados no aparelho para a Micro Pasta do ORBOS.
     */
    fun listarAppsInstalados(limite: Int = 36): List<InstalledAppInfo> {
        val pm = context.packageManager
        return try {
            val intentMain = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolvedList = pm.queryIntentActivities(intentMain, 0)
            resolvedList
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm).toString().trim()
                    if (label.isBlank()) return@mapNotNull null
                    InstalledAppInfo(label = label, packageName = pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .take(limite)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun abrirPorPacote(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }
}

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

