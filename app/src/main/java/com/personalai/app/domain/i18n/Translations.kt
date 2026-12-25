package com.personalai.app.domain

/**
 * Translation tables for every user-visible string in the app.
 *
 * HOW TO ADD A NEW LANGUAGE (by design, ~5 minutes):
 *  1. Create a file `Strings_<tag>.kt` next to this one with
 *     `internal val STRINGS_XX: Map<String, String> = mapOf(...)`
 *     (copy the English file and translate the values).
 *  2. Register it in [TABLES] below.
 *  3. Add the [AppLanguage] entry in `Languages.ALL` (L10n.kt).
 * Missing keys fall back to English automatically, so a partial table
 * never breaks the UI.
 *
 * Placeholders use {0}, {1}, … — filled by L10n.resolve in order.
 */
internal const val LANG_EN = "en"
internal const val LANG_JA = "ja"
internal const val LANG_FA = "fa"
internal const val LANG_ZH_CN = "zh-CN"
internal const val LANG_ZH_TW = "zh-TW"

object Translations {

    /** tag → table. English is the source of truth and the fallback.
     *  Each table = base file + the matching *_extra_* wave (errors, engine
     *  messages, tones/traits, seed content, demo replies). */
    internal val TABLES: Map<String, Map<String, String>> = mapOf(
        LANG_EN to (STRINGS_EN + STRINGS_EN_EXTRA),
        LANG_JA to (STRINGS_JA + STRINGS_JA_EXTRA),
        LANG_FA to (STRINGS_FA + STRINGS_FA_EXTRA),
        LANG_ZH_CN to (STRINGS_ZH_CN + STRINGS_ZH_CN_EXTRA),
        LANG_ZH_TW to (STRINGS_ZH_TW + STRINGS_ZH_TW_EXTRA),
    )

    fun tableFor(tag: String): Map<String, String> =
        TABLES[tag] ?: STRINGS_EN

    /** Debug/CI helper: keys missing from a language table (falls back to EN). */
    fun missingKeys(tag: String): List<String> {
        val table = TABLES[tag] ?: return emptyList()
        return STRINGS_EN.keys.filter { it !in table }
    }
}

