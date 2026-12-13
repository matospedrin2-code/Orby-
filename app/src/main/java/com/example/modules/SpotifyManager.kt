package com.example.modules

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

class SpotifyManager(private val context: Context) {

    fun controlarSpotify(nomeMusica: String = ""): Boolean {
        return try {
            val uri = if (nomeMusica.isNotBlank()) {
                val encoded = URLEncoder.encode(nomeMusica.trim(), "UTF-8")
                Uri.parse("https://open.spotify.com/search/$encoded")
            } else {
                Uri.parse("https://open.spotify.com")
            }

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
