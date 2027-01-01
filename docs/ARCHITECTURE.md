# Architecture

Clean, layered, deliberately lean (single `:app` module in v0.1; packages
enforce the layers). Domain code is pure Kotlin — no Android imports — so
it can be lifted into Kotlin Multiplatform for the future web version.

```
ui/ (Compose screens, ViewModels, theme)
  -> domain/ (entities, prompt composer, direction detection)  [pure Kotlin]
    -> data/ (Room DAOs/entities, DataStore, repositories)
    -> engine/ (InferenceEngine implementations)
```

## Packages (`com.personalai.app`)

- `domain/` — `Models.kt` (entities + enums + scenario catalogue),
  `Errors.kt` (`AppError`/`AppResult`), `TextDirection.kt` (RTL/LTR),
  `PromptComposer.kt` (effective system prompt), `GameChoiceParser.kt`.
- `data/` — `AppDatabase.kt` (Room), `Daos.kt`, `Entities.kt` (rows +
  mappers), `Repositories.kt`, `SettingsStore.kt` (DataStore), `Seed.kt`
  (first-run personas/chats/memories), `AppContainer.kt` (manual DI).
- `engine/` — `InferenceEngine.kt` (contract + capability + chunk types),
  `DemoEngine.kt` (scenario-aware demo, streaming + choices + art),
  `LiteRtLmEngine.kt` (real on-device LiteRT-LM inference),
  `GgufEngine.kt` (GGUF inference via llama.cpp / java-llama.cpp's Android
  AAR: chat messages + the model's own chat template, prompt caching,
  Flow streaming, native cancellation),
  `History.kt` (shared history budgeting + alternation for both on-device
  engines), `ModelFormatDetector.kt` (magic-byte file format detection),
  `OpenAiApiEngine.kt`, `AnthropicEngine.kt`, `GeminiEngine.kt` (real
  streaming adapters, HttpURLConnection + org.json, zero extra deps),
  `EngineRouter.kt` (per-model routing by source and file format — no
  silent demo fallbacks), `ModelFileValidator.kt`, `ModelCatalog.kt`
  (verified LiteRT-LM and GGUF starter downloads).
- `ui/` — `MainActivity.kt` (nav + drawer), `AppViewModel.kt` (the hub),
  `theme/Theme.kt` (8 themes), `components/` (artwork loader, avatar,
  glass card, chips), `screens/` (one file per screen).
- `util/` — time formatting for chat lists.

No Hilt in v0.1 — hand-rolled `AppContainer` (fewer moving parts, faster
cold builds; revisit if the object graph grows).

## Entities

- **AiModel**(id, name, source: LOCAL/OPENAI_COMPATIBLE/ANTHROPIC/GEMINI/
  OTHER_API, format: LITERT/GGUF (local files only; detected from the file's
  magic bytes, Room schema v5), localPath?, baseUrl?, remoteModelName?,
  apiKey?, contextSize, gpuLayers, temperature/topK/topP, historyTurns,
  capabilities, createdAt)
- **Persona**(id, name, tagline, description, personalityTraits, tone,
  systemPrompt, scenarioId, modelId → AiModel, avatarAsset?, greeting?,
  isFavorite, createdAt)
- **Chat**(id, personaId, title, directionOverride: AUTO/LTR/RTL, pinned,
  favorite, lastMessageAt, lastMessagePreview, createdAt)
- **Message**(id, chatId, role: USER/ASSISTANT/SYSTEM_NOTICE, text,
  kind: NORMAL/IMAGE/ERROR/NOTICE, choices, imageAsset?, createdAt)
- **MemoryItem**(id, personaId? (null = global), text, createdAt)
- **AppSettings** (DataStore): themeId, globalSystemPrompt, memoryEnabled,
  languageTag, autoSaveChats, notifications/sound/vibration, privacyMode,
  welcomeSeen.
- **Scenario**(id, title, tagline, framingPrompt, openingLine?) —
  code-defined catalogue: general, companion, storyteller, game_maker.

Relationships: AiModel 1—n Persona; Persona 1—n Chat; Chat 1—n Message;
Persona 1—n MemoryItem. Deleting a model that personas use is blocked
(`AppError.ModelInUse`) — the UI re-points personas instead of orphaning
them.

