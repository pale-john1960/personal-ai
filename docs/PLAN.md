# Personal AI — Plan

Working name only (final name undecided). Native Android app: chat with
on-device LLMs (LiteRT-LM) and cloud AI APIs through rich, customisable
**personas**. UI follows the owner's reference mockup (8 screens) —
re-implemented originally.

## Core concepts

- **AiModel** — a runnable model: local file (`.litertlm`/`.task`) or an
  API provider config. Has capability flags, context size, backend,
  sampler config.
- **Persona** — a character: name, avatar, tagline, personality chips,
  tone, description, **its own system prompt**, optional custom greeting,
  scenario, and a **link to exactly one AiModel**.
  - Many personas can share one model (e.g. five personas on one Gemma).
  - A persona can be re-pointed at a different model at any time.
  - Effective system prompt = global prompt (Settings) + scenario framing
    + persona prompt + traits/tone summary + memories, in that order
    (`PromptComposer` — documented, testable).
- **Personality tweaker** — one reusable editor used in (a) the
  persona-creation flow and (b) the AI Profile screen. Same fields, same
  validation.

## Reference screens → implementation map

| # | Mockup screen | Route | Status |
|---|---|---|---|
| 1 | Welcome (artwork hero, logo, Get Started/Settings) | `welcome` | ✅ |
| 2 | Chat (persona header, glass bubbles, inline art, composer) | `chat/{chatId}` | ✅ streaming, choice chips, RTL/LTR, capability-gated composer, dictation, file attach, image-gen dialog, TTS |
| 3 | AI Profile (avatar+camera, chips, 0/500, tone, avatar picker) | `persona/{id}` | ✅ shared tweaker; 15-portrait picker + initial fallback; model link + scenario + greeting + system prompt |
| 4 | Add Model (source radios, path, context, GPU, Test Model) | `model/{id?}` | ✅ all five sources; sampler fields; capability switches; Test = real engine load (local) / config validation (API); content:// warning |
| 5 | Chats (All/Favorites/Pinned tabs, search, bottom nav + centre FAB) | `chats` | ✅ tabs, search, live previews, pinned/favorite seed data |
| 6 | Settings (General/Notifications/Privacy) | `settings` | ✅ 8-theme picker, global prompt, auto-save, toggles, privacy, clear-data |
| 7 | AI Memory (toggle, saved list, add, reset/export) | `memory` | ✅ CRUD + JSON export to clipboard |
| 8 | Drawer (New Chat, Companions, Model Manager, Memory, Settings, Import/Export, About) | drawer | ✅ all entries navigate; Import/Export = honest "later phase" notice; About screen |

Extra: Explore (`explore`) — scenario picker + companions grid;
Persona creation (`persona/new?scenarioId=`); Model Manager (`models`).

## Default scenarios

1. **General Chat** — no extra framing; global+persona prompts only.
2. **Companion** — warm, supportive framing; remembers memory items.
3. **AI Storyteller** — opens with the start of an original short tale and
   continues turn by turn; demo engine illustrates the first beat with the
   forest artwork.
4. **AI Game Maker** — narrative adventure: the AI describes a scene, then
   offers 2–4 choice chips; the user taps a chip *or* types a free-form
   action. `GameChoiceParser` lifts trailing numbered/bulleted lists from
   real model replies into the same structured chips the demo engine
   emits natively.

## Themes (beyond light/dark)

Sakura Night (default), Persian Night, Persian Garden (light), Sakura
Light, Midnight, Forest, Ocean, Sunset. A theme = full Material3
`ColorScheme` + hero gradient pair + bundled background artwork (most
themes). Chosen in Settings → Appearance, persisted in DataStore, applied
at the root composable; artwork also tints Welcome (full) and Chat (faint).

## Chat text: Unicode, RTL/LTR

- Full Unicode throughout (Room stores UTF-8 as-is; Compose renders every
  script; the composer is a standard text field — IME, emoji and bidi
  input come from the platform).
