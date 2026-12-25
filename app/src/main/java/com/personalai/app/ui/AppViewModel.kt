package com.personalai.app.ui

import android.speech.tts.TextToSpeech
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalai.app.data.AppContainer
import com.personalai.app.data.AppSettings
import com.personalai.app.data.Seed
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.Chat
import com.personalai.app.domain.GemmaToolCall
import com.personalai.app.domain.L10n
import com.personalai.app.domain.MemoryItem
import com.personalai.app.domain.Message
import com.personalai.app.domain.MessageKind
import com.personalai.app.domain.MessageRole
import com.personalai.app.domain.ModelSource
import com.personalai.app.domain.Persona
import com.personalai.app.domain.PromptComposer
import com.personalai.app.domain.Scenario
import com.personalai.app.engine.EngineRouter
import com.personalai.app.engine.GenerateChunk
import com.personalai.app.engine.GenerateRequest
import com.personalai.app.engine.InferenceEngine
import com.personalai.app.engine.ModelFileValidator
import com.personalai.app.engine.Turn
import com.personalai.app.engine.WebSearchService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Per-chat live generation state. One entry per chat that is currently
 * generating (or queued): its own streaming text/image/choices, its own
 * engine label, and its own "generating" flag. Keyed by chat id in the
 * ViewModel, so opening another chat while a reply streams NEVER shows
 * that reply in the wrong window — the fix for the cross-chat leak.
 */
data class ChatStreamState(
    val generating: Boolean = false,
    val text: String? = null,
    val image: String? = null,
    val choices: List<String> = emptyList(),
    val engineStatus: String? = null,
    /** True while an on-device model is being loaded for THIS chat (drives
     *  the "loading model…" hint — kept as a flag, not label text, so it
     *  survives translation). */
    val onDevice: Boolean = false,
)

