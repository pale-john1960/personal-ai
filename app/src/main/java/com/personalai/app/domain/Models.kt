package com.personalai.app.domain

/**
 * Pure-Kotlin domain model. No Android imports in this layer: it is written
 * so it can be lifted into Kotlin Multiplatform for the future web version.
 */

// ---------------------------------------------------------------------------
// Models (the "brains")
// ---------------------------------------------------------------------------

enum class ModelSource { LOCAL, OPENAI_COMPATIBLE, ANTHROPIC, GEMINI, OTHER_API }

/** Container format of a local model file — decides which on-device engine
 *  runs it. Detected from the file itself (magic bytes + extension), never
 *  guessed from the name: a `.gguf` renamed to `.litertlm` still loads as
 *  GGUF. API models are unaffected. */
enum class ModelFormat {
    /** Google's LiteRT-LM container (`.litertlm`, `.task`) — GPU-capable. */
    LITERT,
    /** llama.cpp's GGUF container (`.gguf`) — runs on the CPU via llama.cpp. */
    GGUF,
    ;

    val isGguf: Boolean get() = this == GGUF
}

/** What a model can do. Drives the UI: composer buttons (attach / mic /
 *  camera) appear only when the linked model supports them, and unsupported
 *  requests produce a friendly notice instead of a dead end. */
data class ModelCapabilities(
    val text: Boolean = true,
    val visionInput: Boolean = false,
    val imageGeneration: Boolean = false,
    val speechInput: Boolean = false,
    val speechOutput: Boolean = false,
    val fileUpload: Boolean = false,
    val webAccess: Boolean = false,
    val tools: Boolean = false,
)

data class AiModel(
    val id: Long = 0,
    val name: String,
    val source: ModelSource = ModelSource.LOCAL,
    /** Container format of [localPath] (local models only). */
    val format: ModelFormat = ModelFormat.LITERT,
    val localPath: String? = null,
    val baseUrl: String? = null,
    val remoteModelName: String? = null,
    /** API key for cloud providers. Stored in the local Room database in
     *  v0.1 (on-device only, never sent anywhere except the provider itself).
     *  Moving it to Keystore-backed storage is a planned hardening step. */
    val apiKey: String? = null,
    val contextSize: Int = 8192,
    val gpuLayers: String = "Auto",
    val temperature: Double = 0.8,
    val topK: Int = 40,
    val topP: Double = 0.95,
    /** How many recent turns (user+assistant pairs) to send as context. */
    val historyTurns: Int = 12,
    val capabilities: ModelCapabilities = ModelCapabilities(),
    val createdAt: Long = System.currentTimeMillis(),
)

// ---------------------------------------------------------------------------
// Personas (the "characters")
// ---------------------------------------------------------------------------

