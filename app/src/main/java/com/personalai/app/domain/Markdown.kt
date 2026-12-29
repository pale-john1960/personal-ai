package com.personalai.app.domain

/** Plain-text projection of a Markdown reply — what the Copy button puts on
 *  the clipboard when the user chooses "rendered text" instead of raw
 *  Markdown. Tables collapse to "cell | cell" rows; code fences lose their
 *  fences; emphasis markers are dropped. */
object Markdown {
    fun toPlainText(text: String): String {
        val out = StringBuilder()
        val lines = text.lines()
        var inFence = false
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                inFence = !inFence
                continue
            }
            if (inFence) {
                out.append(line).append('\n')
                continue
            }
            // Table divider rows are noise in plain text.
            if (isTableDivider(trimmed)) continue
            var cleaned = line
                .replace(Regex("^\\s{0,3}#{1,6}\\s+"), "")   // headings
                .replace(Regex("\\*\\*\\*(^*)\\*\\*\\*"), "$1")
                .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")  // bold
                .replace(Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)"), "$1") // italic
                .replace(Regex("~~([^~]+)~~"), "$1")         // strike
                .replace(Regex("`([^`]+)`"), "$1")           // inline code
                .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1") // links
                .replace(Regex("^\\s*[-*+]\\s+"), "• ")      // bullets
                .replace(Regex("^\\s*\\d+\\.\\s+"), "")      // numbers
            cleaned = cleaned.replace(Regex("^>\\s?"), "")
            out.append(cleaned).append('\n')
        }
        return out.toString().trimEnd()
    }

    fun isTableRow(line: String): Boolean = line.count { it == '|' } >= 2

    private fun isTableDivider(line: String): Boolean =
        line.matches(Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)+\\|?"))

    fun tableCells(line: String): List<String> {
        var body = line.trim()
        if (body.startsWith("|")) body = body.substring(1)
        if (body.endsWith("|")) body = body.dropLast(1)
        return body.split("|").map { it.trim() }
    }
}
