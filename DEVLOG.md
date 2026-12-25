# DEVLOG — Personal AI

**If you are returning to this project after a break, read this file
first**, then `docs/PLAN.md` and `docs/ARCHITECTURE.md`. Newest entries at
the bottom. Every decision, every improvement beyond the spec (with
rationale), and every limitation is logged here — future agents depend on
this.

## Resume instructions

1. Read this file + `docs/PLAN.md` + `docs/LICENSES.md` (license rules are
   hard requirements: original code only, never bundle models).
2. Build: `./scripts/setup-gradle-wrapper.sh` once (fetches the binary
   wrapper jar), then `./gradlew :app:assembleDebug`. JDK 17 and Android
   SDK (platform 35, build-tools 35) required. APK lands in
   `app/build/outputs/apk/debug/app-debug.apk`.
3. RAM note: `gradle.properties` is tuned for ~4 GB machines
   (`-Xmx1400m`, in-process Kotlin compilation, no parallel). On a big
   machine you can raise the heap for faster builds.
4. Default engine is `DemoEngine` — the app is fully explorable with no
   model file. Add a real model via Model Manager to switch.
5. Git push from constrained sandboxes: GitHub SSH needs
   `KexAlgorithms curve25519-sha256` (the default post-quantum KEX stalls
   on MTU-limited networks); portable `openssh-client` works without root
   (`apt-get download` + `dpkg -x`).
6. Next planned work = Phase 1 in `docs/PLAN.md` (model download,
   benchmark-lite, Ask Image, Keystore keys, JSON import/export).

## 2026-12-03 — Session 1: analysis, build, v0.1 delivered

### Context

The owner asked for "my version" of the MyAI Companion concept in a fresh
repo (`personal-ai`), with the reference mockup (8 screens) as the UI
template, the previous repo's docs as the technical basis, an APK at the
end, and high-quality logs. The previous repo's agent could not run
Gradle in its VM (TCP-blocked daemon) — this VM has full network, so a
real Gradle build was the headline goal.

### Decisions

- **Kotlin 2.3.21 / AGP 8.13.2 / KSP 2.3.15 / Gradle 8.14.3** — KSP
  2.3.x requires Gradle 8.13+ and an AGP with `addKspConfigurations`
  (8.13+); Kotlin 2.3.21 reads litertlm 0.18.1's Kotlin 2.4.0 metadata
  (the N+1 rule; a 2.2.x compiler fails). Pinned in
  `gradle/libs.versions.toml`; upgrades are deliberate steps.
- **Room 2.7.2** (KSP2-compatible), Compose BOM 2024.12.01, minSdk 26,
  compileSdk/targetSdk 35. Single `:app` module; packages enforce layers.
- **Manual DI (`AppContainer`)** instead of Hilt — fewer moving parts,
  faster cold builds on 2 cores / 4 GB RAM; revisit if the graph grows.
- **Three real streaming API adapters** (OpenAI-compatible, Anthropic,
  Gemini) — the previous repo left Anthropic/Gemini as pending errors;
  this version implements their native wire formats (system prompt as a
  first-class field in all three; SSE streaming; org.json +
  HttpURLConnection, zero new dependencies).
- **DemoEngine advertises the app-side capabilities** (dictation, TTS,
  text-file attach, labelled placeholder images) so the composer is fully
  explorable with zero setup — the model-side flags (vision, web, tools)
  stay off because they need real integrations. Honesty preserved: the
  chat header always shows "Demo engine", and new demo chats get a
  one-time NOTICE explaining how to link a real model.
- **Artwork committed** under `app/src/main/assets/artwork/` (~6.6 MB
  WebP) so a fresh clone builds the full app standalone; the app still
  degrades to gradients + initial avatars when artwork is absent.
- **Error bubbles with Retry** instead of toast-only errors: a failed
  generation persists as `MessageKind.ERROR` with the same user turn
  regenerable; Stop persists the partial reply.
- **Chat list previews** denormalized onto the Chat row
  (`lastMessagePreview`) — avoids N+1 queries on the list screen.
- **APK ABI filter** arm64-v8a + x86_64 — cuts ~11 MB of unused natives
  (armeabi-v7a/x86) while keeping real devices + emulators covered.

### Improvements beyond the original spec (each with rationale)

