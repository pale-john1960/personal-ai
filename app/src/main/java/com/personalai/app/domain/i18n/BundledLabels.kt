package com.personalai.app.domain.i18n

/**
 * Key maps for the bundled English-canonical labels (tones, suggested
 * traits, built-in scenario titles/taglines) so the UI can display them
 * translated without changing what is stored in the database. A value the
 * user typed themselves (not in the map) falls back to being shown as-is —
 * user content is never machine-translated.
 */
object BundledLabels {

    /** English tone value → i18n key. */
    val TONE_KEYS: Map<String, String> = mapOf(
        "Warm & Friendly" to "tone.warmFriendly",
        "Calm & Gentle" to "tone.calmGentle",
        "Playful & Witty" to "tone.playfulWitty",
        "Serious & Thoughtful" to "tone.seriousThoughtful",
        "Cheerful & Energetic" to "tone.cheerfulEnergetic",
        "Professional & Concise" to "tone.professionalConcise",
        "Mysterious & Poetic" to "tone.mysteriousPoetic",
    )

    /** English suggested-trait value → i18n key. */
    val TRAIT_KEYS: Map<String, String> = mapOf(
        "Kind" to "trait.kind",
        "Supportive" to "trait.supportive",
        "Curious" to "trait.curious",
        "Creative" to "trait.creative",
        "Patient" to "trait.patient",
        "Honest" to "trait.honest",
        "Humorous" to "trait.humorous",
        "Wise" to "trait.wise",
        "Adventurous" to "trait.adventurous",
        "Empathetic" to "trait.empathetic",
        "Bold" to "trait.bold",
        "Gentle" to "trait.gentle",
    )

    /** Built-in scenario id → title key. */
    val SCENARIO_TITLE_KEYS: Map<String, String> = mapOf(
        "general" to "scenario.general.title",
        "companion" to "scenario.companion.title",
        "storyteller" to "scenario.storyteller.title",
        "game_maker" to "scenario.gameMaker.title",
    )

    /** Built-in scenario id → tagline key. */
    val SCENARIO_TAGLINE_KEYS: Map<String, String> = mapOf(
        "general" to "scenario.general.tagline",
        "companion" to "scenario.companion.tagline",
        "storyteller" to "scenario.storyteller.tagline",
        "game_maker" to "scenario.gameMaker.tagline",
    )

    /** Built-in scenario id → localized opening line key (used when a new
     *  chat is created, so the first message follows the app language). */
    val SCENARIO_OPENING_KEYS: Map<String, String> = mapOf(
        "companion" to "scenario.companion.opening",
        "storyteller" to "scenario.storyteller.opening",
        "game_maker" to "scenario.gameMaker.opening",
    )

    /** The Game Maker's three tappable starting choices. */
    val GAME_CHOICE_KEYS: List<String> = listOf(
        "scenario.gameMaker.choice1",
        "scenario.gameMaker.choice2",
        "scenario.gameMaker.choice3",
    )
}