data class Persona(
    val id: Long = 0,
    val name: String,
    val tagline: String = "",
    val description: String = "",
    val personalityTraits: List<String> = emptyList(),
    val tone: String = "Warm & Friendly",
    val systemPrompt: String = "",
    val scenarioId: String = Scenario.GENERAL_ID,
    val modelId: Long? = null,
    /** Bundled artwork file name under `assets/artwork/avatars/`, or null
     *  to fall back to the coloured initial avatar. */
    val avatarAsset: String? = null,
    /** Chat cover artwork (bundled file under `assets/artwork/`); null =
     *  use the active theme's background. */
    val backgroundAsset: String? = null,
    /** Optional custom opening line; null = use the scenario's default. */
    val greeting: String? = null,
    /** Per-companion override of the scenario's system prompt; null = use
     *  the scenario default. Edited from the AI Profile. */
    val scenarioPromptOverride: String? = null,
    /** Which language the companion answers in. */
    val responseLanguage: ResponseLanguage = ResponseLanguage.USER,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Reply-language policy for a companion. Injected as ONE short sentence
 *  (~6 tokens), never as a translated prompt. */
enum class ResponseLanguage {
    /** Follow the app's selected language. */
    APP,
    /** Mirror whatever language the user writes in (default). */
    USER,
    ENGLISH,
    JAPANESE,
    PERSIAN,
    CHINESE_SIMPLIFIED,
    CHINESE_TRADITIONAL,
    ;
}

// ---------------------------------------------------------------------------
// Chats & messages
// ---------------------------------------------------------------------------

enum class ChatDirection { AUTO, LTR, RTL }

data class Chat(
    val id: Long = 0,
    val personaId: Long,
    val title: String = "",
    val directionOverride: ChatDirection = ChatDirection.AUTO,
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val lastMessageAt: Long = System.currentTimeMillis(),
    /** Denormalized preview of the newest message for the chats list. */
    val lastMessagePreview: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

enum class MessageRole { USER, ASSISTANT, SYSTEM_NOTICE }

enum class MessageKind {
    /** Plain text bubble. */
    NORMAL,
    /** Bubble rendered as an inline image card (story scenes, generated art). */
    IMAGE,
    /** Error bubble with a Retry action. */
    ERROR,
    /** Small centred notice ("Memory updated", "Model loaded"). */
    NOTICE,
}

data class Message(
    val id: Long = 0,
    val chatId: Long,
    val role: MessageRole,
    val text: String,
    val kind: MessageKind = MessageKind.NORMAL,
    /** Tappable options for the Game Maker scenario. */
    val choices: List<String> = emptyList(),
    /** Bundled artwork name or absolute file path for IMAGE messages. */
    val imageAsset: String? = null,
    /** Photos the user attached (absolute paths under files/attachments). */
    val imagePaths: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
)

// ---------------------------------------------------------------------------
// Memory
// ---------------------------------------------------------------------------

data class MemoryItem(
    val id: Long = 0,
    /** null = global memory available to every persona. */
    val personaId: Long? = null,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

// ---------------------------------------------------------------------------
// Scenarios (the default chat experiences)
// ---------------------------------------------------------------------------

data class Scenario(
    val id: String,
    val title: String,
    val tagline: String,
    val framingPrompt: String,
    val openingLine: String? = null,
    /** False for entries created with the Scenario Maker. */
    val builtin: Boolean = false,
) {
    companion object {
        const val GENERAL_ID = "general"
        const val COMPANION_ID = "companion"
        const val STORYTELLER_ID = "storyteller"
        const val GAME_MAKER_ID = "game_maker"

        val ALL: List<Scenario> = listOf(
            Scenario(
                GENERAL_ID, "General Chat", "Ask anything, brainstorm, get help",
                "You are a helpful, clear and honest assistant. Answer in the " +
                    "user's language unless asked otherwise.",
                builtin = true,
            ),
            Scenario(
                COMPANION_ID, "Companion", "A warm friend who listens and chats",
                "You are a warm, supportive companion. Be present, kind and curious; " +
                    "remember what the user shares and refer back to it naturally. " +
                    "Keep replies conversational — usually a few sentences, not essays.",
                openingLine = "Hi there — I'm really glad you're here. How has your day been going?",
                builtin = true,
            ),
            Scenario(
                STORYTELLER_ID, "AI Storyteller", "An unfolding story, told together",
                "You are a master storyteller. Tell a vivid, original story in short " +
                    "instalments (2-4 paragraphs), in the present tense, with rich sensory " +
                    "detail. Keep track of characters and plot across turns. End each " +
                    "instalment on a gentle hook and continue when the user asks. Never break " +
                    "character or add meta commentary.",
                openingLine = "Once upon a time, in a valley where the river ran silver under " +
                    "the moon, a young mapmaker found a door in the hollow of an old oak — " +
                    "a door that had not been there the day before… Shall I go on?",
                builtin = true,
            ),
            Scenario(
                GAME_MAKER_ID, "AI Game Maker", "A narrative adventure — you choose the path",
                "You are the Game Master of a text adventure. Describe each scene vividly " +
                    "in 2 short paragraphs, track the player's Health and Inventory in a " +
                    "short status line at the end, then ALWAYS end every turn with exactly " +
                    "3 numbered choices formatted as '1. choice text' (the player may also " +
                    "type custom actions instead). Keep the pace brisk, keep consequences " +
                    "consistent, and never break character or break the fourth wall.",
                openingLine = "You wake on the deck of a small airship drifting above a sea of " +
                    "clouds. The captain is missing, the wheel is turning slowly on its own, " +
                    "and a brass key lies at your feet. What do you do?",
                builtin = true,
            ),
        )

        fun byId(id: String): Scenario = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

/** Selectable chat-cover backgrounds (bundled artwork). */
val BACKGROUND_OPTIONS = listOf(
    "welcome_sakura_night.webp",
    "theme_persian_night.webp",
    "theme_midnight_ocean.webp",
    "theme_sunset_desert.webp",
    "story_forest_bridge.webp",
    "theme_persian_garden.webp",
)

val TONES = listOf(
    "Warm & Friendly", "Calm & Gentle", "Playful & Witty", "Serious & Thoughtful",
    "Cheerful & Energetic", "Professional & Concise", "Mysterious & Poetic",
)

val SUGGESTED_TRAITS = listOf(
    "Kind", "Supportive", "Curious", "Creative", "Patient", "Honest",
    "Humorous", "Wise", "Adventurous", "Empathetic", "Bold", "Gentle",
)

/** One selectable bundled avatar portrait. [file] is the file name inside
 *  `assets/artwork/avatars/`; [label] names the character it was drawn for. */
data class AvatarOption(val file: String, val label: String)

/** The 15 bundled persona portraits (5 female, 5 male, 5 AI entities) —
 *  original artwork generated for this project; see docs/LICENSES.md. */
val AVATAR_OPTIONS: List<AvatarOption> = listOf(
    AvatarOption("avatars/girl_luna_sakura.webp", "Luna — Sakura Storyteller"),
    AvatarOption("avatars/girl_aiko_moon_poet.webp", "Aiko — Moon Poet"),
    AvatarOption("avatars/girl_yara_persian.webp", "Yara — Persian Night"),
    AvatarOption("avatars/girl_nova_cyber.webp", "Nova — Cyber Oracle"),
    AvatarOption("avatars/girl_ember_forest.webp", "Ember — Forest Healer"),
    AvatarOption("avatars/boy_kian_persian_scholar.webp", "Kian — Persian Scholar"),
    AvatarOption("avatars/boy_ren_night_guardian.webp", "Ren — Night Guardian"),
    AvatarOption("avatars/boy_dante_tech_librarian.webp", "Dante — Tech Librarian"),
    AvatarOption("avatars/boy_orion_space_dreamer.webp", "Orion — Space Dreamer"),
    AvatarOption("avatars/boy_ash_nature_guide.webp", "Ash — Nature Guide"),
    AvatarOption("avatars/ai_neon_cat_spirit.webp", "Neon — Cat Spirit"),
    AvatarOption("avatars/ai_android_muse.webp", "Aura — Android Muse"),
    AvatarOption("avatars/ai_owl_oracle.webp", "Oracle — Owl Oracle"),
    AvatarOption("avatars/ai_fox_spirit.webp", "Vega — Fox Spirit"),
    AvatarOption("avatars/ai_cosmic_star_child.webp", "Stella — Cosmic Star Child"),
)


// ---------------------------------------------------------------------------
// Monetization (one-time purchase)
// ---------------------------------------------------------------------------

/** Everything that can be gated behind the one-time purchase. */
enum class Feature {
    UNLIMITED_COMPANIONS,
    SCENARIO_MAKER,
    WEB_SEARCH,
    VISION,
    APP_LOCK,
    EXPORT,
    ALL_THEMES,
}

/** Which features are premium. All `false` = the whole app is free. */
object FeatureFlags {
    val premium: Map<Feature, Boolean> = Feature.entries.associateWith { false }
    fun isPremium(feature: Feature): Boolean = premium[feature] == true
}

/** Free-tier limits. */
object FeatureLimits {
    const val freeCompanions: Int = 1
}

/** The user's purchase state. The store integration writes `unlocked`. */
object Entitlements {
    @Volatile var unlocked: Boolean = true

    fun canUse(feature: Feature): Boolean = unlocked || !FeatureFlags.isPremium(feature)
}