/**
 * The single ViewModel behind every screen. It owns the active chat, the
 * streaming generation lifecycle, CRUD passthroughs, and one-off events.
 *
 * Streaming contract (mirrors the engine layer): each chat's
 * [ChatStreamState.text] carries the CUMULATIVE text of the reply being
 * generated for that chat; on Done the full text is persisted as an
 * ASSISTANT message. Errors persist as ERROR messages with a Retry action
 * (see [retryLast]).
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val router: EngineRouter = container.engineRouter
    private val engine: InferenceEngine = router

    val settings: StateFlow<AppSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val personas: StateFlow<List<Persona>> = repo.observePersonas()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val scenarios: StateFlow<List<Scenario>> = repo.observeScenarios()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val models: StateFlow<List<AiModel>> = repo.observeModels()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val chats: StateFlow<List<Chat>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val memories: StateFlow<List<MemoryItem>> = repo.observeMemories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages

    /** Per-chat live generation state — see [ChatStreamState]. */
    private val _chatStreams = MutableStateFlow<Map<Long, ChatStreamState>>(emptyMap())
    val chatStreams: StateFlow<Map<Long, ChatStreamState>> = _chatStreams

    fun streamFor(chatId: Long): ChatStreamState =
        _chatStreams.value[chatId] ?: ChatStreamState()

    private fun updateStream(chatId: Long, transform: (ChatStreamState) -> ChatStreamState) {
        _chatStreams.value = _chatStreams.value +
            (chatId to transform(_chatStreams.value[chatId] ?: ChatStreamState()))
    }

    private fun removeStream(chatId: Long) {
        _chatStreams.value = _chatStreams.value - chatId
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    var activeChatId: Long? = null
        private set

    private var messagesJob: Job? = null
    private val generationJobs = mutableMapOf<Long, Job>()
    private val lastFailed = mutableMapOf<Long, String>()
    private var tts: TextToSpeech? = null

    /** Web-search context captured by the manual search action; attached to
     *  the NEXT message sent in that chat (then cleared). */
    private val pendingSearchContext = mutableMapOf<Long, String>()

    /** Serialises on-device (LiteRT-LM) inference across chats: one model,
     *  one native engine — concurrent conversations are queued, each chat's
     *  UI still streams its own reply. API engines run fully parallel. */
    private val localEngineBusy = kotlinx.coroutines.sync.Mutex()

    private val downloader = com.personalai.app.data.ModelDownloader(container.appContext)
    private val downloadJobs = mutableMapOf<String, Job>()

    data class DownloadUi(
        val modelId: String,
        val percent: Int,
        val downloaded: Long,
        val total: Long,
        val error: String? = null,
    )

    private val _downloads = MutableStateFlow<Map<String, DownloadUi>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadUi>> = _downloads

    private val _importProgress = MutableStateFlow<Int?>(null)
    val importProgress: StateFlow<Int?> = _importProgress

    init {
        viewModelScope.launch {
            seedIfEmpty()
            repo.seedScenariosIfEmpty()
            seedReady = true
            // Bundled content is seeded English-canonical; switch it to the
            // persisted language right away (no-op when already right).
            relocalizeSeedContent()
        }
        // Keep the non-composable resolver in sync (snackbars, engine labels)
        // so background messages follow the selected language too, and
        // re-localize the bundled seed content when the language changes.
        viewModelScope.launch {
            settings.collect {
                L10n.currentTag = it.languageTag
                if (seedReady) relocalizeSeedContent()
            }
        }
    }

    /** Set once the first-run seed has landed (guards the re-localizer). */
    private var seedReady = false

    /** Rewrites UNTOUCHED bundled content (the 8 seeded companions' taglines
     *  and descriptions, the seeded sample-chat messages and memories) into
     *  the current app language. A row counts as untouched while it still
     *  equals a canonical seed value in ANY language — anything the user
     *  edited is left exactly as they wrote it. */
    private suspend fun relocalizeSeedContent() {
        val tag = L10n.currentTag
        val current = repo.observePersonas().first()
        Seed.PERSONAS.forEach { seed ->
            val stored = current.firstOrNull { it.name == seed.name } ?: return@forEach
            val tagline = com.personalai.app.domain.i18n.SeedLocalizer
                .taglineFor(seed.name, stored.tagline, tag)
            val description = com.personalai.app.domain.i18n.SeedLocalizer
                .descriptionFor(seed.name, stored.description, tag)
            if (tagline != null || description != null) {
                repo.savePersona(
                    stored.copy(
                        tagline = tagline ?: stored.tagline,
                        description = description ?: stored.description,
                    )
                )
            }
        }
        // Seeded sample-chat messages (openings, the tech Q&A pair) and
        // their denormalized chat previews:
        repo.observeChats().first().forEach { chat ->
            repo.messagesFor(chat.id).forEach { message ->
                val localized = com.personalai.app.domain.i18n.SeedLocalizer
                    .messageFor(message.text, tag)
                val choices = if (message.choices.isEmpty()) message.choices
                else message.choices.map {
                    com.personalai.app.domain.i18n.SeedLocalizer.choiceFor(it, tag) ?: it
                }
                if ((localized != null && localized != message.text) || choices != message.choices) {
                    repo.updateMessage(
                        message.copy(text = localized ?: message.text, choices = choices)
                    )
                }
            }
        }
        // Seeded sample memories:
        repo.observeMemories().first().forEach { memory ->
            val localized = com.personalai.app.domain.i18n.SeedLocalizer
                .memoryFor(memory.text, tag)
            if (localized != null && localized != memory.text) {
                repo.updateMemory(memory.copy(text = localized))
            }
        }
    }

    fun notify(message: String) {
        _events.tryEmit(message)
    }

    /** Capability flags of the model linked to [persona] — drives which
     *  composer buttons are offered. */
    fun capabilitiesFor(persona: Persona): com.personalai.app.domain.ModelCapabilities {
        val model = models.value.firstOrNull { it.id == persona.modelId }
        return engine.capabilities(model)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsStore.update(transform) }
    }

    // --- Seeding -------------------------------------------------------------

    private suspend fun seedIfEmpty() {
        val hasAny = runCatching { repo.observePersonas().first().isNotEmpty() }.getOrDefault(false)
        if (hasAny) return
        val idsByName = mutableMapOf<String, Long>()
        Seed.PERSONAS.forEach { p ->
            repo.savePersona(p).valueOrNull()?.let { saved -> idsByName[saved.name] = saved.id }
        }
        Seed.MEMORIES.forEach { repo.addMemory(it) }
        Seed.sampleChats(idsByName).forEach { (chat, samples) ->
            val chatId = repo.createChat(
                Persona(id = chat.personaId, name = chat.title),
                title = chat.title,
            )
            val fresh = Chat(
                id = chatId, personaId = chat.personaId, title = chat.title,
                pinned = chat.pinned, favorite = chat.favorite,
            )
            repo.updateChat(fresh)
            samples.forEach { repo.addMessage(it.copy(chatId = chatId)) }
        }
    }

    // --- Chats & messages -----------------------------------------------------

    fun openChat(chatId: Long) {
        messagesJob?.cancel()
        activeChatId = chatId
        messagesJob = viewModelScope.launch {
            repo.observeMessages(chatId).collect { _messages.value = it }
        }
    }

    fun openChatForPersona(persona: Persona, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val chatId = repo.openChatFor(persona)
            maybeAddOpening(persona, chatId, isNew = true)
            onReady(chatId)
        }
    }

    fun newChatForPersona(persona: Persona, onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val chatId = repo.createChat(persona)
            maybeAddOpening(persona, chatId, isNew = true)
            onReady(chatId)
        }
    }

    /** Scenario opening line (companion/story/game) as the first message,
     *  plus a one-time demo-engine notice for brand-new chats. Openings and
     *  the game choices follow the app language (i18n keys); the scenario's
     *  stored English opening stays as the fallback for custom scenarios. */
    private suspend fun maybeAddOpening(persona: Persona, chatId: Long, isNew: Boolean) {
        val existing = repo.lastMessage(chatId)
        if (existing == null) {
            val opening = persona.greeting
                ?: com.personalai.app.domain.i18n.BundledLabels
                    .SCENARIO_OPENING_KEYS[persona.scenarioId]
                    ?.let { L10n.t(it) }
                ?: Scenario.byId(persona.scenarioId).openingLine
            if (opening != null) {
                val choices = if (persona.scenarioId == Scenario.GAME_MAKER_ID) {
                    com.personalai.app.domain.i18n.BundledLabels.GAME_CHOICE_KEYS.map { L10n.t(it) }
                } else {
                    emptyList()
                }
                repo.addMessage(
                    Message(chatId = chatId, role = MessageRole.ASSISTANT, text = opening, choices = choices)
                )
            }
        }
        if (isNew && persona.modelId == null) {
            val messages = repo.messagesFor(chatId)
            val alreadyNoticed = messages.any { it.kind == MessageKind.NOTICE }
            if (!alreadyNoticed) {
                repo.addMessage(
                    Message(
                        chatId = chatId,
                        role = MessageRole.SYSTEM_NOTICE,
                        kind = MessageKind.NOTICE,
                        text = L10n.t("chat.demoNotice")
                    )
                )
            }
        }
    }

    fun sendMessage(chatId: Long, text: String, imagePaths: List<String> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        // Block only double-sends within the SAME chat. A different chat may
        // start (or queue) its own generation — per-chat state keeps them apart.
        if (streamFor(chatId).generating) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            // Vision attachments move into permanent per-chat storage so they
            // stay visible in the history (and are cleaned up on chat delete).
            val stored = imagePaths.map { persistImage(chatId, it) }
            repo.addMessage(
                Message(
                    chatId = chatId,
                    role = MessageRole.USER,
                    text = trimmed,
                    kind = if (stored.isNotEmpty()) MessageKind.IMAGE else MessageKind.NORMAL,
                    imageAsset = stored.firstOrNull(),
                )
            )
            generateReply(chatId, persona, trimmed, imagePaths = imagePaths, searchContext = pendingSearchContext.remove(chatId))
        }
    }

    /** Manual web search: runs the query, shows the results as a card in the
     *  chat and remembers them as context for the next message. */
    fun runWebSearch(chatId: Long, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || streamFor(chatId).generating) return
        updateStream(chatId) { it.copy(generating = true) }
        viewModelScope.launch {
            val results = WebSearchService.search(trimmed)
            removeStream(chatId)
            when (results) {
                is AppResult.Ok -> {
                    if (results.value.isEmpty()) {
                        notify(L10n.t("search.noResults"))
                    } else {
                        repo.addMessage(
                            Message(
                                chatId = chatId, role = MessageRole.ASSISTANT,
                                kind = MessageKind.WEB_RESULT,
                                text = WebSearchService.displayMarkdown(trimmed, results.value),
                            )
                        )
                        pendingSearchContext[chatId] =
                            WebSearchService.contextPayload(trimmed, results.value)
                        notify(L10n.t("search.resultsReady", results.value.size))
                    }
                }
                is AppResult.Err -> notify(L10n.t("search.failed", results.error.userMessage))
            }
        }
    }

    /** Copies a picked image (cache URI path) into filesDir/images and returns
     *  the persistent path; falls back to the original path on failure. */
    private suspend fun persistImage(chatId: Long, sourcePath: String): String =
        withContext(Dispatchers.IO) {
            val source = java.io.File(sourcePath)
            if (!source.exists()) return@withContext sourcePath
            val dir = java.io.File(container.appContext.filesDir, "images").apply { mkdirs() }
            val dest = java.io.File(dir, "chat_${chatId}_${System.currentTimeMillis()}.jpg")
            val ok = runCatching { source.copyTo(dest, overwrite = true) }.isSuccess
            if (ok) dest.absolutePath else sourcePath
        }

    fun chooseOption(chatId: Long, choice: String) = sendMessage(chatId, choice)

    /** Stops the reply streaming in [chatId] (other chats are untouched). */
    fun stopGeneration(chatId: Long) {
        generationJobs[chatId]?.cancel()
    }

    /** Removes ERROR bubbles and regenerates using the same user turn. */
    fun retryLast(chatId: Long) {
        val userText = lastFailed[chatId] ?: return
        viewModelScope.launch {
            repo.messagesFor(chatId)
                .filter { it.kind == MessageKind.ERROR }
                .forEach { repo.deleteMessage(it) }
            val persona = currentPersona(chatId) ?: return@launch
            generateReply(chatId, persona, userText, isRetry = true)
        }
    }

    fun requestImageGeneration(chatId: Long, prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || streamFor(chatId).generating) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            val model = models.value.firstOrNull { it.id == persona.modelId }
            repo.addMessage(
                Message(
                    chatId = chatId, role = MessageRole.USER,
                    text = L10n.t("chat.generateImageMsg", trimmed),
                )
            )
            updateStream(chatId) { it.copy(generating = true) }
            when (val result = router.generateImage(model, trimmed)) {
                is AppResult.Ok -> {
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            text = "\"$trimmed\"" + if (model == null) L10n.t("chat.demoImageSuffix") else "",
                            kind = MessageKind.IMAGE, imageAsset = result.value,
                        )
                    )
                }
                is AppResult.Err -> {
                    lastFailed[chatId] = trimmed
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            kind = MessageKind.ERROR, text = result.error.userMessage,
                        )
                    )
                }
            }
            removeStream(chatId)
        }
    }

    private suspend fun currentPersona(chatId: Long): Persona? {
        val chat = repo.chat(chatId) ?: return null
        return repo.persona(chat.personaId)
    }

    private fun generateReply(
        chatId: Long,
        persona: Persona,
        userText: String,
        isRetry: Boolean = false,
        imagePaths: List<String> = emptyList(),
        searchContext: String? = null,
    ) {
        generationJobs[chatId]?.cancel()
        updateStream(chatId) { it.copy(generating = true, text = "", image = null, choices = emptyList()) }
        generationJobs[chatId] = viewModelScope.launch {
            var errorShown = false
            try {
                val model = models.value.firstOrNull { it.id == persona.modelId }
                updateStream(chatId) {
                    it.copy(
                        engineStatus = router.labelFor(model),
                        onDevice = model?.source == ModelSource.LOCAL,
                    )
                }
                val memoryTexts = if (settings.value.memoryEnabled) {
                    memories.value
                        .filter { it.personaId == null || it.personaId == persona.id }
                        .map { it.text }
                } else {
                    emptyList()
                }
                val systemPrompt = PromptComposer.compose(
                    globalPrompt = settings.value.globalSystemPrompt,
                    scenario = repo.scenario(persona.scenarioId) ?: Scenario.byId(persona.scenarioId),
                    persona = persona,
                    memories = memoryTexts,
                    appLanguageTag = settings.value.languageTag,
                )
                val history = repo.historyTurns(chatId).takeLast(
                    (model?.historyTurns ?: 12) * 2
                )
                var finalText = ""
                var finalImage: String? = null
                var finalChoices: List<String> = emptyList()

                // Gemma tool-calling: after a reply that contains a
                // web_search tool call, run the search, show the results and
                // let the model continue from them (one follow-up round).
                var currentInput = userText
                var currentContext = searchContext
                var rounds = 0
                while (true) {
                    finalText = ""
                    finalImage = null
                    finalChoices = emptyList()

                    // The engine emits a cold Flow; collect it inside the lock for
                    // on-device models so the native engine serves ONE conversation
                    // at a time (LiteRT-LM does not tolerate concurrency). Other
                    // chats' requests queue here and stream when the lock frees —
                    // while each chat's UI already shows its own "thinking" state.
                    val isLocal = model == null || model.source == ModelSource.LOCAL
                    val request = GenerateRequest(
                        model = model,
                        systemPrompt = systemPrompt,
                        history = history,
                        userText = currentInput,
                        scenarioId = persona.scenarioId,
                        imagePaths = imagePaths,
                        searchContext = currentContext,
                    )
                    suspend fun runGeneration() {
                        engine.generate(request).collect { chunk ->
                            when (chunk) {
                                is GenerateChunk.Text -> {
                                    finalText = chunk.text
                                    updateStream(chatId) { it.copy(text = chunk.text) }
                                }
                                is GenerateChunk.Image -> {
                                    finalImage = chunk.assetOrPath
                                    updateStream(chatId) { it.copy(image = chunk.assetOrPath) }
                                }
                                is GenerateChunk.Choices -> {
                                    finalChoices = chunk.choices
                                    updateStream(chatId) { it.copy(choices = chunk.choices) }
                                }
                                is GenerateChunk.Error -> {
                                    errorShown = true
                                    lastFailed[chatId] = userText
                                    repo.addMessage(
                                        Message(
                                            chatId = chatId, role = MessageRole.ASSISTANT,
                                            kind = MessageKind.ERROR, text = chunk.message,
                                        )
                                    )
                                }
                                GenerateChunk.Done -> Unit
                            }
                        }
                    }
                    if (isLocal) localEngineBusy.withLock { runGeneration() }
                    else runGeneration()

                    if (errorShown) break

                    val toolCall = GemmaToolCall.parse(finalText)
                    if (toolCall != null && rounds == 0) {
                        val query = toolCall.args["query"].orEmpty()
                        // Persist the model's visible reply with tokens stripped.
                        val sanitized = GemmaToolCall.strip(finalText).trim()
                        if (sanitized.isNotBlank()) {
                            repo.addMessage(
                                Message(chatId = chatId, role = MessageRole.ASSISTANT, text = sanitized)
                            )
                        }
                        repo.addMessage(
                            Message(
                                chatId = chatId, role = MessageRole.SYSTEM_NOTICE,
                                kind = MessageKind.NOTICE,
                                text = L10n.t("search.toolNotice", query),
                            )
                        )
                        val results = WebSearchService.search(query)
                        if (results is AppResult.Ok && results.value.isNotEmpty()) {
                            repo.addMessage(
                                Message(
                                    chatId = chatId, role = MessageRole.ASSISTANT,
                                    kind = MessageKind.WEB_RESULT,
                                    text = WebSearchService.displayMarkdown(query, results.value),
                                )
                            )
                            currentContext = WebSearchService.contextPayload(query, results.value)
                        } else {
                            repo.addMessage(
                                Message(
                                    chatId = chatId, role = MessageRole.SYSTEM_NOTICE,
                                    kind = MessageKind.NOTICE,
                                    text = L10n.t("search.toolNoResults"),
                                )
                            )
                            currentContext = null
                        }
                        currentInput = L10n.t("search.toolFollowUp")
                        rounds++
                        continue
                    }
                    break
                }

                if (!errorShown) {
                    val text = finalText.ifBlank { streamFor(chatId).text.orEmpty() }
                    if (text.isNotBlank() || finalImage != null) {
                        repo.addMessage(
                            Message(
                                chatId = chatId, role = MessageRole.ASSISTANT,
                                text = text,
                                kind = if (finalImage != null) MessageKind.IMAGE else MessageKind.NORMAL,
                                imageAsset = finalImage,
                                choices = finalChoices,
                            )
                        )
                    } else if (!isRetry) {
                        lastFailed[chatId] = userText
                        repo.addMessage(
                            Message(
                                chatId = chatId, role = MessageRole.ASSISTANT,
                                kind = MessageKind.ERROR,
                                text = L10n.t("chat.emptyReply"),
                            )
                        )
                    }
                    lastFailed.remove(chatId)
                    playReplyFeedback()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Stop button: persist whatever streamed so far (for THIS chat).
                val partial = streamFor(chatId).text.orEmpty()
                if (partial.isNotBlank()) {
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            text = partial, kind = MessageKind.NORMAL,
                        )
                    )
                }
            } catch (e: Exception) {
                lastFailed[chatId] = userText
                repo.addMessage(
                    Message(
                        chatId = chatId, role = MessageRole.ASSISTANT,
                        kind = MessageKind.ERROR,
                        text = L10n.t("chat.unexpectedError", e.message ?: e.javaClass.simpleName),
                    )
                )
            } finally {
                generationJobs.remove(chatId)
                removeStream(chatId)
            }
        }
    }

    // --- Real models: catalog download + SAF import ----------------------------

    fun isCatalogDownloaded(model: com.personalai.app.engine.CatalogModel): Boolean =
        downloader.isDownloaded(model.file)

    fun startDownload(model: com.personalai.app.engine.CatalogModel, onReady: (() -> Unit)? = null) {
        if (downloadJobs[model.id]?.isActive == true) return
        downloadJobs[model.id] = viewModelScope.launch {
            val dest = downloader.fileFor(model.file)
            _downloads.value = _downloads.value + (model.id to DownloadUi(model.id, 0, 0, model.sizeBytes))
            try {
                downloader.download(model.url, dest) { pct, d, t ->
                    _downloads.value = _downloads.value +
                        (model.id to DownloadUi(model.id, pct, d, t))
                }
                val alreadyRegistered = models.value.any { it.localPath == dest.absolutePath }
                if (!alreadyRegistered) {
                    repo.saveModel(
                        AiModel(
                            name = model.name,
                            source = ModelSource.LOCAL,
                            localPath = dest.absolutePath,
                            contextSize = model.contextSize,
                            temperature = model.temperature,
                            topK = model.topK,
                            historyTurns = model.historyTurns,
                            gpuLayers = model.backend, // CPU files garbage on GPU
                            capabilities = model.capabilities,
                        )
                    )
                }
                _downloads.value = _downloads.value +
                    (model.id to DownloadUi(model.id, 100, model.sizeBytes, model.sizeBytes))
                notify(L10n.t("notify.modelReady", model.name))
                onReady?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Stop: keep the .tmp partial; state keeps last percent for Resume.
                _downloads.value = _downloads.value + (
                    model.id to (_downloads.value[model.id]?.copy(error = L10n.t("notify.paused")) 
                        ?: DownloadUi(model.id, 0, 0, model.sizeBytes, L10n.t("notify.paused")))
                    )
            } catch (e: Exception) {
                _downloads.value = _downloads.value + (
                    model.id to DownloadUi(model.id, _downloads.value[model.id]?.percent ?: 0, 0, model.sizeBytes, e.message ?: L10n.t("notify.downloadFailed"))
                    )
            }
        }
    }

    fun cancelDownload(modelId: String) {
        downloadJobs[modelId]?.cancel()
    }

    /** Copies a SAF-picked model into app storage (the native engine can't
     *  open content:// URIs) and returns the absolute path via [onDone]. */
    fun importModelFromUri(uri: android.net.Uri, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val path = downloader.importFromUri(uri) { pct -> _importProgress.value = pct }
            _importProgress.value = null
            if (path == null) {
                notify(L10n.t("notify.importFailed"))
            } else {
                notify(L10n.t("notify.imported"))
            }
            onDone(path)
        }
    }

    // --- Persona / model / memory CRUD -----------------------------------------

    fun savePersona(persona: Persona, onDone: (AppResult<Persona>) -> Unit) {
        viewModelScope.launch {
            val result = repo.savePersona(persona)
            if (result is AppResult.Err) notify(result.error.userMessage)
            onDone(result)
        }
    }

    // --- Scenario CRUD (Scenario Maker + persona editor) -----------------------

    fun saveScenario(scenario: Scenario, onDone: (AppResult<Scenario>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repo.saveScenario(scenario)
            if (result is AppResult.Err) notify(result.error.userMessage)
            onDone(result)
        }
    }

    fun deleteScenario(id: String) {
        viewModelScope.launch {
            when (val result = repo.deleteScenario(id)) {
                is AppResult.Ok -> notify(L10n.t("scenarioMaker.deleted"))
                is AppResult.Err -> notify(result.error.userMessage)
            }
        }
    }

    /** Preview of the exact prompt injected into the model for [persona] —
     *  shown in the AI Profile so prompts are never a black box. */
    suspend fun effectivePromptPreview(persona: Persona): String {
        val memoryTexts = if (settings.value.memoryEnabled) {
            memories.value
                .filter { it.personaId == null || it.personaId == persona.id }
                .map { it.text }
        } else emptyList()
        return PromptComposer.compose(
            globalPrompt = settings.value.globalSystemPrompt,
            scenario = repo.scenario(persona.scenarioId) ?: Scenario.byId(persona.scenarioId),
            persona = persona,
            memories = memoryTexts,
            appLanguageTag = settings.value.languageTag,
        )
    }

    fun deletePersona(persona: Persona) {
        viewModelScope.launch {
            when (val result = repo.deletePersona(persona)) {
                is AppResult.Ok -> notify(L10n.t("notify.personaDeleted", persona.name))
                is AppResult.Err -> notify(result.error.userMessage)
            }
        }
    }

    fun saveModel(model: AiModel, onDone: (AppResult<AiModel>) -> Unit) {
        viewModelScope.launch {
            val result = repo.saveModel(model)
            if (result is AppResult.Err) notify(result.error.userMessage)
            onDone(result)
        }
    }

    fun deleteModel(model: AiModel, deleteFile: Boolean = false) {
        viewModelScope.launch {
            when (val result = repo.deleteModel(model)) {
                is AppResult.Ok -> {
                    if (deleteFile) {
                        model.localPath?.let { path ->
                            runCatching { java.io.File(path).delete() }
                        }
                        notify(L10n.t("notify.modelDeletedWithFile", model.name))
                    } else {
                        notify(L10n.t("notify.modelDeleted", model.name))
                    }
                }
                is AppResult.Err -> notify(result.error.userMessage)
            }
        }
    }

    /** Test Model: for local models performs a REAL engine load (seconds);
     *  for API models validates the configuration. Never fakes success. */
    fun testModel(model: AiModel, onDone: (AppResult<Unit>) -> Unit) {
        viewModelScope.launch {
            val result: AppResult<Unit> = when (model.source) {
                ModelSource.LOCAL -> {
                    val path = model.localPath.orEmpty()
                    when (val validation = ModelFileValidator.validate(path)) {
                        is AppResult.Err -> validation
                        is AppResult.Ok -> withContext(Dispatchers.IO) { router.load(model) }
                    }
                }
                else -> {
                    when {
                        model.baseUrl.isNullOrBlank() ->
                            AppResult.Err(com.personalai.app.domain.AppError.Validation(L10n.t("notify.baseUrlRequired")))
                        model.remoteModelName.isNullOrBlank() ->
                            AppResult.Err(com.personalai.app.domain.AppError.Validation(L10n.t("notify.modelNameRequired")))
                        model.source != ModelSource.OPENAI_COMPATIBLE && model.apiKey.isNullOrBlank() ->
                            AppResult.Err(com.personalai.app.domain.AppError.Validation(L10n.t("notify.apiKeyRequired")))
                        else -> AppResult.Ok(Unit)
                    }
                }
            }
            if (result is AppResult.Ok) {
                notify(
                    if (model.source == ModelSource.LOCAL) {
                        L10n.t("notify.modelLoaded") + (router.activeBackend()?.let { " · $it" } ?: "")
                    } else {
                        L10n.t("notify.configValid")
                    }
                )
            } else {
                notify((result as AppResult.Err).error.userMessage)
            }
            onDone(result)
        }
    }

    fun unloadModels() {
        viewModelScope.launch { router.unload() }
    }

    fun loadedModelName(): String? = router.loadedModelName()

    /** Live engine label for a persona's linked model (recomposes with state). */
    fun engineLabelFor(persona: Persona?): String {
        val model = models.value.firstOrNull { it.id == persona?.modelId }
        return router.labelFor(model)
    }

    /** True when the linked engine can answer right now: demo always can;
     *  local models must be loaded; API models need base URL + name. */
    fun isEngineReady(persona: Persona?): Boolean {
        val model = models.value.firstOrNull { it.id == persona?.modelId } ?: return true
        return when (model.source) {
            ModelSource.LOCAL -> model.localPath.isNullOrBlank() ||
                router.loadedModelName() == model.name
            else -> !model.baseUrl.isNullOrBlank() && !model.remoteModelName.isNullOrBlank()
        }
    }

    fun activeBackend(): String? = router.activeBackend()

    fun addMemory(memory: MemoryItem) {
        viewModelScope.launch {
            when (val result = repo.addMemory(memory)) {
                is AppResult.Ok -> notify(L10n.t("notify.memorySaved"))
                is AppResult.Err -> notify(result.error.userMessage)
            }
        }
    }

    fun deleteMemory(memory: MemoryItem) {
        viewModelScope.launch { repo.deleteMemory(memory) }
    }

    fun resetMemories(personaId: Long? = null) {
        viewModelScope.launch {
            repo.resetMemories(personaId)
            notify(L10n.t("notify.memoriesReset"))
        }
    }

    fun toggleChatPinned(chat: Chat) {
        viewModelScope.launch { repo.updateChat(chat.copy(pinned = !chat.pinned)) }
    }

    fun toggleChatFavorite(chat: Chat) {
        viewModelScope.launch { repo.updateChat(chat.copy(favorite = !chat.favorite)) }
    }

    fun deleteChat(chatId: Long) {
        viewModelScope.launch {
            repo.deleteChat(chatId)
            // Remove this chat's persisted attachment images (chat_<id>_*).
            withContext(Dispatchers.IO) {
                val dir = java.io.File(container.appContext.filesDir, "images")
                dir.listFiles()?.filter { it.name.startsWith("chat_${chatId}_") }?.forEach {
                    runCatching { it.delete() }
                }
            }
            if (activeChatId == chatId) {
                activeChatId = null
                _messages.value = emptyList()
            }
        }
    }

    /** Builds a readable transcript of a chat (for export/copy). */
    suspend fun exportTranscript(chatId: Long): String? {
        val chat = repo.chat(chatId) ?: return null
        val persona = repo.persona(chat.personaId)
        val msgs = repo.messagesFor(chatId)
        return buildString {
            appendLine(L10n.t("export.header", persona?.name ?: chat.title))
            appendLine(L10n.t("export.exportedAt", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())))
            appendLine("=".repeat(40))
            msgs.forEach { m ->
                val who = when (m.role) {
                    MessageRole.USER -> L10n.t("export.you")
                    MessageRole.ASSISTANT -> persona?.name ?: L10n.t("export.ai")
                    else -> L10n.t("export.notice")
                }
                appendLine()
                appendLine("[$who] ${com.personalai.app.util.formatMessageTime(m.createdAt)}")
                appendLine(m.text)
                if (m.choices.isNotEmpty()) appendLine("> " + m.choices.joinToString(" | "))
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllData()
            notify(L10n.t("notify.allCleared"))
        }
    }

    // --- Voice (platform TTS; the model only decides when to speak) -------------

    fun speak(text: String) {
        if (tts == null) {
            tts = TextToSpeech(container.appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    // Speak in the language the user selected in Settings (a
                    // best-effort match — TTS falls back to its default).
                    val locale = runCatching {
                        java.util.Locale.forLanguageTag(settings.value.languageTag)
                    }.getOrDefault(Locale.getDefault())
                    val result = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                    if (result == TextToSpeech.LANG_MISSING_DATA ||
                        result == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts?.language = Locale.getDefault()
                    }
                }
            }
        }
        tts?.stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply-${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    /** Sound/vibration on reply — wired to the Settings toggles. */
    private fun playReplyFeedback() {
        val s = settings.value
        if (s.soundEnabled) {
            runCatching {
                val tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 70)
                tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tg.release() }, 300)
            }
        }
        if (s.vibrationEnabled) {
            runCatching {
                val v = container.appContext.getSystemService(android.content.Context.VIBRATOR_SERVICE)
                    as android.os.Vibrator
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(
                        android.os.VibrationEffect.createOneShot(
                            60, android.os.VibrationEffect.DEFAULT_AMPLITUDE,
                        )
                    )
                } else {
                    @Suppress("DEPRECATION") v.vibrate(60)
                }
            }
        }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AppViewModel(container) as T
            }
    }
}