- **Anthropic + Gemini real adapters** — spec listed the sources; the
  reference stopped at "pending". Native formats are ~150 lines each with
  org.json; shipping them makes "assign a persona to a completely
  different model" true for all five sources.
- **Image-generation message type + dialog** — spec: "if the model
  supports image generation, ensure the UI and backend can handle it".
  `GenerateChunk.Image` + `MessageKind.IMAGE` + `generateImage()` on the
  engine contract; demo returns labelled placeholder art; real engines
  return `Unsupported` honestly until an image adapter lands.
- **Per-message RTL auto-detection** (plus stored per-chat override) —
  mixed-language threads stay readable with zero user effort.
- **Capability-driven composer** — unsupported actions produce friendly
  notices instead of dead buttons; all engines drive the same UI logic
  from data.
- **Model-in-use delete guard** — prevents orphaned personas.
- **GameChoiceParser** lifts trailing numbered lists from real model
  replies into structured chips, so Game Maker works with any model that
  follows the scenario prompt.
- **Seed data mirroring the mockup** — 8 personas (one per bundled
  portrait used), 4 sample chats (favorite + pinned demonstrated), 3
  generic example memories. No real personal data anywhere.
- **8 themes from day one** (spec: "various, not just light/dark").

### Build war story (read if the build breaks)

1. KSP 2.3.15 needs Gradle 8.13+ → downloaded 8.14.3 (8.11.1 too old).
2. `addKspConfigurations` NoSuchMethodError → AGP 8.13.2 (8.7.3 too old).
3. `jvmTarget = "17"` string is an error in KGP 2.3 → `compilerOptions`
   DSL with `JvmTarget.JVM_17`.
4. System JVM may be a JRE (no javac) → portable Temurin JDK 17 extracted
   to `$HOME/jdk` (no sudo available).
5. Daemon "disappeared unexpectedly" = OS OOM kill on a 4 GB VM →
   `-Xmx1400m` + `kotlin.compiler.execution.strategy=in-process` (one JVM
   instead of Gradle daemon + Kotlin daemon).
6. `android.useAndroidX` missing → `gradle.properties`.
7. Compose gotchas: `Icons.Rounded.X` are extension properties — they
   need explicit imports; fully-qualified `androidx.compose.material.icons.
   Icons.Rounded.X` does NOT resolve. `ExposedDropdownMenu` is a member of
   `ExposedDropdownMenuBoxScope` — call it unqualified inside the box.
   `Surface(onClick=...)` needs a non-null onClick — split into
   clickable/plain variants in `TraitChip`.
8. `curl` without `-L` silently downloads a 0-byte file from redirecting
   hosts (services.gradle.org) — always `-L`.

### Incident: sandbox reset mid-session

The VM was wiped mid-session (everything outside the working project
folder deleted, including the JDK/SDK/Gradle and the then-unpushed UI
files). Recovery: domain/data/engine batches were already on GitHub;
UI files were rewritten from the session record and re-pushed; toolchain
was rebuilt (~1.5 GB downloads). Lesson logged: **push to the remote
early and often; never keep the only copy of code on a sandbox disk.**

### Known limitations (v0.1)

- No on-device smoke test yet: no emulator in this VM. Verification =
  successful `assembleDebug` + code-level review. The owner installs the
  APK; first-run checklist is in `docs/PLAN.md` (Build & verification).
- No model download (WorkManager) yet — users push/point to `.litertlm`
  files manually. Phase 1.
- API keys live in the local Room DB (on-device only, sent only to their
  provider). Keystore hardening planned. Phase 1.
- Import/Export is export-only (memories → JSON clipboard). Full
  chats+personas JSON file export/import is Phase 1.
- Web search / tool calling have UI hooks and capability flags but no
  integrations yet (need a search-provider key / tool runtime). Phase 2.
- Per-chat direction override is stored but has no UI toggle yet.
- Room uses destructive migration (fine pre-1.0; write explicit
  migrations before first public release).
- TTS reads replies on demand; no auto-speak option yet.

### Space / token discipline

- Toolchain lives under `$HOME` (JDK ~300 MB, SDK ~700 MB, Gradle ~500 MB;
  build caches ~1.5 GB). Download temp files deleted after use. No model
  files downloaded (demo engine suffices for the owner's first test; a
  small real model is a Phase 1 decision).
