package com.example.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val WIKI_TAG = "WikipediaWebSearch"
private const val WIKI_USER_AGENT = "OrbyAssistant/2.0 (Android; https://orbos.app)"

/**
 * Motor de Pesquisa Web Gratuito via Wikimedia / Wikipedia REST API.
 * Sem necessidade de chaves de API externas ou serviços pagos.
 */
object WikipediaWebSearch {

    suspend fun searchWikipedia(query: String): String? = withContext(Dispatchers.IO) {
        val cleanQuery = cleanSearchQuery(query).ifBlank { query.trim() }
        if (cleanQuery.isBlank()) return@withContext null

        searchInLang(cleanQuery, "pt") ?: searchInLang(cleanQuery, "en")
    }

    private fun searchInLang(cleanQuery: String, lang: String): String? {
        try {
            val directSummary = fetchSummary(cleanQuery, lang)
            if (!directSummary.isNullOrBlank()) {
                return directSummary
            }

            val encodedQuery = URLEncoder.encode(cleanQuery, "UTF-8")
            val searchApiUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&srlimit=3&format=json&utf8=1"
            val conn = (URL(searchApiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", WIKI_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonStr)
                val searchArray = root.optJSONObject("query")?.optJSONArray("search")
                if (searchArray != null && searchArray.length() > 0) {
                    val topObj = searchArray.getJSONObject(0)
                    val topTitle = topObj.optString("title")
                    if (topTitle.isNotBlank()) {
                        val fallbackSummary = fetchSummary(topTitle, lang)
                        if (!fallbackSummary.isNullOrBlank()) {
                            return fallbackSummary
                        }
                    }
                    val snippet = topObj.optString("snippet")
                        .replace(Regex("<[^>]*>"), "")
                        .replace("&quot;", "\"")
                        .replace("&amp;", "&")
                        .trim()
                    if (snippet.isNotBlank()) return snippet
                }
            }
        } catch (e: Exception) {
            Log.w(WIKI_TAG, "Wikipedia ($lang) search failed for '$cleanQuery': ${e.message}")
        }
        return null
    }

    private fun fetchSummary(title: String, lang: String): String? {
        return try {
            val encodedTitle = URLEncoder.encode(title.trim().replace(" ", "_"), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
            val conn = (URL(summaryUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", WIKI_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonStr)
                if (root.optString("type") == "disambiguation") return null
                val extract = root.optString("extract")
                if (extract.isNotBlank()) {
                    val sentences = extract.split(Regex("(?<=[.!?])\\s+"))
                    if (sentences.isNotEmpty()) {
                        sentences.take(3).joinToString(" ")
                    } else {
                        extract
                    }
                } else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun cleanSearchQuery(query: String): String {
        return query.lowercase()
            .replace(Regex("""\b(na internet|pela internet|da internet|na web|pela web|no google|no buscador|online)\b"""), " ")
            .replace(Regex("""\b(por favor|pra mim|para mim|me diz|me diga|me fala|fala|me conta|conta|me explica|explica)\b"""), " ")
            .replace("o que é ", " ")
            .replace("o que e ", " ")
            .replace("o que são ", " ")
            .replace("o que sao ", " ")
            .replace("quem é ", " ")
            .replace("quem e ", " ")
            .replace("quem foi ", " ")
            .replace("quais são ", " ")
            .replace("quais sao ", " ")
            .replace("qual é ", " ")
            .replace("qual e ", " ")
            .replace("pesquise sobre ", " ")
            .replace("pesquisar sobre ", " ")
            .replace("pesquisa sobre ", " ")
            .replace("pesquise ", " ")
            .replace("pesquisar ", " ")
            .replace("pesquisa ", " ")
            .replace("procure sobre ", " ")
            .replace("procure por ", " ")
            .replace("procurar ", " ")
            .replace("procure ", " ")
            .replace("busque por ", " ")
            .replace("buscar por ", " ")
            .replace("busque ", " ")
            .replace("buscar ", " ")
            .replace("quero saber sobre ", " ")
            .replace("quero saber ", " ")
            .replace("significado de ", " ")
            .replace("o significado de ", " ")
            .replace("definição de ", " ")
            .replace("?", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
