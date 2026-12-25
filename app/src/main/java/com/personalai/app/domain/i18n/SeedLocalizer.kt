package com.personalai.app.domain.i18n

import com.personalai.app.domain.L10n
import com.personalai.app.domain.Translations

/**
 * Display-agnostic helpers for localizing the BUNDLED seed content (the
 * 8 seeded companions' taglines/descriptions, the seeded sample-chat
 * messages and the seeded sample memories) into the app language.
 *
 * Rule: a stored value is treated as "untouched seed" when it still equals
 * the canonical value of its key in ANY shipped language — the whole app
 * can switch languages freely and bundled content follows. Anything the
 * user edited (no longer equals any canonical value) is left exactly as
 * the user wrote it, in whatever language they wrote it.
 */
object SeedLocalizer {

    /** Bundled persona name → seed key base. */
    private val PERSONA_BASES: Map<String, String> = mapOf(
        "Luna" to "persona.seed.luna",
        "Aiko" to "persona.seed.aiko",
        "Nova" to "persona.seed.nova",
        "Tech Helper" to "persona.seed.techHelper",
        "Dreamer" to "persona.seed.dreamer",
        "Nature Guide" to "persona.seed.natureGuide",
        "Kian" to "persona.seed.kian",
        "Neon" to "persona.seed.neon",
    )

    private val MESSAGE_KEYS = listOf(
        // Scenario openings used by the sample chats:
        "scenario.companion.opening",
        "scenario.storyteller.opening",
        "scenario.gameMaker.opening",
        // Two unique sample-chat texts (Luna's greeting, Tech Helper Q&A):
        "seed.lunaOpening",
        "seed.techQuestion",
        "seed.techAnswer",
    )

    private val MEMORY_KEYS = listOf(
        "seed.memory1",
        "seed.memory2",
        "seed.memory3",
    )

    /** All canonical values (across every language) for [key]. */
    private fun canonicalValues(key: String): Set<String> =
        Translations.TABLES.values.mapNotNull { it[key] }.toSet()

    /** True when [text] is any language's canonical value for [key]. */
    fun isCanonical(key: String, text: String): Boolean =
        text in canonicalValues(key)

    /** Localized tagline for a bundled persona; null when [name] is not a
     *  bundled seed persona or the stored tagline was edited. */
    fun taglineFor(name: String, storedTagline: String, tag: String): String? {
        val base = PERSONA_BASES[name] ?: return null
        val key = "$base.tagline"
        return if (isCanonical(key, storedTagline)) L10n.resolve(tag, key) else null
    }

    /** Localized description; same rules as [taglineFor]. */
    fun descriptionFor(name: String, storedDescription: String, tag: String): String? {
        val base = PERSONA_BASES[name] ?: return null
        val key = "$base.description"
        return if (isCanonical(key, storedDescription)) L10n.resolve(tag, key) else null
    }

    /** Localized replacement for a seeded message text; null when the
     *  message is not (any longer) one of the known seed texts. */
    fun messageFor(text: String, tag: String): String? {
        for (key in MESSAGE_KEYS) {
            if (isCanonical(key, text)) return L10n.resolve(tag, key)
        }
        return null
    }

    /** Localized replacement for a seeded memory text; null otherwise. */
    fun memoryFor(text: String, tag: String): String? {
        for (key in MEMORY_KEYS) {
            if (isCanonical(key, text)) return L10n.resolve(tag, key)
        }
        return null
    }

    /** Localized replacement for one of the Game Maker's seeded tappable
     *  choices; null when it is not a canonical seed choice. */
    fun choiceFor(choice: String, tag: String): String? {
        for (key in BundledLabels.GAME_CHOICE_KEYS) {
            if (isCanonical(key, choice)) return L10n.resolve(tag, key)
        }
        return null
    }
}