- Commits pushed via GitHub SSH (see resume instructions for the KEX
  workaround) in feature batches with conventional-commit messages.

### Build verification

- `gradle assembleDebug` → **BUILD SUCCESSFUL** (verified before the
  sandbox reset; re-verified after rebuilding the toolchain).
- APK: `app-debug.apk`, ~72 MB (arm64-v8a + x86_64, LiteRT-LM natives
  included), artwork bundled, debug-signed — ready to sideload.

## 2026-12-05 — Session 2: identity fix, experimental-API fix, APK delivered

### Events
- **Commit identity rewritten**: all history now authored as
  `pale-john1960 <pale-john1960@users.noreply.github.com>` (owner's GitHub
  account) via `git filter-branch --env-filter` + force-push. No agent
  names remain anywhere in the history.
- **Fixed `PersonaEditorScreen` experimental-API errors** (owner-reported
  build failure): `ExposedDropdownMenuBox` requires
  `@OptIn(ExperimentalMaterial3Api::class)`; the annotation was lost when
  the file was rewritten after a sandbox wipe. Re-added + import.
- **Artwork committed** (`feat(assets)`): the earlier assets commit was
  lost in a sandbox wipe before its push; redone from the canonical repo.
- Sandbox wiped TWICE more mid-session (everything outside
  `/home/z/my-project` deleted, including the portable ssh, JDK, SDK and
  Gradle). Recovery drill is now routine: re-extract openssh-client
  (`apt-get download` + `dpkg -x`, no root), restore `~/.ssh` from the
  key copy in `my-project/upload/`, re-clone, rebuild toolchain, rebuild.
  **The APK delivery path lives in `/home/z/my-project/public/` — the only
  location that survives resets.**
- Build hardened: detached retry-loop script (`/tmp/build-apk.sh` pattern)
  writes to a log and copies the APK to `public/` on success; long
  foreground commands get cancelled in this environment, so poll logs
  with short commands instead.
- APK built: **BUILD SUCCESSFUL in 5m 40s**, `app-debug.apk` ~75 MB
  (arm64-v8a + x86_64, LiteRT-LM natives, 23 artwork files bundled),
  delivered via the preview page download button.

### Delivery
- APK: served from the project preview at `/personal-ai-debug.apk`
  (download button on the landing page).
- Repo: https://github.com/pale-john1960/personal-ai — 12 commits, full
  history in the owner's name.

### Remaining (Phase 1 backlog)
- Model download (WorkManager, resume, HF auth); benchmark-lite; Ask
  Image for vision models; Keystore-backed API keys; full JSON
  import/export; per-chat direction override UI; auto-speak TTS option.
- Owner to run the first on-device smoke checklist (docs/PLAN.md).

## 2026-12-05 — Session 3: v0.2 — real models, functional settings, visual fixes

### Owner feedback addressed
- **"No way to add the actual model"** → built the full pipeline:
  - `ModelCatalog`: 4 verified `litert-community` `.litertlm` models with
    real HF URLs + sizes (Gemma 3 270M · 289 MB, Llama 3.2 1B · 919 MB,
    Qwen 2.5 1.5B · 1.5 GB, Gemma 4 E2B · 2.5 GB).
  - `ModelDownloader`: HTTP Range resume (`.tmp` partials survive
    cancel/app death), progress %, cooperative cancellation, UA header.
  - **SAF import fixed properly**: picked `content://` files are now
    COPIED into `filesDir/models/` and the real filesystem path is used —
    the old flow dead-ended at the content:// warning.
  - `ModelDownloadScreen` ("Get a Model"): Download/Pause/Resume + ready
    state + auto-registration in Model Manager.
  - Discoverability: chat-header engine status is now **tappable → Model
    Manager**; Models screen has Download + Add-manually CTAs.
- **Avatars never showed** — root cause: asset requests missed the
  `avatars/` folder prefix, so every portrait silently fell back to the
  coloured initial. Fixed in domain + seed.
- **Settings "not functional / messed up"** — every visible control is now
  wired: theme picker switches the app; Sound/Vibration actually play on
  replies; Privacy mode hides chats-list previews; removed the fake
  Auto-save + Notifications rows; distinct icons (was one Tune icon for
  everything); simplified sections.