// ---------------------------------------------------------------------------
// English (source of truth)
// ---------------------------------------------------------------------------
internal val STRINGS_EN: Map<String, String> = mapOf(
    // --- App-wide ---
    "app.name" to "Personal AI",
    "app.tagline" to "Your AI friend, always with you",
    "common.back" to "Back",
    "common.save" to "Save",
    "common.cancel" to "Cancel",
    "common.delete" to "Delete",
    "common.done" to "Done",
    "common.close" to "Close",
    "common.retry" to "Retry",
    "common.edit" to "Edit",
    "common.chat" to "Chat",
    "common.settings" to "Settings",
    "common.about" to "About",
    "common.online" to "Online",
    "common.menu" to "Menu",
    "common.refresh" to "Refresh",
    "common.copy" to "Copy",
    "common.generate" to "Generate",
    "common.search" to "Search",

    // --- Welcome ---
    "welcome.getStarted" to "Get Started",
    "welcome.artwork" to "Theme artwork",
    "welcome.logo" to "App logo",
    "welcome.feature.chat" to "Chat",
    "welcome.feature.explore" to "Explore",
    "welcome.feature.create" to "Create",
    "welcome.feature.inspire" to "Be Inspired",

    // --- Bottom navigation / drawer ---
    "nav.chats" to "Chats",
    "nav.explore" to "Explore",
    "nav.memories" to "Memories",
    "nav.profile" to "Profile",
    "nav.newChat" to "New Chat",
    "nav.companions" to "My Companions",
    "nav.modelManager" to "Model Manager",
    "nav.memory" to "Memory",
    "nav.importExport" to "Import / Export",
    "nav.importExportHint" to "Import/Export arrives in a later phase — memories export lives on the Memory screen.",

    // --- Chats list ---
    "chats.title" to "Chats",
    "chats.searchHint" to "Search chats…",
    "chats.tabAll" to "All",
    "chats.tabFavorites" to "Favorites",
    "chats.tabPinned" to "Pinned",
    "chats.empty" to "No chats yet",
    "chats.emptySubtitle" to "Pick a companion or a scenario from Explore to start chatting.",
    "chats.privacyPreview" to "••••••••••••",
    "chats.tapToContinue" to "Tap to continue the conversation",
    "chats.pinned" to "Pinned",
    "chats.pin" to "Pin",
    "chats.unpin" to "Unpin",
    "chats.addFavorite" to "Add to favorites",
    "chats.removeFavorite" to "Remove from favorites",
    "chats.deleteChat" to "Delete chat",
    "chats.deleteTitle" to "Delete this chat?",
    "chats.deleteText" to "Its messages will be removed. This can't be undone.",
    "chats.newChat" to "New chat",

    // --- Explore ---
    "explore.title" to "Explore",
    "explore.startScenario" to "Start a scenario",
    "explore.companions" to "My companions",
    "explore.noCompanions" to "No companions yet — create one above and it will appear here.",
    "explore.createOwn" to "Create your own AI",
    "explore.createOwnTag" to "Personality, tone, avatar, model — fully yours",
    "explore.editPersona" to "Edit {0}",

    // --- Scenarios (display names; framing prompts stay English by design —
    //     models follow them best and answer in the user's language anyway) ---
    "scenario.general.title" to "General Chat",
    "scenario.general.tagline" to "Ask anything, brainstorm, get help",
    "scenario.companion.title" to "Companion",
    "scenario.companion.tagline" to "A warm friend who listens and chats",
    "scenario.storyteller.title" to "AI Storyteller",
    "scenario.storyteller.tagline" to "An unfolding story, told together",
    "scenario.gameMaker.title" to "AI Game Maker",
    "scenario.gameMaker.tagline" to "A narrative adventure — you choose the path",

    // --- Chat screen ---
    "chat.coverArtwork" to "Cover artwork",
    "chat.fallbackTitle" to "Chat",
    "chat.alwaysHere" to "Always here for you",
    "chat.manageModels" to "Manage models",
    "chat.profile" to "AI Profile",
    "chat.export" to "Export chat",
    "chat.thinking" to "Thinking…",
    "chat.loadingModel" to "Loading model — first reply can take a while…",
    "chat.illustration" to "Illustration",
    "chat.readAloud" to "Read aloud",
    "chat.stop" to "Stop",
    "chat.send" to "Send",
    "chat.attach" to "Attach",
    "chat.attachTextFile" to "Attach text file",
    "chat.generateImage" to "Generate image",
    "chat.askImage" to "Ask about an image",
    "chat.webSearch" to "Web search",
    "chat.dictate" to "Dictate",
    "chat.typeMessage" to "Type a message…",
    "chat.speakPrompt" to "Speak your message",
    "chat.dictationUnavailable" to "Dictation isn't available on this device.",
    "chat.micPermissionNeeded" to "Microphone permission is needed for dictation — grant it in app settings.",
    "chat.imageAttached" to "Image attached — type your question and send.",
    "chat.imageUnreadable" to "That image couldn't be read.",
    "chat.fileUnreadable" to "That file couldn't be read as text.",
    "chat.visionUnsupported" to "This model can't see images yet — download a vision model (Gemma 4 E2B/E4B) from Get a Model and link it.",
    "chat.searchComingSoon" to "Web search is being set up — pick a search provider in Settings when it arrives.",
    "chat.fileChip" to "📄 {0}",
    "chat.imageChip" to "🖼 Image attached",
    "richtext.code" to "code",
    "richtext.copyCode" to "Copy code",
    "chat.removeAttachment" to "Remove attachment",
    "chat.copyTranscript" to "Copy transcript",
    "chat.copiedTranscript" to "Chat transcript copied to clipboard.",
    "chat.imageDialogText" to "Describe the image you want. With the demo engine you'll get a labelled placeholder illustration; real generation unlocks with an image-capable model.",
    "chat.imagePromptHint" to "A lighthouse above a sea of clouds…",
    "chat.demoNotice" to "Demo engine — replies are pre-written samples. Link a real model in Model Manager any time; everything else stays the same.",
    "chat.emptyReply" to "The reply came back empty. Tap Retry to try again.",
    "chat.unexpectedError" to "Something went wrong: {0}",

    // --- Engine labels ---
    "engine.demo" to "Demo engine",
    "engine.onDevice" to "On-device · {0}",
    "engine.api" to "API · {0}",
    "engine.claude" to "Claude · {0}",
    "engine.gemini" to "Gemini · {0}",

    // --- Persona editor ---
    "persona.newTitle" to "New AI Profile",
    "persona.title" to "AI Profile",
    "persona.yourNewAi" to "Your new AI",
    "persona.modelLine" to "Model: {0}",
    "persona.demoEngine" to "Demo engine (no model linked)",
    "persona.demoEngineShort" to "Demo engine (no model)",
    "persona.name" to "Name",
    "persona.tagline" to "Tagline (shown in the chat header)",
    "persona.sectionPersonality" to "Personality",
    "persona.addTraitHint" to "Add a trait…",
    "persona.addTrait" to "Add trait",
    "persona.aboutAi" to "About your AI",
    "persona.tone" to "Tone",
    "persona.scenario" to "Scenario",
    "persona.linkedModel" to "Linked model",
    "persona.linkedModelHint" to "Multiple personas can share one model; re-link any time.",
    "persona.chatBackground" to "Chat background",
    "persona.followsTheme" to "Follows the active theme",
    "persona.systemPrompt" to "System prompt (this AI's own voice)",
    "persona.systemPromptHint" to "Combined with your global prompt and the scenario framing.",
    "persona.greeting" to "Custom greeting (optional)",
    "persona.greetingHint" to "Replaces the scenario's opening line in new chats.",
    "persona.deleteButton" to "Delete this AI and its chats",
    "persona.chooseAvatar" to "Choose an avatar",
    "persona.avatarNote" to "Original artwork generated for this project — 15 portraits, or the coloured-initial fallback.",
    "persona.themeDefault" to "Theme default",
    "persona.backgroundNote" to "First tile = follow the active theme. Used as the chat screen cover.",
    "persona.changeAvatar" to "Change avatar",
    "persona.deleteTitle" to "Delete {0}?",
    "persona.deleteText" to "All of their chats and memories will be removed too. This can't be undone.",

    // --- Model manager ---
    "models.title" to "Model Manager",
    "models.downloadModel" to "Download a model",
    "models.addModel" to "Add model manually",
    "models.licenseNote" to "Models are supplied by you and governed by their own licenses — check the model's license before importing. Never bundled with this app.",
    "models.empty" to "No models yet",
    "models.emptySubtitle" to "Download a real on-device model (works fully offline) or add an API provider — or keep chatting with the demo engine.",
    "models.downloadStarter" to "Download a starter model",
    "models.addManually" to "Add a model or API manually",
    "models.deleteTitle" to "Delete {0}?",
    "models.deleteConfigText" to "The model config is removed from Model Manager.",
    "models.deleteFileToo" to "Also delete the model file from storage",
    "models.loaded" to "Loaded",
    "models.unload" to "Unload",
    "models.load" to "Load",
    "models.source.local" to "Local",
    "models.source.openaiCompatible" to "OpenAI-compatible",
    "models.source.anthropic" to "Anthropic",
    "models.source.gemini" to "Gemini",
    "models.source.otherApi" to "Other API",
    "models.cap.textOnly" to "text only",
    "models.cap.vision" to "vision",
    "models.cap.imageGeneration" to "img-gen",
    "models.cap.speechInput" to "speech-in",
    "models.cap.speechOutput" to "speech-out",
    "models.cap.fileUpload" to "files",
    "models.cap.webAccess" to "web",
    "models.cap.tools" to "tools",

    // --- Model editor ---
    "modelEditor.addTitle" to "Add Model",
    "modelEditor.editTitle" to "Edit Model",
    "modelEditor.sourceSection" to "Model Source",
    "modelEditor.source.local" to "Local Model",
    "modelEditor.source.openaiCompatible" to "OpenAI Compatible API",
    "modelEditor.source.anthropic" to "Anthropic Claude",
    "modelEditor.source.gemini" to "Google Gemini",
    "modelEditor.source.other" to "Other API",
    "modelEditor.name" to "Model name",
    "modelEditor.nameRequired" to "Give the model a name first.",
    "modelEditor.path" to "Model path (.litertlm or .task)",
    "modelEditor.pathPickerUri" to "That's a picker URI — use Browse so the file is copied into app storage.",
    "modelEditor.pathNote" to "Picked files are copied into app storage; typed paths must be absolute.",
    "modelEditor.browse" to "Browse files",
    "modelEditor.allFilesHint" to "Enable \"Allow access to manage all files\", then test again.",
    "modelEditor.grantStorage" to "Grant storage access (for /storage/emulated/0 paths)",
    "modelEditor.baseUrlAnthropic" to "Base URL (https://api.anthropic.com)",
    "modelEditor.baseUrlGemini" to "Base URL (https://generativelanguage.googleapis.com)",
    "modelEditor.baseUrlGeneric" to "Base URL (…/v1)",
    "modelEditor.remoteModelName" to "Model name at the provider",
    "modelEditor.apiKey" to "API key",
    "modelEditor.apiKeyNote" to "Stored on this device only and sent only to this provider. Keystore-backed storage is planned hardening.",
    "modelEditor.contextSize" to "Context Size",
    "modelEditor.historyTurns" to "History turns",
    "modelEditor.historyTurnsHint" to "How much chat to send as context.",
    "modelEditor.gpuLayer" to "GPU Layer",
    "modelEditor.temp" to "Temp",
    "modelEditor.topK" to "Top K",
    "modelEditor.topP" to "Top P",
    "modelEditor.capabilities" to "Capabilities",
    "modelEditor.capabilitiesNote" to "These switches drive the chat UI: attach/mic/image buttons appear only when the linked model supports them.",
    "modelEditor.cap.vision" to "Vision input (Ask Image)",
    "modelEditor.cap.imageGeneration" to "Image generation",
    "modelEditor.cap.speechInput" to "Speech input (model audio)",
    "modelEditor.cap.speechOutput" to "Speech output (TTS)",
    "modelEditor.cap.fileUpload" to "File uploads",
    "modelEditor.cap.webAccess" to "Web access",
    "modelEditor.cap.tools" to "Tools / function calling",
    "modelEditor.testModel" to "Test Model",
    "modelEditor.ready" to "Model is ready to use",
    "modelEditor.configValid" to "Configuration is valid",

    // --- Model download ---
    "modelDownload.title" to "Get a Model",
    "modelDownload.intro" to "Real on-device AI — download a verified LiteRT-LM model (runs fully offline once loaded) or import your own .litertlm file. Models come from Hugging Face under their own licenses.",
    "modelDownload.importing" to "Importing… {0}%",
    "modelDownload.importButton" to "Import a model file (.litertlm)",
    "modelDownload.section" to "Starter models · verified downloads",
    "modelDownload.ready" to " Ready",
    "modelDownload.pause" to "Pause download",
    "modelDownload.download" to "Download",
    "modelDownload.resume" to "Resume",
    "modelDownload.registered" to "Registered in Model Manager — link it to a persona from any AI Profile.",

    // --- Memory ---
    "memory.title" to "AI Memory",
    "memory.export" to "Export memories",
    "memory.exported" to "Memories copied as JSON — ready to save or share.",
    "memory.enabled" to "Memory is enabled",
    "memory.off" to "Memory is off",
    "memory.explainer" to "Your AI remembers important details about you for more personal chats.",
    "memory.savedCount" to "Saved Memories · {0} items",
    "memory.empty" to "No memories yet",
    "memory.emptySubtitle" to "Add short facts you want your AI to remember — favourite things, preferences, context.",
    "memory.scope.persona" to "persona",
    "memory.scope.global" to "global",
    "memory.delete" to "Delete memory",
    "memory.inputHint" to "e.g. You like cats and fantasy stories.",
    "memory.add" to "Add Memory",
    "memory.reset" to "Reset Memory",

    // --- Settings ---
    "settings.title" to "Settings",
    "settings.general" to "General",
    "settings.appearance" to "Appearance",
    "settings.language" to "Language",
    "settings.languageHint" to "Applies to the whole app immediately.",
    "settings.globalPrompt" to "Global system prompt",
    "settings.globalPromptHint" to "Prepended before every persona's own prompt — rules for all your AIs.",
    "settings.replyFeedback" to "Reply feedback",
    "settings.sound" to "Sound",
    "settings.soundHint" to "A short beep when a reply finishes.",
    "settings.vibration" to "Vibration",
    "settings.vibrationHint" to "A gentle pulse when a reply finishes.",
    "settings.privacyData" to "Privacy & Data",
    "settings.privacyMode" to "Privacy mode",
    "settings.privacyModeHint" to "Hides message previews on the chats list.",
    "settings.clearData" to "Clear data",
    "settings.clearDataHint" to "Remove all chats, personas, models and memories.",
    "settings.clearButton" to "Clear",
    "settings.clearTitle" to "Clear all data?",
    "settings.clearText" to "Every chat, persona, model config and memory on this device will be removed. This can't be undone.",
    "settings.diagnostics" to "Diagnostics",
    "settings.about" to "About",
    "settings.aboutVersion" to "Personal AI · Version 0.4.0\nLocal-first. Models are user-supplied under their own licenses.",

    // --- Diagnostics ---
    "diag.appMemory" to "App memory: {0} MB · Device free: {1} MB",
    "diag.deviceTotal" to "Device total: {0} MB · Storage free: {1} GB",
    "diag.note" to "A loaded model needs roughly its file size in free RAM. If replies fail to start, close other apps or use a smaller model.",

    // --- About ---
    "about.version" to "Version 0.4.0",
    "about.row.chat" to "Chat",
    "about.row.chatDetail" to "with personas you create and tweak",
    "about.row.explore" to "Explore",
    "about.row.exploreDetail" to "General, Companion, Storyteller, Game Maker",
    "about.row.create" to "Create",
    "about.row.createDetail" to "personality, tone, voice, model link",
    "about.row.inspire" to "Be Inspired",
    "about.row.inspireDetail" to "stories, adventures, ideas — on your device",
    "about.localFirst" to "Local-first: chats and memories stay on this device. Inference can run fully on-device with LiteRT-LM models you supply under their own licenses. Cloud providers are optional and clearly labelled.",
    "about.originalWork" to "All code and bundled artwork are original work. Google AI Edge Gallery (Apache 2.0) was studied as an architectural reference only.",
    "about.typefaceTitle" to "Persian typeface — Vazirmatn by Saber Rastikerdar",
    "about.typefaceLicense" to "Vazirmatn · SIL Open Font License 1.1 — bundled inside the app, works fully offline.",

    // --- ViewModel notifications ---
    "notify.modelReady" to "{0} is ready — link it to a persona in the AI Profile.",
    "notify.paused" to "Paused — tap to resume",
    "notify.downloadFailed" to "Download failed",
    "notify.importFailed" to "That file could not be imported as a model.",
    "notify.imported" to "Model copied into app storage — run Test Model to load it.",
    "notify.personaDeleted" to "{0} and their chats were removed.",
    "notify.modelDeletedWithFile" to "{0} removed and its file deleted.",
    "notify.modelDeleted" to "{0} removed (model file kept on disk).",
    "notify.modelLoaded" to "Model loaded successfully",
    "notify.configValid" to "Configuration looks good — it will be used on the next message.",
    "notify.memorySaved" to "Memory saved.",
    "notify.memoriesReset" to "Memories reset.",
    "notify.allCleared" to "All chats, personas and memories were cleared.",
    "notify.baseUrlRequired" to "Add the API base URL first.",
    "notify.modelNameRequired" to "Add the model name first.",
    "notify.apiKeyRequired" to "Add the API key first.",
)
