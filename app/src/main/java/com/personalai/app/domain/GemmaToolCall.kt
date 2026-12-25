package com.personalai.app.domain

/**
 * Parses Gemma 4-style tool-call control tokens out of model output, e.g.
 * `<|tool_call|>call:web_search{query:"weather in Tokyo"}<|tool_call|>`.
 *
 * The app currently implements ONE tool: `web_search` — the parsed call is
 * executed by the ViewModel (results fetched and fed back to the model);
 * every other tool call is displayed but not executed (honesty rule).
 *
 * [strip] removes tool-call tokens from displayed text; [parse] returns the
 * first executable call or null.
 */
object GemmaToolCall {

    data class ToolCall(val name: String, val args: Map<String, String>)

    private val WRAPPED = Regex(
        """<\|tool_call\|>\s*call:([\w.]+)\s*\{([\s\S]*?)\}\s*(?:<\|tool_call\|>|<\|end\|>|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val BARE = Regex("""\bcall:([\w.]+)\s*\{([\s\S]*?)\}""", RegexOption.IGNORE_CASE)

    /** Name of the only tool this app can actually execute. */
    const val WEB_SEARCH = "web_search"

    fun parse(raw: String): ToolCall? {
        val m = WRAPPED.find(raw) ?: BARE.find(raw) ?: return null
        val name = m.groupValues[1].lowercase()
        if (name != WEB_SEARCH) return null // unknown tools are never executed
        val argText = m.groupValues[2]
        val query = extractQuery(argText) ?: return null
        return ToolCall(name, mapOf("query" to query))
    }

    /** query:"..." | query:<|"|>...<|"|> | query:plain — tolerant extraction. */
    private fun extractQuery(argText: String): String? {
        val doubleQuoted = Regex("""query\s*[:=]\s*"([^"]*)"""", RegexOption.IGNORE_CASE).find(argText)
        if (doubleQuoted != null) return doubleQuoted.groupValues[1].takeIf { it.isNotBlank() }
        val tokenQuoted = Regex("""query\s*[:=]\s*<\|"\|>([\s\S]*?)<\|"\|>""", RegexOption.IGNORE_CASE).find(argText)
        if (tokenQuoted != null) return tokenQuoted.groupValues[1].takeIf { it.isNotBlank() }
        val plain = Regex("""query\s*[:=]\s*([^\s,}]+)""", RegexOption.IGNORE_CASE).find(argText)
        return plain?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
    }

    /** Removes tool-call tokens (wrapped or bare) for display/copy. */
    fun strip(raw: String): String =
        raw.replace(WRAPPED, "").replace(BARE, "").replace(Regex("""<\|tool_call\|>"""), "")
}
