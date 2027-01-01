# Personal AI

> Working name — final name not decided yet.

Your AI friend, always with you: a native Android chat app where you create
**personas** — characters with their own personality, tone, and system
prompt — and link each one to the AI model *you* choose: a local on-device
model (`.litertlm` via LiteRT-LM, or any `.gguf` via llama.cpp), an
OpenAI-compatible API, Anthropic Claude, Google Gemini, or another API.
Chat · Explore · Create · Be inspired.

## What's inside (v0.5.0)

- **GGUF models, on device** — import or download any `.gguf`
  (Llama, Qwen, Gemma, Phi…) and it runs fully offline through llama.cpp
  on the CPU, with token streaming and Stop. The app reads the file's
  header and picks the engine itself; Model Manager labels every model
  **LiteRT** or **GGUF**. Six verified GGUF starter downloads are built in.
- **Readable everywhere** — opaque cards and bubbles, and a Background
  setting (theme artwork / soft artwork / no background) so text stays
  legible over any theme.

- **Five languages, fully translated** — English, Japanese, Persian,
  Simplified and Traditional Chinese (359 strings × 5). Every screen,
  dialog, error and engine notice is translated; switching is instant and
  restart-free, Persian flips the layout to RTL and uses the bundled
  Vazirmatn typeface offline.
- **Scenario Maker + per-companion prompt control** — create and edit
  scenarios, and see/edit exactly which system prompt a companion gets.
- **Rich replies** — real tables (horizontal scroll when wide), code blocks
  with copy, quotes, task lists, links, math spans; copy raw Markdown or
  rendered text (Settings → Copy format).
- **Monetization-ready** — feature flags, entitlements and a paywall dialog
  are in place and fully unlocked in this build; see `docs/MONETIZATION.md`.
- **Personas, decoupled from models** — many personas can share one model;
  any persona can be re-pointed at another model at any time. The
  personality tweaker is one shared editor used in both the creation flow
  and the AI Profile screen.
- **Four default scenarios** — General Chat, Companion, AI Storyteller
  (illustrated instalments), and AI Game Maker (narrative adventure with
  tappable choice chips or free-form actions).
- **Eight beautiful themes** — Sakura Night (default), Persian Night,
  Persian Garden, Sakura Light, Midnight, Forest, Ocean, Sunset — each a
  full Material3 colour scheme with bundled background artwork. Not just
  light/dark.
- **Real engines behind one interface** — a clearly-labelled demo engine
  (works with zero setup, and always offered as a model choice), on-device
  inference via LiteRT-LM 0.18.1 and llama.cpp (GGUF), and streaming
  adapters for OpenAI-compatible, Anthropic, and Gemini APIs. No silent
  fallbacks: real engines surface real errors.
- **Unicode + RTL/LTR chat** — per-message automatic direction detection
  (Persian/Arabic/Hebrew render right-to-left), per-chat override field.
- **Capability-driven UI** — attach/mic/image controls appear only when
  the linked model supports them; unsupported requests get friendly
  notices, never dead buttons.
- **Voice & files** — platform dictation (SpeechRecognizer), read-aloud
  (TTS), and text-file attach work out of the box because they are app
  code; model-side speech/vision capabilities gate the rest.
- **Image generation UI** — an image-card message type plus a generate
  dialog; the demo engine returns labelled placeholder illustrations and
  real generation unlocks with an image-capable model.
- **AI Memory** — optional, user-controlled saved memories (global or
  per-persona), injected into the system prompt, with add/delete/reset/
  export-to-clipboard.
- **Robust error handling** — typed `AppError`/`AppResult` everywhere;
  failed replies become in-chat error bubbles with **Retry**; stop
  generation persists the partial reply.
- **Private by design** — local-first; chats and memories stay on-device.

## Build

Requires JDK 17 and the Android SDK (platform 35, build-tools 35).

```bash
./scripts/setup-gradle-wrapper.sh   # one-time: fetches the (binary) wrapper jar
./scripts/fetch-fonts.sh            # one-time: Vazirmatn TTFs into res/font
./gradlew :app:assembleDebug        # debug APK in app/build/outputs/apk/debug/
./gradlew :app:assembleRelease      # signed release (needs keystore.properties)
```

Release signing reads `keystore.properties` at the repo root (gitignored):
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`. The Vazirmatn
binaries are not committed (the repository stays text-only); without them
the build still succeeds and Persian falls back to the system font.

`minSdk 26` (Android 8.0), `compileSdk/targetSdk 35`. Toolchain: Kotlin
2.3.21, AGP 8.13.2, KSP 2.3.15, Gradle 8.14.3 (see `gradle/libs.versions.toml`).
GGUF models need Android 9 (API 28) — the llama.cpp AAR's floor — and a
64-bit device; on Android 8.x they report a clear error while everything
else keeps working. No NDK is required: both inference runtimes ship as
prebuilt Maven artifacts (which is why the universal APK is ~170 MB; an
App Bundle splits per ABI).
Tip for small-RAM machines: `gradle.properties` is tuned for ~4 GB VMs
(in-process Kotlin compilation, no parallel workers).

### Artwork

The bundled artwork (theme backgrounds, 15 persona portraits, logo, story
scene) is original, AI-generated for this project and committed under
`app/src/main/assets/artwork/` (provenance: the owner's canonical asset
repo `myai-companion/assets-source`, documented in its `ASSETS.md`). The
app degrades gracefully to gradients + initial avatars if artwork is
missing; `scripts/fetch-assets.sh` can re-download it from the canonical
source.

## Documentation

- [Plan](docs/PLAN.md) — concepts, screens, phases
- [Architecture](docs/ARCHITECTURE.md) — layers, entities, engine interface
- [How it works](docs/HOW_IT_WORKS.md) — plain-language explainer
- [Edge Gallery analysis](docs/EDGE_GALLERY_ANALYSIS.md) — what we learned
  from Google's on-device AI showcase app
- [Licenses](docs/LICENSES.md) — copyright & license record (read this)
- [DEVLOG](DEVLOG.md) — running development log; **read first if returning
  to this project after a break**

## Copyright & Licenses

All code in this repository is **original work**. Google AI Edge Gallery
(Apache 2.0) was used as an *architectural reference only* — no code,
layouts, strings, icons, or assets were copied; the LiteRT-LM library is
used as a normal Maven dependency, its intended use. **Model weights are
never bundled**: users supply their own model files, each governed by its
own license. Provider names (Gemma, Llama, Claude, Gemini, OpenAI…) are
used nominatively only. Full record: [docs/LICENSES.md](docs/LICENSES.md).
