package com.personalai.app.domain

/** Composes the effective system prompt in a documented, testable order:
 *
 *  1. the user's global prompt (Settings),
 *  2. the scenario framing (what kind of session this is),
 *  3. the persona's own prompt (its character voice),
 *  4. a short "about you" summary built from description/traits/tone,
 *  5. the persona's speaking language (ONE short line, token-light),
 *  6. saved memories (when memory is enabled).
 *
 * Empty parts are skipped, so a blank global prompt costs nothing. The
 * order matters: later parts are more specific and win the model's
 * attention when they conflict with earlier, generic instructions. */
object PromptComposer {

    /** English names for prompt injection — models resolve these reliably
     *  regardless of the user's UI language. */
    private fun languageLine(tag: String): String? = when {
        tag.equals("app", ignoreCase = true) -> "app"
        tag.startsWith("zh", ignoreCase = true) ->
            if (tag.contains("tw", true) || tag.contains("HK", true) || tag.contains("Hant", true))
                "Traditional Chinese" else "Simplified Chinese"
        tag.equals("en", ignoreCase = true) -> "English"
        tag.equals("ja", ignoreCase = true) -> "Japanese"
        tag.equals("fa", ignoreCase = true) || tag.equals("persian", ignoreCase = true) -> "Persian"
        tag.equals("ar", ignoreCase = true) -> "Arabic"
        tag.equals("ko", ignoreCase = true) -> "Korean"
        tag.equals("fr", ignoreCase = true) -> "French"
        tag.equals("de", ignoreCase = true) -> "German"
        tag.equals("es", ignoreCase = true) -> "Spanish"
        tag.equals("ru", ignoreCase = true) -> "Russian"
        tag.equals("tr", ignoreCase = true) -> "Turkish"
        tag.equals("hi", ignoreCase = true) -> "Hindi"
        else -> null // unknown tags: say nothing (default follow-the-user rule)
    }

    /** The language a persona speaks, resolving "app" against the app's
     *  current UI language. Returns null when the persona should simply
     *  mirror the user's language (the default). */
    fun speechLanguageName(persona: Persona, appLanguageTag: String): String? {
        val tag = persona.speechLanguage ?: return null
        if (tag.equals("app", ignoreCase = true)) return languageLine(appLanguageTag)
        return languageLine(tag)
    }

    fun compose(
        globalPrompt: String,
        scenario: Scenario,
        persona: Persona,
        memories: List<String> = emptyList(),
        appLanguageTag: String = "en",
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
        speechLanguageName(persona, appLanguageTag)?.let { name ->
            parts += "Always write your replies in $name."
        }
        if (memories.isNotEmpty()) {
            parts += "Things you remember about the user (use naturally, never list them):\n" +
                memories.joinToString("\n") { "- $it" }
        }
        return parts.joinToString(separator = "\n\n")
    }
}
