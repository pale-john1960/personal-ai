package com.personalai.app.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/** The languages the app ships with. Add a row here, a column in
 *  `scripts/gen_strings.py`, and a `values-xx` folder — nothing else. */
enum class AppLanguage(val tag: String, val rtl: Boolean) {
    ENGLISH("en", false),
    JAPANESE("ja", false),
    PERSIAN("fa", true),
    CHINESE_SIMPLIFIED("zh-CN", false),
    CHINESE_TRADITIONAL("zh-TW", false);

    companion object {
        fun byTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: ENGLISH
    }
}

/** Composition locals the UI reads for locale-dependent styling. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

/** True when Persian text should use the bundled Vazirmatn typeface. */
val LocalUseVazirmatn = staticCompositionLocalOf { false }

/** Applies the selected language without restarting the activity: the
 *  context handed to Compose carries the locale, so every `stringResource`
 *  resolves in the chosen language immediately. */
object Localization {
    fun localizedContext(base: Context, language: AppLanguage): Context {
        val locale = Locale.forLanguageTag(language.tag)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }
}