- **Auto direction per message**: first strong-directional character wins
  (Arabic/Persian/Hebrew ranges → RTL bubble, right-aligned text);
  otherwise LTR. Per-chat override (AUTO/Force LTR/Force RTL) stored on
  the Chat row for a future chat-settings sheet.

## Capability-driven UI

`ModelCapabilities(text, visionInput, imageGeneration, speechInput,
speechOutput, fileUpload, webAccess, tools)`:
- Composer "+" menu offers file attach / image generation / ask-image /
  web search; entries appear or explain themselves based on the linked
  model's flags.
- Dictation (platform STT) and read-aloud (platform TTS) work regardless
  of model — they are app code, per the Edge Gallery guide's separation
  of concerns. The demo engine advertises exactly the app-side features
  so the whole composer is explorable with zero setup.
- LiteRT-LM models map capability flags onto vision/audio backends at
  engine build time; API engines map provider features.

## Models & providers

- Local: typed absolute path or SAF browse (with the content:// trap
  warning), context size 512–32768, GPU layer Auto/GPU/CPU (LiteRT-LM
  only; GGUF runs on the CPU), sampler (temperature/topK/topP),
  capability switches. Two file formats, detected from the file header:
  `.litertlm`/`.task` (LiteRT-LM) and `.gguf` (llama.cpp). Test Model
  performs a REAL engine load for local models (seconds, off main thread)
  and reports the backend actually in use; API models validate
  configuration.
- API sources exactly as the mockup: Local Model, OpenAI Compatible API,
  Anthropic Claude, Google Gemini, Other API — all with real streaming
  adapters. Models are user-supplied under their own licenses.

## Memory system

Per-persona (null personaId = global) with a global enable toggle.
Short saved facts the user adds; injected into the system prompt when
enabled. v0.1: manual add/delete, list, reset, JSON export to clipboard.
Auto-extraction from chats is a later phase, always opt-in.

## Error handling strategy

- `AppError` sealed type + `AppResult` wrapper; nothing throws across the
  UI boundary.
- Failed replies → in-chat ERROR bubbles with Retry (same user turn is
  regenerated); Stop persists the partial reply; empty replies get a
  clear message; engine/network failures show the provider's own error
  text (truncated).
- Validation with friendly messages: empty model path, missing file,
  wrong extension, content:// URI, empty name, description >500 chars,
  memory >300 chars.
- Generation on IO/Default dispatchers; cancellation is cooperative.

## Phases

- **Phase 0 — v0.1 (this delivery)**: docs + plan, full Compose UI for all
  8 mockup screens + Explore/Persona/Model editors, Room/DataStore
  persistence, DemoEngine (scenario-aware, streaming, choices, art),
  LiteRT-LM engine, OpenAI/Anthropic/Gemini streaming adapters, 8 themes,
  RTL/LTR, capability-gated UI, dictation/TTS/file attach, image-gen UI,
  debug APK built and delivered. ✅ `assembleDebug` passes.
- **Phase 1 — depth**: model download (WorkManager + resume + HF auth),
  benchmark-lite (tok/s), Ask Image for vision models, per-chat
  direction override UI, Keystore-backed API keys, full JSON import/export.
- **Phase 2 — intelligence**: memory auto-extraction (opt-in), web-search
  tool + citations (needs a search-provider key), LiteRT-LM tool calling
  (current-time device tool), MCP client exploration.
- **Phase 3 — web**: KMP extraction of `domain/`, WebGPU engine for
  small browser LLMs.

## Build & verification

- `./gradlew :app:assembleDebug` — verified passing (JDK 17, Android SDK
  35) in the build VM. APK delivered to the owner for on-device smoke
  testing.
- No emulator in the build VM: on-device smoke checklist (welcome →
  chats → each scenario → persona create/edit → add/test model with valid
  + invalid path → memory add/delete → theme switch → paste a Persian
  sentence and confirm the bubble renders right-aligned).
