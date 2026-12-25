package com.personalai.app.engine

import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.L10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Keyless web search over DuckDuckGo's HTML endpoint
 * (`https://html.duckduckgo.com/html/?q=…`) using HttpURLConnection and
 * regex parsing — zero new dependencies, consistent with the rest of the
 * engine layer.
 *
 * Results are short (title + snippet + direct URL) and used as grounding
 * context for the model: either injected by the manual "Web search" action
 * or fetched when the model emits a Gemma-style web_search tool call.
 */
object WebSearchService {

    data class WebResult(val title: String, val snippet: String, val url: String)

    suspend fun search(query: String, limit: Int = 5): AppResult<List<WebResult>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                return@withContext AppResult.Err(AppError.Validation(L10n.t("search.typeFirst")))
            }
            runCatching {
                val endpoint = "https://html.duckduckgo.com/html/?q=" +
                    URLEncoder.encode(trimmed, "UTF-8")
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) PersonalAI/0.4",
                    )
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IllegalStateException("HTTP $code")
                }
                val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                conn.disconnect()
                parse(html, limit)
            }.fold(
                onSuccess = { results ->
                    if (results.isEmpty()) AppResult.Err(AppError.Network(L10n.t("engine.noResultsDetail")))
                    else AppResult.Ok(results)
                },
                onFailure = { AppResult.Err(AppError.Network(it.message ?: L10n.t("engine.searchFailed"))) },
            )
        }

    /** Parses DuckDuckGo's classic result markup: links with class
     *  `result__a`, snippets with class `result__snippet`. */
    internal fun parse(html: String, limit: Int): List<WebResult> {
        val links = Regex(
            """<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>([\s\S]*?)</a>"""
        ).findAll(html).toList()
        val snippets = Regex(
            """<a[^>]*class="result__snippet"[^>]*>([\s\S]*?)</a>"""
        ).findAll(html).map { it.groupValues[1] }.toList()

        return links.take(limit).mapIndexed { i, m ->
            WebResult(
                title = unescape(stripTags(m.groupValues[2])).trim(),
                snippet = unescape(stripTags(snippets.getOrElse(i) { "" })).trim(),
                url = unwrapRedirect(m.groupValues[1]),
            )
        }.filter { it.title.isNotBlank() && it.url.startsWith("http") }
    }

    /** DuckDuckGo wraps result URLs in /l/?uddg=<encoded>; unwrap them. */
    private fun unwrapRedirect(href: String): String {
        val clean = unescape(href).trim()
        val uddg = Regex("""[?&]uddg=([^&"]+)""").find(clean)?.groupValues?.get(1)
        return if (uddg != null) {
            runCatching { URLDecoder.decode(uddg, "UTF-8") }.getOrDefault(clean)
        } else if (clean.startsWith("//")) "https:$clean" else clean
    }

    private fun stripTags(s: String): String = s.replace(Regex("<[^>]*>"), "")

    private fun unescape(s: String): String = s
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#x27;", "'")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")

    /** Formats results as the context block shown to the model. */
    fun contextPayload(query: String, results: List<WebResult>): String =
        "Web search results for \"$query\" (use them to answer; cite the source url when helpful):\n" +
            results.joinToString("\n") { "- ${it.title} — ${it.snippet} (${it.url})" }

    /** Formats results as the markdown shown in the chat card. */
    fun displayMarkdown(query: String, results: List<WebResult>): String =
        "**${query}**\n\n" + results.joinToString("\n\n") {
            "1. [${it.title}](${it.url})\n${it.snippet}"
        }
}