- **"Backgrounds not used"** — Persona now has a `backgroundAsset` (Room
  schema v2) with a picker in the AI Profile; the chat screen got the
  mockup-style **cover header** (artwork + scrim + avatar + italic gold
  tagline), using the persona background or the theme artwork.

### Not done (honest)
- **Emulator visual pass**: no `/dev/kvm` in this VM; software-rendered
  emulator on 2 cores/4 GB is not viable alongside Gradle. Verification
  remains compile + on-device. Consider Paparazzi screenshot tests next.
- Room v2 uses destructive migration — existing debug installs lose data
  on upgrade (acceptable pre-release; fresh install recommended).

### Ops notes
- Sandbox wiped a 4th time; repo + toolchain (JDK/SDK/Gradle + Gradle
  dependency cache via `GRADLE_USER_HOME`) now live INSIDE
  `/home/z/my-project/toolchain/` and `/home/z/my-project/android-app/`
  — the only locations that survive resets. Build script:
  `/home/z/my-project/toolchain/build-apk.sh` (detached, retries, copies
  APK to `public/`). Kotlin gotcha logged: named args don't work on Java
  constructors (`FileOutputStream(file, append = b)` fails).

## 2026-12-05 — Session 4: v0.2.1 — screenshot-driven fixes

### Owner screenshots (from the v0.1 APK) — root causes and fixes
- **Settings text stacked on itself**: `GlassCard` passed its content
  straight into Material3 `Surface`, whose content lays out like a **Box**
  — every card with multiple children drew them on top of each other.
  `GlassCard` now wraps children in a `Column`; fixes Settings and every
  other multi-child card. (Present in v0.2 too — caught here.)
- **"Pages not full / gaps top and bottom"**: MainActivity's Scaffold
  insets stacked with each screen's own `statusBarsPadding`. The root
  Scaffold now uses `contentWindowInsets = 0` and a transparent
  container — screens own their insets.
- **Chat backdrop invisible**: alpha 0.16 → 0.5 with a lighter scrim;
  plus a **global theme-artwork backdrop behind every screen** (mockup
  behaviour), so themes visibly change the whole app.
- **Two pen icons**: drawer pen was already a Menu icon in v0.2; chat
  **avatar and name now open the AI Profile**.
- **Drawer had no back**: `BackHandler` closes it on system back.
- **"Pinned pin but nothing pins"**: long-press a chat → Pin/Unpin,
  Favorite, Delete (confirm dialog). ViewModel `toggleChatPinned/Favorite`.
- **Typed model path → permission denied**: added
  `MANAGE_EXTERNAL_STORAGE` + legacy storage permissions and a
  **"Grant storage access"** button (All-files-access settings intent)
  for `/storage/...` paths; the validator now distinguishes
  permission-denied from missing files. Picking via Browse copies into
  app storage (v0.2) and never needs the permission.
- The owner's screenshots were from v0.1 — avatars/content:// import were
  already fixed in v0.2; v0.2.1 adds everything above.

### Ops
- Sandbox wiped a 5th time (took the repo clone, JDK/SDK/Gradle, build
  script; the Gradle dependency cache and the delivered APK survived).
  Recovery ~6 minutes: re-clone, re-extract ssh, re-download toolchain.
  All work was already pushed — zero code lost.

## 2026-12-06 — Session 5: v0.3.0 — real-model polish round

### Owner feedback (real model ran on CPU!) — all addressed
- **GPU reply was `<unused10>` garbage**: the Gemma 3 270M q8 file is a
  CPU build. Catalog models now carry the backend their file targets;
  downloads auto-register with it ("CPU" for gemma3-270m, SmolLM2,
  FunctionGemma; "GPU" for the rest). Editable per model as before.
- **Only the last fragment of a reply persisted**: LiteRT-LM 0.18.1 emits
  per-step DELTAS on-device (not cumulative as documented). The engine now
  detects either form (`text.startsWith(fullText)` → replace else append)
  — full replies stream and persist correctly.
- **Text hard to read over backgrounds**: bubbles are 0.95-opacity glass
  with a hairline outline; the chat backdrop stays visible around cards.
- **Content hidden behind the Android nav bar** (Model Manager messages,
  scroll ends): every scrollable screen + the snackbar host now pad above
  the navigation bar; editors also pad for the keyboard.
- **No loading feedback**: a "Loading model — first reply can take a
  while…" progress strip shows whenever generation starts before the first
  token arrives.
