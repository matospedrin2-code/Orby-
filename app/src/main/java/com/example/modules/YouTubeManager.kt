package com.example.modules

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

class YouTubeManager(private val context: Context) {
    fun reproduzirYouTube(termoPesquisa: String = ""): Boolean {
        return try {
            val uri = if (termoPesquisa.isNotBlank()) {
                val encoded = URLEncoder.encode(termoPesquisa.trim(), "UTF-8")
                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
            } else {
                Uri.parse("https://www.youtube.com")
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
