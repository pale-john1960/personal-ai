# Licenses & Copyright Record

**Policy (strict):** all code in this repository is original work written
for this project. Third-party projects are consumed only as documented
libraries or studied as architectural references — never copied.

## This project

- All Kotlin source, docs, and text: original work for the repository
  owner. No license granted to third parties yet (pre-release); a license
  will be chosen before any public release.

## Studied (reference only — nothing copied)

- **Google AI Edge Gallery** (`google-ai-edge/gallery`) — Apache License
  2.0. Studied to learn on-device LLM app architecture: engine-per-model
  lifecycle, allowlist-style model metadata, capability flags driving UI,
  WorkManager downloads, native system prompts in LiteRT-LM. No source
  files, layouts, strings, icons, or assets were copied. Our analysis:
  `docs/EDGE_GALLERY_ANALYSIS.md`.

## Libraries (normal Maven dependencies, intended use)

- **LiteRT-LM** (`com.google.ai.edge.litertlm:litertlm-android`, pinned
  0.18.1) — Apache 2.0. The on-device inference runtime for `.litertlm`
  models.
- **java-llama.cpp Android AAR** (`net.ladenthin:llama-android` and
  `net.ladenthin:llama-kotlin`, pinned 6.0.0; https://github.com/bernardladenthin/java-llama.cpp)
  — MIT. Bundles **llama.cpp / ggml** (MIT, © the ggml authors) as the
  CPU inference runtime for GGUF models, plus its transitive Java
  dependencies: Jackson (Apache 2.0), SLF4J (MIT), JSpecify (Apache 2.0),
  Checker Framework qualifiers (MIT).
- **Jetpack Compose / Material3 / Room / DataStore / Navigation /
  Activity / Lifecycle / Core-KTX** — Apache 2.0 (AndroidX).
- **Kotlin stdlib + coroutines** — Apache 2.0 (JetBrains).
- **Material Icons Extended** — Apache 2.0 (AndroidX).

## Bundled font

- **Vazirmatn** (`app/src/main/res/font/vazirmatn_*.ttf`) — SIL Open Font
  License 1.1, designed by **Saber Rastikerdar** (صابر راستی‌کردار), who
  passed away in 2024. The typeface is bundled so Persian renders offline;
  the About screen carries a short tribute in every app language.

  *In memory of Saber Rastikerdar, who gave the Persian language a voice
  on every screen. روحت شاد و یادت گرامی.*

## Models (never bundled)

Users supply their own model files (`.litertlm` or `.gguf` from Hugging
Face or their own storage), each governed by its own license (Gemma Terms
of Use, Llama Community License, Apache 2.0, etc.), accepted where the user
obtains the model. The built-in catalog only lists download URLs and the
license family of each file. This app
neither distributes models nor mediates their licenses. The Model Manager
shows a reminder: *"Models are supplied by you and governed by their own
licenses — check the model's license before importing."*

## Provider names

Gemma, Llama, Claude, Gemini, OpenAI, and related names are used
nominatively, to identify what the user configures. No logos, no
endorsement implied.

## Artwork

The bundled artwork (theme backgrounds, persona portraits, logo, story
scene) is original, AI-generated for this project. Its provenance is
documented in the owner's canonical asset repository
(`myai-companion/assets-source`, see its `ASSETS.md`); copies are
committed here under `app/src/main/assets/artwork/` so the app builds
standalone.
