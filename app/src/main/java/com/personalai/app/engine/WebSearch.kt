package com.personalai.app.engine

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** App-side web grounding. The app performs the search and injects the
 *  results into the prompt, so it works with any model — including
 *  on-device ones — as long as the device has internet.
 *
 *  DuckDuckGo's HTML endpoint is used because it needs no API key. A paid
 *  provider can replace [search] later without touching the UI. */
object WebSearch {
    data class Result(val title: String, val url: String, val snippet: String)

    fun search(query: String, maxResults: Int = 5): List<Result> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val url = URL("https://html.duckduckgo.com/html/?q=" +
                URLEncoder.encode(trimmed, "UTF-8"))
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) PersonalAI/0.4")
            }
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            parse(html).take(maxResults)
        }.getOrDefault(emptyList())
    }

    /** Minimal HTML scraper for DuckDuckGo's result blocks. */
    internal fun parse(html: String): List<Result> {
        val results = mutableListOf<Result>()
        val anchor = Regex("<a[^>]+class=\"result__a\"[^>]+href=\"([^\"]+)\"[^>]*>(.*?)</a>")
        val snippetRe = Regex("<a[^>]+class=\"result__snippet\"[^>]*>(.*?)</a>")
        val snippets = snippetRe.findAll(html).map { strip(it.groupValues[1]) }.toList()
        anchor.findAll(html).forEachIndexed { index, match ->
            val rawUrl = match.groupValues[1]
            val url = decodeDdgRedirect(rawUrl)
            val title = strip(match.groupValues[2])
            if (url.startsWith("http")) {
                results += Result(title, url, snippets.getOrElse(index) { "" })
            }
        }
        return results
    }

    private fun decodeDdgRedirect(raw: String): String {
        // DuckDuckGo wraps links as //duckduckgo.com/l/?uddg=<encoded>
        val m = Regex("uddg=([^&]+)").find(raw) ?: return if (raw.startsWith("//")) "https:$raw" else raw
        return java.net.URLDecoder.decode(m.groupValues[1], "UTF-8")
    }

    private fun strip(html: String): String =
        html.replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#x27;", "'").replace("&nbsp;", " ")
            .trim()

    fun format(results: List<Result>): String = buildString {
        append("Web search results (use them to ground your answer, cite sources):\n")
        results.forEachIndexed { i, r ->
            append("${i + 1}. ${r.title} — ${r.url}\n")
            if (r.snippet.isNotBlank()) append("   ${r.snippet}\n")
        }
    }
}
