package com.example.ai

import android.text.Html
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit

private const val TAG = "InAppWebSearch"

data class WebSearchResultItem(
    val title: String,
    val snippet: String,
    val source: String,
    val url: String = ""
)

/**
 * Motor de Busca Web Multi-Fonte Gratuito dentro do próprio ORBOS.
 * Combina DuckDuckGo Web (HTML/Lite) + Google News RSS (PT-BR) + Wikipedia PT/EN + DuckDuckGo Instant Answer
 * em paralelo com limite rígido de latência para respostas ultrarrápidas.
 */
object InAppWebSearchEngine {

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    private const val WIKI_USER_AGENT = "VorqenAssistant/2.0 (Android; https://vorqen.app)"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2200, TimeUnit.MILLISECONDS)
            .readTimeout(3000, TimeUnit.MILLISECONDS)
            .callTimeout(3600, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun searchWeb(query: String): List<WebSearchResultItem> = withContext(Dispatchers.IO) {
        val clean = WikipediaWebSearch.cleanSearchQuery(query).ifBlank { query.trim() }
        if (clean.isBlank()) return@withContext emptyList()

        val ddgInstantList = ConcurrentLinkedQueue<WebSearchResultItem>()
        val wikiPtList = ConcurrentLinkedQueue<WebSearchResultItem>()
        val newsList = ConcurrentLinkedQueue<WebSearchResultItem>()
        val ddgHtmlList = ConcurrentLinkedQueue<WebSearchResultItem>()

        // Dispara todas as fontes em paralelo e retorna em até 2,2s o melhor conjunto já obtido
        withTimeoutOrNull(2200L) {
            val jobs = listOf(
                launch { ddgInstantList.addAll(searchDuckDuckGoInstant(clean)) },
                launch { wikiPtList.addAll(searchWikipedia(clean, "pt")) },
                launch { newsList.addAll(searchGoogleNewsRss(clean)) },
                launch { ddgHtmlList.addAll(searchDuckDuckGoHtml(clean)) }
            )
            jobs.joinAll()
        }

        val merged = mutableListOf<WebSearchResultItem>()
        merged.addAll(ddgInstantList)
        merged.addAll(ddgHtmlList)
        merged.addAll(wikiPtList)
        merged.addAll(newsList)

        if (merged.isEmpty()) {
            withTimeoutOrNull(1800L) {
                merged.addAll(searchWikipedia(clean, "en"))
            }
        }

        merged
            .filter { it.title.isNotBlank() && it.snippet.isNotBlank() }
            .distinctBy { it.title.lowercase().take(48) }
            .take(6)
    }

    private fun searchDuckDuckGoHtml(query: String): List<WebSearchResultItem> {
        val results = mutableListOf<WebSearchResultItem>()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val html = executeGet(
                "https://html.duckduckgo.com/html/?q=$encoded&kl=br-pt",
                userAgent = BROWSER_USER_AGENT
            ) ?: return emptyList()

            val blockRegex = Regex(
                """<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>.*?<a[^>]*class="result__snippet"[^>]*>(.*?)</a>""",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
            for (match in blockRegex.findAll(html)) {
                val rawHref = decodeHtml(match.groupValues[1])
                val destUrl = extractDuckDuckGoTargetUrl(rawHref)
                val title = stripHtml(match.groupValues[2])
                val snippet = stripHtml(match.groupValues[3])
                if (title.isNotBlank() && snippet.isNotBlank()) {
                    results.add(
                        WebSearchResultItem(
                            title = title.take(80),
                            snippet = snippet.take(260),
                            source = extractHostLabel(destUrl).ifBlank { "Web" },
                            url = destUrl
                        )
                    )
                }
                if (results.size >= 4) break
            }

            // Caso o HTML compacto venha sem result__snippet como <a> (às vezes é <div>)
            if (results.isEmpty()) {
                val titleOnlyRegex = Regex(
                    """<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>""",
                    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
                )
                val snippetOnlyRegex = Regex(
                    """class="result__snippet"[^>]*>(.*?)</(?:a|div|span)>""",
                    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
                )
                val titles = titleOnlyRegex.findAll(html).toList()
                val snippets = snippetOnlyRegex.findAll(html).toList()
                for (i in 0 until minOf(titles.size, 4)) {
                    val destUrl = extractDuckDuckGoTargetUrl(decodeHtml(titles[i].groupValues[1]))
                    val title = stripHtml(titles[i].groupValues[2])
                    val snippet = snippets.getOrNull(i)?.let { stripHtml(it.groupValues[1]) }.orEmpty()
                    if (title.isNotBlank()) {
                        results.add(
                            WebSearchResultItem(
                                title = title.take(80),
                                snippet = snippet.ifBlank { title }.take(260),
                                source = extractHostLabel(destUrl).ifBlank { "Web" },
                                url = destUrl
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo HTML search failed: ${e.message}")
        }
        return results
    }

    private fun searchGoogleNewsRss(query: String): List<WebSearchResultItem> {
        val results = mutableListOf<WebSearchResultItem>()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val xml = executeGet(
                "https://news.google.com/rss/search?q=$encoded&hl=pt-BR&gl=BR&ceid=BR:pt-419",
                userAgent = WIKI_USER_AGENT
            ) ?: return emptyList()

            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var currentTag = ""
            var itemTitle = ""
            var itemLink = ""
            var itemDesc = ""
            var itemSource = ""

            while (eventType != XmlPullParser.END_DOCUMENT && results.size < 3) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.orEmpty().lowercase()
                        if (currentTag == "item") {
                            insideItem = true
                            itemTitle = ""
                            itemLink = ""
                            itemDesc = ""
                            itemSource = ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideItem) {
                            when (currentTag) {
                                "title" -> itemTitle += parser.text
                                "link" -> itemLink += parser.text
                                "description" -> itemDesc += parser.text
                                "source" -> itemSource += parser.text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val endName = parser.name.orEmpty().lowercase()
                        if (endName == "item" && insideItem) {
                            insideItem = false
                            val cleanTitle = stripHtml(itemTitle)
                            val cleanSnippet = stripHtml(itemDesc).ifBlank { cleanTitle }
                            if (cleanTitle.isNotBlank()) {
                                results.add(
                                    WebSearchResultItem(
                                        title = cleanTitle.take(90),
                                        snippet = cleanSnippet.take(240),
                                        source = itemSource.trim().ifBlank { "Google Notícias" },
                                        url = itemLink.trim()
                                    )
                                )
                            }
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Google News RSS search failed: ${e.message}")
        }
        return results
    }

    private fun searchWikipedia(query: String, lang: String): List<WebSearchResultItem> {
        val results = mutableListOf<WebSearchResultItem>()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val apiUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=3&format=json&utf8=1"
            val jsonText = executeGet(apiUrl, userAgent = WIKI_USER_AGENT) ?: return emptyList()
            val root = JSONObject(jsonText)
            val arr = root.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                val rawSnippet = stripHtml(obj.optString("snippet"))
                if (title.isNotBlank() && rawSnippet.isNotBlank()) {
                    val pageUrl = "https://$lang.wikipedia.org/wiki/" + URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
                    results.add(
                        WebSearchResultItem(
                            title = title,
                            snippet = rawSnippet,
                            source = if (lang == "pt") "Wikipedia" else "Wikipedia EN",
                            url = pageUrl
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia ($lang) search failed: ${e.message}")
        }
        return results
    }

    private fun searchDuckDuckGoInstant(query: String): List<WebSearchResultItem> {
        val results = mutableListOf<WebSearchResultItem>()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val ddgUrl = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val jsonText = executeGet(ddgUrl, userAgent = WIKI_USER_AGENT) ?: return emptyList()
            val root = JSONObject(jsonText)
            val abstractText = root.optString("AbstractText")
            val heading = root.optString("Heading").ifBlank { query }
            val abstractUrl = root.optString("AbstractURL")
            if (abstractText.isNotBlank()) {
                results.add(
                    WebSearchResultItem(
                        title = heading,
                        snippet = abstractText.take(260),
                        source = root.optString("AbstractSource").ifBlank { "DuckDuckGo" },
                        url = abstractUrl
                    )
                )
            }

            val related = root.optJSONArray("RelatedTopics")
            if (related != null && results.size < 3) {
                for (i in 0 until minOf(related.length(), 2)) {
                    val item = related.optJSONObject(i) ?: continue
                    val text = item.optString("Text")
                    val firstUrl = item.optString("FirstURL")
                    if (text.isNotBlank()) {
                        results.add(
                            WebSearchResultItem(
                                title = text.substringBefore(" - ").take(60),
                                snippet = text.take(220),
                                source = "Web Instant",
                                url = firstUrl
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo Instant search failed: ${e.message}")
        }
        return results
    }

    private fun executeGet(url: String, userAgent: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "HTTP ${resp.code} for $url")
                return null
            }
            return resp.body?.string()
        }
    }

    private fun extractDuckDuckGoTargetUrl(rawHref: String): String {
        val href = if (rawHref.startsWith("//")) "https:$rawHref" else rawHref
        val uddgMatch = Regex("[?&]uddg=([^&]+)").find(href)
        if (uddgMatch != null) {
            return try {
                URLDecoder.decode(uddgMatch.groupValues[1], "UTF-8")
            } catch (_: Exception) {
                href
            }
        }
        return href
    }

    private fun extractHostLabel(url: String): String {
        return Regex("https?://(?:www\\.)?([^/]+)").find(url)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun decodeHtml(input: String): String {
        return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun stripHtml(input: String): String {
        if (input.isBlank()) return ""
        return decodeHtml(input.replace(Regex("<[^>]*>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun formatContextForGemini(results: List<WebSearchResultItem>): String {
        if (results.isEmpty()) return ""
        return results.joinToString("\n") { item ->
            "[${item.source}] ${item.title}: ${item.snippet}"
        }
    }
}
