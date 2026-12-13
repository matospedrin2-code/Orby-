package com.example.modules

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/**
 * Gerencia o modo opcional de Launcher do celular (Tela Inicial) para o Orby / ORBOS.
 * Só ativa o componente HOME quando o usuário explicitamente ativa e permite.
 */
class LauncherManager(private val context: Context) {

    private val launcherAliasComponent = ComponentName(
        context.packageName,
        "com.example.OrbyLauncherAlias"
    )

    private val prefs = context.getSharedPreferences("orbos_launcher_prefs", Context.MODE_PRIVATE)

    fun isLauncherModeEnabled(): Boolean {
        return try {
            val state = context.packageManager.getComponentEnabledSetting(launcherAliasComponent)
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                prefs.getBoolean("launcher_mode_enabled", false)
        } catch (_: Exception) {
            prefs.getBoolean("launcher_mode_enabled", false)
        }
    }

    fun isDefaultLauncher(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) {
            false
        }
    }

    fun setLauncherModeEnabled(enabled: Boolean) {
        try {
            val newState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.packageManager.setComponentEnabledSetting(
                launcherAliasComponent,
                newState,
                PackageManager.DONT_KILL_APP
            )
            prefs.edit().putBoolean("launcher_mode_enabled", enabled).apply()
        } catch (_: Exception) {}
    }

    /**
     * Cria o Intent oficial do Android para o usuário permitir e definir o Orby como Launcher padrão.
     */
    fun createRequestDefaultLauncherIntent(): Intent {
        if (!isLauncherModeEnabled()) {
            setLauncherModeEnabled(true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    }
                }
            } catch (_: Exception) {}
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun createHomeSettingsIntent(): Intent {
        return Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
