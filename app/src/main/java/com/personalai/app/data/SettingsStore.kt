package com.personalai.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** App-wide settings persisted in DataStore Preferences. Theme, prompts,
 *  language, notification toggles, privacy mode, onboarding flag. */
data class AppSettings(
    val themeId: String = "sakura_night",
    val globalSystemPrompt: String = "",
    val memoryEnabled: Boolean = true,
    val languageTag: String = "en",
    val autoSaveChats: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = false,
    val privacyMode: Boolean = false,
    val welcomeSeen: Boolean = false,
    /** Copy raw Markdown (true) or the rendered plain text (false). */
    val copyRawMarkdown: Boolean = false,
    /** Master switch for the app-side web search injection. */
    val webSearchEnabled: Boolean = true,
    /** Scroll to the newest message when a reply starts/ends. */
    val autoScrollEnabled: Boolean = true,
    /** Require device credential / biometrics when returning to the app. */
    val appLockEnabled: Boolean = false,
    /** Backdrop behind every screen: "artwork" (theme art + scrim), "soft"
     *  (faint art, strong scrim) or "none" (flat theme colour). See
     *  [com.personalai.app.ui.components.BackgroundMode]. */
    val backgroundMode: String = "artwork",
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_id")
        val GLOBAL_PROMPT = stringPreferencesKey("global_system_prompt")
        val MEMORY = booleanPreferencesKey("memory_enabled")
        val LANGUAGE = stringPreferencesKey("language_tag")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_chats")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val PRIVACY = booleanPreferencesKey("privacy_mode")
        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
        val COPY_RAW = booleanPreferencesKey("copy_raw_markdown")
        val WEB_SEARCH = booleanPreferencesKey("web_search_enabled")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll_enabled")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val BACKGROUND_MODE = stringPreferencesKey("background_mode")
    }

    private fun read(p: Preferences): AppSettings = AppSettings(
        themeId = p[Keys.THEME] ?: "sakura_night",
        globalSystemPrompt = p[Keys.GLOBAL_PROMPT] ?: "",
        memoryEnabled = p[Keys.MEMORY] ?: true,
        languageTag = p[Keys.LANGUAGE] ?: "en",
        autoSaveChats = p[Keys.AUTO_SAVE] ?: true,
        notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
        soundEnabled = p[Keys.SOUND] ?: true,
        vibrationEnabled = p[Keys.VIBRATION] ?: false,
        privacyMode = p[Keys.PRIVACY] ?: false,
        welcomeSeen = p[Keys.WELCOME_SEEN] ?: false,
        copyRawMarkdown = p[Keys.COPY_RAW] ?: false,
        webSearchEnabled = p[Keys.WEB_SEARCH] ?: true,
        autoScrollEnabled = p[Keys.AUTO_SCROLL] ?: true,
        appLockEnabled = p[Keys.APP_LOCK] ?: false,
        backgroundMode = p[Keys.BACKGROUND_MODE] ?: "artwork",
    )

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p -> read(p) }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { p ->
            val next = transform(read(p))
            p[Keys.THEME] = next.themeId
            p[Keys.GLOBAL_PROMPT] = next.globalSystemPrompt
            p[Keys.MEMORY] = next.memoryEnabled
            p[Keys.LANGUAGE] = next.languageTag
            p[Keys.AUTO_SAVE] = next.autoSaveChats
            p[Keys.NOTIFICATIONS] = next.notificationsEnabled
            p[Keys.SOUND] = next.soundEnabled
            p[Keys.VIBRATION] = next.vibrationEnabled
            p[Keys.PRIVACY] = next.privacyMode
            p[Keys.WELCOME_SEEN] = next.welcomeSeen
            p[Keys.COPY_RAW] = next.copyRawMarkdown
            p[Keys.WEB_SEARCH] = next.webSearchEnabled
            p[Keys.AUTO_SCROLL] = next.autoScrollEnabled
            p[Keys.APP_LOCK] = next.appLockEnabled
            p[Keys.BACKGROUND_MODE] = next.backgroundMode
        }
    }
}
