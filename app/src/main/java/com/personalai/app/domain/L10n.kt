package com.personalai.app.domain

/**
 * One user-selectable app language. Pure Kotlin (no Android imports) so the
 * language catalogue can move to Kotlin Multiplatform together with the rest
 * of the domain layer.
 *
 * Adding a language later = add one entry to [Languages.ALL] plus one table
 * file in `domain/i18n/` (see Translations.kt for the how-to comment).
 */
data class AppLanguage(
    /** BCP-47 tag — also the DataStore value and the table key. */
    val tag: String,
    /** English name (shown in the picker next to the native name). */
    val englishName: String,
    /** Name in the language itself. */
    val nativeName: String,
    /** true for right-to-left languages (Persian, Arabic, Hebrew…). */
    val rtl: Boolean = false,
)

object Languages {
    val ENGLISH = AppLanguage("en", "English", "English")
    val JAPANESE = AppLanguage("ja", "Japanese", "日本語")
    val PERSIAN = AppLanguage("fa", "Persian", "فارسی", rtl = true)
    val CHINESE_SIMPLIFIED = AppLanguage("zh-CN", "Chinese (Simplified)", "简体中文")
    val CHINESE_TRADITIONAL = AppLanguage("zh-TW", "Chinese (Traditional)", "繁體中文")

    /** Every language shipped with the app. Order = picker order. */
    val ALL: List<AppLanguage> = listOf(
        ENGLISH,
        JAPANESE,
        PERSIAN,
        CHINESE_SIMPLIFIED,
        CHINESE_TRADITIONAL,
    )

    fun byTag(tag: String): AppLanguage =
        ALL.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: ENGLISH
}

/**
 * Runtime translation resolver. The UI layer provides a tiny @Composable
 * wrapper (ui/i18n) that reads the current language from a CompositionLocal;
 * non-UI code (ViewModel one-off snackbars) sets [currentTag] from settings.
 *
 * Lookup order: language table → English table → the key itself (so a
 * missing key is visible but never crashes).
 */
object L10n {
    /** Synced from AppSettings.languageTag by AppViewModel — used by
     *  non-composable call sites (notify() snackbars, engine labels). */
    @Volatile
    var currentTag: String = "en"

    fun resolve(tag: String, key: String, args: List<Any?> = emptyList()): String {
        var text = Translations.tableFor(tag)[key]
            ?: Translations.tableFor(LANG_EN)[key]
            ?: key
        args.forEachIndexed { i, arg ->
            text = text.replace("{$i}", arg?.toString() ?: "")
        }
        return text
    }

    /** Non-composable helper (snackbars, background events). */
    fun t(key: String, vararg args: Any?): String = resolve(currentTag, key, args.toList())
}