## InferenceEngine

```kotlin
interface InferenceEngine {
    val id: String
    fun capabilities(model: AiModel?): ModelCapabilities
    suspend fun load(model: AiModel?): AppResult<Unit>
    fun generate(request: GenerateRequest): Flow<GenerateChunk>  // Text(cumulative)/Choices/Image/Error/Done
    suspend fun generateImage(model: AiModel?, prompt: String): AppResult<String>
    suspend fun unload()
}
```

- **DemoEngine** — deterministic, offline, streams word-by-word,
  scenario-aware (story instalments with an illustrated beat, game scenes
  with `Choices` chunks). The chat header always shows "Demo engine"
  while it answers; new demo chats get a one-time NOTICE explaining how to
  link a real model.
- **LiteRtLmEngine** — real on-device inference on the verified 0.18.1
  API: `Engine(EngineConfig(...))` → `initialize()` (GPU first, one CPU
  fallback) → per request `createConversation(ConversationConfig(
  systemInstruction, initialMessages, samplerConfig))` →
  `sendMessageAsync(text)` Flow of cumulative messages re-emitted as
  `Text` chunks. One Engine per loaded model (kept alive between turns),
  conversations per request (isolation over KV-cache speed). All
  engine/conversation operations serialised through a Mutex.
- **GgufEngine** — one `LlamaModel` per loaded `.gguf`, kept alive
  between turns and closed on unload (native memory is not GC-managed).
  Each request is `InferenceParameters.withMessages(system, history +
  user turn)` with `cachePrompt`, so llama.cpp applies the model's own chat
  template; tokens stream through `generateChatFlow` (llama-kotlin) and a
  collector cancellation stops the native generation. CPU backend, 4
  threads capped by the core count, GPU layers 0. API 28+ (manifest
  override keeps the app at minSdk 26; older devices get a typed error).
- **OpenAiApiEngine / AnthropicEngine / GeminiEngine** — real streaming
  SSE adapters over each provider's native wire format (system prompt is a
  first-class field in all three). Zero dependencies beyond org.json.
- **EngineRouter** — the ViewModel's single engine; routes by the
  persona's linked model (source, then file format: GGUF → GgufEngine,
  LiteRT-LM → LiteRtLmEngine). Switching format unloads the other on-device
  engine first. Demo answers ONLY for no-model/demo records; real engines
  surface real errors with Retry.

## Theming

`ThemeSpec(id, displayName, colorScheme, gradientStart, gradientEnd,
gold, backgroundAsset?)` — 8 specs. `PersonalAiTheme(themeId)` wraps
Material3 and exposes the spec via `LocalThemeSpec`. Screens use
`MaterialTheme.colorScheme` + the spec's gradient/artwork for hero areas.

## Errors & threading

- `sealed class AppError` (ModelNotFound/ModelInvalid/ModelInUse/
  EngineNotReady/InferenceFailed/Validation/Storage/Network/Unsupported/
  Unknown) + `sealed class AppResult<out T>` (Ok/Err) with `appTry`.
- All DB/engine work on `Dispatchers.IO`; streaming on `Dispatchers.IO/
  Default`; UI state via `StateFlow`. No blocking calls on main.
- Failed generations persist as `MessageKind.ERROR` bubbles with Retry;
  Stop persists the partial reply; ViewModels emit one-off snackbars via
  `SharedFlow<String>`.

## Persistence notes

Room DB `personal-ai.db`, version 1, `fallbackToDestructiveMigration`
acceptable pre-1.0 only (flagged in DEVLOG). Lists (traits, choices,
capabilities) are stored as "•"-delimited strings via small converters —
flat schema, export-friendly. Chat rows carry a denormalized
`lastMessagePreview` for a fast chats list.

## Future web version

`domain/` is pure Kotlin (entities, scenarios, prompt composition,
direction detection, choice parsing) so it can move to Kotlin
Multiplatform and be shared with a browser app for small web LLMs
(e.g. WebGPU runtimes). Android-only code (Room, DataStore, Compose,
LiteRT-LM) stays in `data/`/`engine/`/`ui/` adapters behind the
`InferenceEngine` interface — a WebGPU engine would slot straight in.
