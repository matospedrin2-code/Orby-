package com.example.modules

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

class WhatsAppManager(private val context: Context) {

    fun mandarWhatsApp(telefone: String, mensagem: String): Boolean {
        return try {
            val cleanPhone = telefone.replace(Regex("[^0-9+]"), "")
            val encodedMessage = URLEncoder.encode(mensagem, "UTF-8")
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMessage")

            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
