package com.personalai.app.domain

/** Lifts a trailing list of choices out of a real model's reply so the Game
 *  Maker scenario can render tappable chips even when the model writes the
 *  choices as plain text instead of structured output.
 *
 * Recognised line shapes (2+ consecutive lines at the very end):
 * ```
 * 1. Steer toward the lighthouse
 * 2. Search the captain's cabin
 * ```
 * as well as `- choice`, `* choice` and `A) choice` bullets. Anything that
 * does not match is left untouched — this parser must never eat story text. */
object GameChoiceParser {
    private val NUMBERED = Regex("""^\s*(\d+)[.)]\s+(.+)$""")
    private val BULLETED = Regex("""^\s*[-*•]\s+(.+)$""")
    private val LETTERED = Regex("""^\s*[A-Za-z][.)]\s+(.+)$""")

    data class Result(val text: String, val choices: List<String>)

    fun parse(raw: String): Result {
        val lines = raw.trimEnd().lines()
        if (lines.size < 3) return Result(raw.trimEnd(), emptyList())

        // Walk up from the last line while lines look like choice entries.
        val choices = mutableListOf<String>()
        var index = lines.size - 1
        while (index >= 0) {
            val line = lines[index]
            val match = NUMBERED.matchEntire(line) ?: BULLETED.matchEntire(line)
                ?: LETTERED.matchEntire(line)
            if (match == null) {
                if (line.isBlank() && choices.isNotEmpty()) { index--; continue }
                break
            }
            val label = match.groups.last()!!.value.trim()
            if (label.length !in 2..80) break
            choices.add(0, label)
            index--
        }
        if (choices.size < 2) return Result(raw.trimEnd(), emptyList())

        val body = lines.subList(0, index + 1).joinToString("\n").trimEnd()
        // Guard: a reply that is ONLY a list is a list-like answer, not a scene with choices.
        if (body.isBlank()) return Result(raw.trimEnd(), emptyList())
        return Result(body, choices)
    }
}