- **History control**: new per-model "History turns" (how many user+AI
  turns are sent as context, 0–50, schema v3); honored in generate.
- **10-model catalog with configs** (all verified against the HF API):
  Gemma 3 270M (CPU, ctx 2048, t 0.7), SmolLM2 360M (CPU), FunctionGemma
  270M tools (CPU, t 0.3), Llama 3.2 1B/3B ⭐stories (GPU, t 0.9), Qwen
  2.5 1.5B, DeepSeek R1 1.5B (reasoning, t 0.6), Gemma 4 E2B/E4B
  ⭐all-rounder/storyteller (vision+audio+tools, ctx 8192), Phi-4 mini.
  Each with size, backend, context, temp/topK, history depth,
  capabilities — shown on the download screen, editable after.
- **Rich replies**: dependency-free renderer — fenced code blocks with a
  copy button, pipe tables (monospace card), bullet/numbered lists,
  headings, **bold**, `inline code`, full text selection for copying.
- **Chat export**: header share button → transcript preview → copy.
- **Memory visibility**: Settings → Diagnostics (app memory, device
  free/total RAM, storage free — no permissions) + model-size guidance.
- **Delete model + file**: delete dialog offers "Also delete the model
  file from storage".
- **Chat history is in the DB** (Room) — the fragment bug above only made
  it look otherwise.

### Not done
- Composer (+/voice) menu redesign — deferred (owner: not crucial).
- Ask Image / audio input wiring for the Gemma 4 multimodal files — next.

### Ops
- Sandbox wiped a 6th time mid-batch; recover.sh restored repo + ssh +
  toolchain in ~2 min. Compile-error loop burn reminder: Kotlin named args
  don't work on Java constructors; always check imports first
  (`remember` cost 3 build cycles this session).

## 2026-12-06 — Session 6: v0.3.1 — second real-device feedback round

### Owner feedback — all addressed
- **Theme text unreadable over artwork**: global adaptive scrim
  (0.86/0.66/0.86 of the theme background) under all content — art shows
  through, text readable in every theme; GlassCard opacity → 0.9.
- **Long chats fail ("conversation role must alternate") and sometimes
  die silently**: LiteRT history now (a) MERGES consecutive same-role turns
  (the template error came from e.g. a user message after an erased error)
  and (b) is trimmed to a char budget (~3 chars/token × context × ¾) so
  long chats stop overflowing the window.
- **Status under the model name never changed / wrong colors**: header
  status is now LIVE — recomputed from the persona's linked model;
  green = engine ready, RED = local model not loaded or API config missing.
- **Mic "not implemented"**: the missing runtime RECORD_AUDIO permission
  request — now asks properly, then launches the recognizer.
- **Ask Image "not implemented"**: real multimodal path — picker → copy to
  cache → `Contents.of(Content.ImageFile, Content.Text)` through LiteRT
  vision models (Gemma 4 E2B/E4B). Demo engine explains honestly.
- **File attach dumped into composer**: now an attachment chip + the
  content is sent with the message (📄 header), removable before send.
- **AI creation order**: Name and Tagline are the FIRST fields.
- **Scenario not working on create/edit**: openings now play whenever a
  chat has no messages (previously only for explicit "new chat"); Game
  Maker framing upgraded to the owner's Game-Master template (vivid scene,
  Health/Inventory status line, exactly 3 numbered choices + free-form
  actions); Storyteller framing strengthened (present tense, continuity,
  no meta commentary).

### Ops
- Sandbox wiped a 7th time INCLUDING toolchain and recover.sh; recover.sh
  recreated (idempotent bootstrap in DEVLOG resume instructions). Wipe also
  corrupted Gradle transforms cache — fix: stop daemons, delete
  `caches/8.14.3` + `journal-1`, rebuild transforms from modules cache.
- Kotlin gotcha: local functions must be declared BEFORE lambdas that
  reference them (cost one build cycle).

## 2026-12-25 — Session 7: v0.4.1 — full 5-language i18n, bundled font, offline typography, readable themes

### Context

