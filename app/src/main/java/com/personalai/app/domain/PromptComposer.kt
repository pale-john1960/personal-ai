package com.personalai.app.domain

/** Composes the effective system prompt in a documented, testable order:
 *
 *  1. the user's global prompt (Settings),
 *  2. the scenario framing (what kind of session this is) — the companion's
 *     own override when it has one,
 *  3. the persona's own prompt (its character voice),
 *  4. a short "about you" summary built from description/traits/tone,
 *  5. saved memories (when memory is enabled),
 *  6. ONE short sentence naming the reply language (~6 tokens, never a
 *     translated prompt).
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
        scenarioPromptOverride: String? = persona.scenarioPromptOverride,
        appLanguageTag: String = "en",
    ): String {
        val parts = mutableListOf<String>()
        if (globalPrompt.isNotBlank()) parts += globalPrompt.trim()
        parts += scenarioPromptOverride?.takeIf { it.isNotBlank() }?.trim()
            ?: scenario.framingPrompt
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
        languageInstruction(persona.responseLanguage, appLanguageTag)?.let { parts += it }
        return parts.joinToString(separator = "\n\n")
    }

    /** The whole prompt the model sees — used by the "scenario prompt"
     *  viewer so the owner can inspect and edit exactly what is injected. */
    fun preview(
        globalPrompt: String,
        scenario: Scenario,
        persona: Persona,
        appLanguageTag: String = "en",
    ): String = compose(
        globalPrompt = globalPrompt,
        scenario = scenario,
        persona = persona,
        memories = emptyList(),
        appLanguageTag = appLanguageTag,
    )

    /** Kept deliberately to a single short sentence: translating whole
     *  prompts would cost hundreds of tokens per turn for no gain. */
    fun languageInstruction(policy: ResponseLanguage, appLanguageTag: String): String? = when (policy) {
        ResponseLanguage.USER -> "Reply in the same language the user writes in."
        ResponseLanguage.APP -> "Reply in the app's selected language (%s).".format(languageName(appLanguageTag))
        ResponseLanguage.ENGLISH -> "Reply in English."
        ResponseLanguage.JAPANESE -> "Reply in Japanese."
        ResponseLanguage.PERSIAN -> "Reply in Persian (Farsi)."
        ResponseLanguage.CHINESE_SIMPLIFIED -> "Reply in Simplified Chinese."
        ResponseLanguage.CHINESE_TRADITIONAL -> "Reply in Traditional Chinese."
    }

    private fun languageName(tag: String): String = when {
        tag.startsWith("fa") -> "Persian"
        tag.startsWith("ja") -> "Japanese"
        tag.startsWith("zh-CN") -> "Simplified Chinese"
        tag.startsWith("zh-TW") -> "Traditional Chinese"
        else -> "English"
    }
}
