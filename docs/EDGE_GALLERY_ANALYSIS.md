# Google AI Edge Gallery — Analysis (2026-12-03)

Studied via the owner's companion documentation (distilled from a shallow
clone of https://github.com/google-ai-edge/gallery, Android app under
`Android/src`). **No Gallery source code, layouts, strings, icons, or
assets were copied into this project** — this document is our own summary,
written for architectural reference only. See `docs/LICENSES.md`.

The full implementation guide — LiteRT-LM model loading, streaming,
tools, and internet access — lives in the companion repository:
`myai-companion/docs/EDGE_GALLERY_TECHNICAL_GUIDE.md`. This file records
what we adopted and why.

## License (verified)

Gallery's `LICENSE` is the **Apache License, Version 2.0**. Our policy is
stricter than Apache 2.0 requires: all code here is original; we only
consume the public LiteRT-LM library as a normal Maven dependency, its
intended use.

## What Gallery is

An experimental showcase app for running open LLMs fully on-device: model
discovery/download from Hugging Face, chat, "Ask Image", audio
transcription, prompt lab, agent skills/tools, benchmarking. Android 12+,
Kotlin + Jetpack Compose + Hilt.

## Patterns we adopted (in our own words, original code)

| Gallery pattern | How Personal AI uses it |
|---|---|
| Engine-per-model, conversation-per-chat lifecycle | `LiteRtLmEngine`: one `Engine` per loaded file kept alive; a `Conversation` created per request with the composed system prompt + history; all ops serialised via Mutex |
| Model allowlist with capability flags | `ModelCapabilities` data class on every `AiModel`, driving which composer controls exist |
| Native system prompt (LiteRT-LM `ConversationConfig.systemInstruction`) | `PromptComposer` output goes into the native slot — never smuggled into the first user turn |
| Streaming via Flow of cumulative messages | Re-emitted as cumulative `GenerateChunk.Text`; UI diffs nothing, it replaces |
| Downloads via WorkManager with resume + free-space checks | Planned Phase 1 (not in v0.1) |
| Tool calling / MCP / agent skills | Planned Phase 2; the `tools` capability flag already gates the UI |
| The model never touches the internet — app code does | Our stance exactly: web access will be a tool the app executes, with user-visible consent |

## Facts that shaped our engine code (verified against the 0.18.1 AAR)

- Maven artifact: `com.google.ai.edge.litertlm:litertlm-android:0.18.1`
  (pinned; upgrades are deliberate, tested steps).
- Kotlin metadata note: 0.18.1 carries Kotlin 2.4.0 metadata — the
  consuming module needs a Kotlin 2.3+ compiler. We build with Kotlin
  2.3.21 (a 2.2.x compiler fails with "incompatible version of Kotlin").
- API surface: `Engine(EngineConfig(modelPath, backend, visionBackend,
  audioBackend, maxNumTokens, cacheDir))` → `initialize()` (seconds; off
  main thread; store the reference only AFTER success; close exactly
  once) → `createConversation(ConversationConfig(samplerConfig,
  systemInstruction, initialMessages))` → `sendMessageAsync(text)` Flow.
- `Backend.GPU()` / `Backend.CPU()` / `Backend.NPU(nativeLibraryDir)`;
  GPU first with ONE CPU fallback at load time; the UI reports which
  backend is actually active.
- The `content://` trap: the native engine cannot open SAF picker URIs —
  it needs an absolute filesystem path. Our Add Model screen detects and
  explains this instead of failing cryptically.
- Manifest: `uses-native-library` entries for `libvndksupport.so` and
  `libOpenCL.so` (required=false) so GPU init works on more devices.
- Conversations are per-request in v0.1 (chat/persona isolation beats
  KV-cache reuse; documented trade-off, revisit if replies feel slow).
