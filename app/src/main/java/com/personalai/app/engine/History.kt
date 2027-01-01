package com.personalai.app.engine

/**
 * Shared preparation of prior conversation turns for the on-device engines.
 * Both engines receive the same trimmed, alternation-safe history so a
 * companion behaves the same whichever model format it is linked to.
 *
 * Two rules, learned from real devices:
 * 1. **Budget.** A long chat must not overflow the model's context window.
 *    Turns are dropped from the oldest until the history fits a character
 *    budget derived from the window (≈3–4 characters per token, with room
 *    reserved for the reply and the system prompt).
 * 2. **Alternation.** Chat templates require strict user/assistant
 *    alternation ("conversation role must alternate"). Consecutive
 *    same-role turns — e.g. a user message right after an erased error —
 *    are merged into one turn.
 */
internal object HistoryPreparer {
    /** Rough characters per token; deliberately low so fewer turns are kept. */
    private const val CHARS_PER_TOKEN = 3.0

    /** History for [request]: the current user turn is excluded (it is sent
     *  as the live message; the ViewModel stores it before generating), blank
     *  turns dropped, trimmed to the budget, alternating. */
    fun prepare(request: GenerateRequest, reservedForReplyTokens: Int = 0): List<Turn> =
        mergedAlternating(trimmed(request, reservedForReplyTokens))

    /** Character budget for history given a context window in tokens. */
    fun budgetChars(contextSize: Int, reservedForReplyTokens: Int): Int {
        val usable = (contextSize.coerceIn(512, 32_768) - reservedForReplyTokens).coerceAtLeast(256)
        return (usable * CHARS_PER_TOKEN * 3 / 4).toInt()
    }

    fun trimmed(request: GenerateRequest, reservedForReplyTokens: Int = 0): List<Turn> {
        val all = request.history
        val withoutCurrent = if (all.isNotEmpty() && all.last().isUser && all.last().text == request.userText) {
            all.dropLast(1)
        } else {
            all
        }
        val kept = withoutCurrent.filter { it.text.isNotBlank() }.toMutableList()
        val budget = budgetChars(request.model?.contextSize ?: 4096, reservedForReplyTokens)
        while (kept.size > 2 && kept.sumOf { it.text.length } > budget) {
            kept.removeAt(0)
        }
        return kept
    }

    fun mergedAlternating(turns: List<Turn>): List<Turn> {
        val merged = mutableListOf<Turn>()
        for (turn in turns) {
            val last = merged.lastOrNull()
            if (last != null && last.isUser == turn.isUser) {
                merged[merged.size - 1] = last.copy(text = last.text + "\n\n" + turn.text)
            } else {
                merged += turn
            }
        }
        return merged
    }
}
