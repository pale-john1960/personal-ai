package com.personalai.app.domain

/** Composes the effective system prompt in a documented, testable order:
 *
 *  1. the user's global prompt (Settings),
 *  2. the scenario framing (what kind of session this is),
 *  3. the persona's own prompt (its character voice),
 *  4. a short "about you" summary built from description/traits/tone,
 *  5. saved memories (when memory is enabled).
 *
 * Empty parts are skipped, so a blank global prompt costs nothing. The
 * order matters: later parts are more specific and win the model's
 * attention when they conflict with earlier, generic instructions. */
object PromptComposer {
    fun compose(
        globalPrompt: String,
        scenario: Scenario,
        persona: Persona,
        memories: List<String> = emptyList(),
    ): String {
        val parts = mutableListOf<String>()
        if (globalPrompt.isNotBlank()) parts += globalPrompt.trim()
        parts += scenario.framingPrompt
        if (persona.systemPrompt.isNotBlank()) parts += persona.systemPrompt.trim()
        if (persona.description.isNotBlank()) {
            parts += "About you: ${persona.description.trim()}"
        }
        if (persona.personalityTraits.isNotEmpty()) {
            parts += "Your personality: ${persona.personalityTraits.joinToString(", ")}. " +
                "Your tone is ${persona.tone.lowercase()}."
        }
        if (memories.isNotEmpty()) {
            parts += "Things you remember about the user (use naturally, never list them):\n" +
                memories.joinToString("\n") { "- $it" }
        }
        return parts.joinToString(separator = "\n\n")
    }
}
