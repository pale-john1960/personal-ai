package com.personalai.app.domain

/** Lifts the Game Maker's choices out of a real model's reply so they can be
 *  rendered as tappable buttons under the message — on EVERY answer, not
 *  only the first one.
 *
 *  Recognised line shapes:
 *  ```
 *  1. Steer toward the lighthouse
 *  2) Search the captain's cabin
 *  3 - Call the crew
 *  - Follow the blood trail
 *  A) Climb the rigging
 *  ```
 *  Bold/italic markers around a choice are tolerated, blank lines between
 *  choices are allowed, and a short closing line after the list (e.g.
 *  "What do you do?") is preserved in the story text. Anything that does not
 *  look like a list is left untouched — this parser must never eat story
 *  text. */
object GameChoiceParser {
    private val NUMBERED = Regex(
        """^\s*(?:\*\*|__)?\s*(\d{1,2})\s*[.):\-–]\s*(.+?)\s*(?:\*\*|__)?\s*$""",
    )
    private val BULLETED = Regex(
        """^\s*(?:\*\*|__)?\s*[-*•]\s+(.+?)\s*(?:\*\*|__)?\s*$""",
    )
    private val LETTERED = Regex(
        """^\s*(?:\*\*|__)?\s*([A-Za-z])\s*[.)]\s*(.+?)\s*(?:\*\*|__)?\s*$""",
    )

    data class Result(val text: String, val choices: List<String>)

    fun parse(raw: String): Result {
        val trimmed = raw.trimEnd()
        val lines = trimmed.lines()
        if (lines.size < 3) return Result(trimmed, emptyList())

        val cleaned = lines.map { it.trim() }
        val choiceIndices = cleaned.indices.filter { matchChoice(cleaned[it]) != null }
        if (choiceIndices.size < 2) return Result(trimmed, emptyList())

        // The choices are the LAST contiguous group of choice lines, ignoring
        // blank lines inside the group. This keeps the list even when the
        // model adds a closing question underneath it.
        val end = choiceIndices.last()
        var start = end
        for (i in choiceIndices.size - 2 downTo 0) {
            val previous = choiceIndices[i]
            val betweenAllBlank = cleaned.subList(previous + 1, start).all { it.isBlank() }
            if (betweenAllBlank) start = previous else break
        }
        val group = choiceIndices.filter { it in start..end }
        if (group.size < 2) return Result(trimmed, emptyList())

        val choices = group
            .mapNotNull { matchChoice(cleaned[it]) }
            .filter { it.length in 2..120 }
            .take(4)
        if (choices.size < 2) return Result(trimmed, emptyList())

        // Keep both the story before the list and any closing line after it.
        val body = (
            cleaned.subList(0, start) +
                cleaned.subList(end + 1, cleaned.size)
            )
            .joinToString("\n")
            .trimEnd()
        // A reply that is ONLY a list is a list-like answer, not a scene.
        if (body.isBlank()) return Result(trimmed, emptyList())
        return Result(body, choices)
    }

    private fun matchChoice(line: String): String? {
        NUMBERED.matchEntire(line)?.let { return it.groups.last()!!.value.trim() }
        BULLETED.matchEntire(line)?.let { return it.groups.last()!!.value.trim() }
        LETTERED.matchEntire(line)?.let { return it.groups.last()!!.value.trim() }
        return null
    }
}