Owner feedback round: (a) parts of the app still showed raw English after
the language picker (several screens never called `t()`), (b) the Persian
typeface was a RUNTIME download — an online dependency, (c) text was hard
to read over themed artwork on some screens, (d) the 15 bundled persona
portraits' seed content (taglines/descriptions, sample chats, memories)
was English-only, (e) the Saber Rastikerdar tribute was missing from the
remote branch, (f) errors/messages should all come from the tables so they
are easy to modify and scale, (g) deliver a signed APK + CI.

### The headline bug: translations never applied app-wide

`LocalAppLanguage` (the CompositionLocal behind every composable `t()`)
was **never provided anywhere** — every "translated" screen rendered
English forever regardless of the picker. Fixed in `AppRoot`: the
selected language is now provided to the whole tree, so switching language
in Settings recomposes the entire interface instantly.

### i18n completion

- `t()` wired through every remaining screen: Chats, Models, ModelEditor,
  ModelDownload, Memory, PersonaEditor, Settings' theme dialog, and the
  MainActivity drawer (entries, "Online" dot, import/export notice).
- **`AppError` is key-based now** (`error.modelNotFound`, …): the key +
  args are resolved through `L10n` at DISPLAY time, so errors appear in
  the app language; `Validation` carries pre-translated strings.
- Every user-facing message in the ENGINE layer now goes through L10n:
  validator reasons, API config errors, streaming/HTTP failures, the
  LiteRT-LM lifecycle errors, web-search errors, repository validation
  (name lengths, empty inputs…), plus the demo engine's full repertoire.
- 117 new keys per language, shipped as a second wave `*_extra_*` table
  merged by `Translations` (base + extra), so future waves add files
  instead of editing one giant table.
- **Bundled-label maps** (`BundledLabels`): tones, suggested traits,
  built-in scenario titles/taglines/openings and the Game Maker's choice
  set map stored-English values → i18n keys; custom user text passes
  through untouched (never machine-translated).
- **`SeedLocalizer` + re-localization**: the 8 seeded companions'
  taglines/descriptions, the seeded sample-chat texts + choices, and the
  3 sample memories re-write themselves into the current language
  whenever it changes. A row counts as untouched only while it still
  equals a canonical seed value in ANY language — user edits win,
  always. New chats' scenario openings + game choices are localized at
  creation time.
- Vazirmatn tribute (Saber Rastikerdar, Persian original verbatim) on
  the About screen + license note in 5 languages.

### Bundled font — typography fully offline

- Vazirmatn v33.003 Regular + Bold (SIL OFL 1.1) now ship IN the APK:
  base64 copies in `fonts/`, decoded into `res/font/` by
  `scripts/fetch-fonts.sh` (SHA-256-verified) which is wired to `preBuild`
  — same pattern as the gradle-wrapper jar. The runtime download in
  `PersianFont` is gone entirely; `MainActivity` now actually passes
  `rtlLanguage` (it never did before — the font was dead-wired).
- The release pipeline stays text-only; the CI workflow materializes
  `fonts/*.b64` on the GitHub side (upstream + checksums) if absent.

### Theme readability (owner: "put very opaque bg, don't mess the design")

- Global scrim over theme artwork: 0.86/0.66/0.86 → **0.95/0.88/0.95**.
- GlassCard 0.9 → **0.96**; chat list rows 0.72 → **0.95**; chat composer
  0.7 → **0.96**; bubbles/chips 0.85–0.9 → **0.95**; TraitChip 0.85 → 0.95;
  chat ambience overlay 0.15 → 0.4; welcome hero gradient slightly deeper.
  Artwork still peeks through; labels never wash out on any theme.

### CI / delivery

- `.github/workflows/build.yml`: on every push to 5.3 — materialize fonts
  (committing `fonts/*.b64` if missing, so the repo becomes
  self-sufficient), `assembleDebug` + `assembleRelease`, sign release with
  a per-run upload key, publish both APKs to the rolling `latest-build`
  prerelease.
- v0.4.1 / versionCode 3; version strings updated in all 5 languages.
- Local release build signed with a stable keystore for the owner.

### Ops

- Sandbox SSH port 22 blocked → push via `ssh.github.com:443` (the
  documented KEX workaround); GitHub MCP push_files used for the first
  two commits before the SSH-over-443 path was re-verified.
- Two compile fixes during the i18n wave: the extra tables initially
  declared the wrong package (`domain.i18n` vs the sibling files' actual
  `domain` package), and `t()` can't run inside async callbacks — use
  `L10n.t` there (composables only in composable context).
