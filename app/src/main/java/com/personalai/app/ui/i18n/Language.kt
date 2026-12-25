package com.personalai.app.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.personalai.app.domain.L10n
import com.personalai.app.domain.Languages

/**
 * The app's selected language, provided once from AppSettings.languageTag at
 * the root of the UI tree. Every call to [t] subscribes to this local, so
 * changing the language in Settings recomposes every translated string in
 * the app — the whole interface switches immediately.
 */
val LocalAppLanguage = compositionLocalOf { Languages.ENGLISH }

/** The language currently active in the composition. */
@Composable
fun currentLanguage() = LocalAppLanguage.current

/**
 * Translate [key] in the current app language. Placeholders {0}, {1}, … are
 * replaced with [args] in order. Falls back to English, then to the key
 * itself — never crashes, never null.
 *
 * Reading the language inside the @Composable is what makes each call site
 * recompose when the language changes.
 */
@Composable
fun t(key: String, vararg args: Any?): String {
    val language = LocalAppLanguage.current
    return L10n.resolve(language.tag, key, args.toList())
}
