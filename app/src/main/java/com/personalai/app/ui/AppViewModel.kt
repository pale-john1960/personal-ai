package com.personalai.app.ui

import android.speech.tts.TextToSpeech
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalai.app.R
import com.personalai.app.data.AppContainer
import com.personalai.app.data.AppSettings
import com.personalai.app.data.AttachmentStore
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.Chat
import com.personalai.app.domain.ErrorKind
import com.personalai.app.domain.GameChoiceParser
import com.personalai.app.domain.Markdown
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
import com.personalai.app.engine.WebSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The single ViewModel behind every screen. It owns the active chat, the
 * streaming generation lifecycle, CRUD passthroughs, and one-off events.
 *
 * Streaming contract (mirrors the engine layer): every generation is tracked
 * **per chat** in [generations]. `text` carries the CUMULATIVE reply; on Done
 * the full text is persisted as an ASSISTANT message **into the chat that
 * asked for it**. Switching chats while a reply streams never leaks text into
 * the other conversation — the old global state was exactly that bug.
 *
 * The on-device engine is shared, so concurrent requests are serialised with
 * a mutex: a second chat shows "waiting" until the first reply finishes.
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val router: EngineRouter = container.engineRouter
    private val engine: InferenceEngine = router
    private val attachments: AttachmentStore = container.attachments

    val settings: StateFlow<AppSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** Flips once the persisted settings have actually been read. Until then
     *  [settings] still holds the defaults, so anything that must not react
     *  to a default-then-real flip (the nav start destination) waits for this. */
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded

    val personas: StateFlow<List<Persona>> = repo.observePersonas()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val models: StateFlow<List<AiModel>> = repo.observeModels()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val chats: StateFlow<List<Chat>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val memories: StateFlow<List<MemoryItem>> = repo.observeMemories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Built-in scenarios plus the user's Scenario Maker entries. */
    val scenarios: StateFlow<List<Scenario>> = repo.observeScenarios()
        .map { custom -> Scenario.ALL + custom }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Scenario.ALL)

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages

    /** Live reply state per chat. Key = chat id. */
    data class Generation(
        val text: String = "",
        val image: String? = null,
        val choices: List<String> = emptyList(),
        /** True while waiting for the shared engine to become free. */
        val queued: Boolean = false,
    )

    private val _generations = MutableStateFlow<Map<Long, Generation>>(emptyMap())
    val generations: StateFlow<Map<Long, Generation>> = _generations

    /** Back-compat: is anything generating anywhere? */
    val generating: StateFlow<Boolean> = _generations
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _engineStatus = MutableStateFlow("")
    val engineStatus: StateFlow<String> = _engineStatus

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    var activeChatId: Long? = null
        private set

    private var messagesJob: Job? = null
    private val generationJobs = mutableMapOf<Long, Job>()
    private val lastFailed = mutableMapOf<Long, String>()
    private var tts: TextToSpeech? = null

    /** One on-device engine instance ⇒ one generation at a time. Requests
     *  from other chats queue here and show a "waiting" bubble. */
    private val engineMutex = Mutex()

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
        viewModelScope.launch { seedIfEmpty() }
        viewModelScope.launch {
            // First real read of the persisted settings.
            container.settingsStore.settings.first()
            _settingsLoaded.value = true
        }
        viewModelScope.launch {
            // Housekeeping: drop attachment folders of chats that no longer exist.
            val ids = chats.value.map { it.id }.toSet()
            attachments.deleteOrphans(ids)
        }
        _engineStatus.value = str(R.string.engine_demo)
    }

    // --- Localized strings ---------------------------------------------------

    private var cachedLanguageTag: String? = null
    private var cachedContext: android.content.Context? = null

    private fun localized(): android.content.Context {
        val tag = settings.value.languageTag
        if (cachedLanguageTag != tag || cachedContext == null) {
            cachedLanguageTag = tag
            cachedContext = Localization.localizedContext(
                container.appContext,
                AppLanguage.byTag(tag),
            )
        }
        return cachedContext!!
    }

    private fun str(@StringRes id: Int, vararg args: Any): String =
        localized().getString(id, *args)

    fun notify(message: String) {
        _events.tryEmit(message)
    }

    fun notify(@StringRes id: Int, vararg args: Any) {
        _events.tryEmit(str(id, *args))
    }

    /** Capability flags of the model linked to [persona] — drives which
     *  composer buttons are offered. API models can use web search because
     *  the app performs the search itself. */
    fun capabilitiesFor(persona: Persona): com.personalai.app.domain.ModelCapabilities {
        val model = models.value.firstOrNull { it.id == persona.modelId }
        val caps = engine.capabilities(model)
        return if (model != null && model.source != ModelSource.LOCAL) {
            caps.copy(webAccess = caps.webAccess || true)
        } else {
            caps
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsStore.update(transform) }
    }

    // --- Seeding -------------------------------------------------------------

    private suspend fun seedIfEmpty() {
        val hasAny = runCatching { repo.observePersonas().first().isNotEmpty() }.getOrDefault(false)
        if (hasAny) return
        val idsByName = mutableMapOf<String, Long>()
        com.personalai.app.data.Seed.PERSONAS.forEach { p ->
            repo.savePersona(p).valueOrNull()?.let { saved -> idsByName[saved.name] = saved.id }
        }
        com.personalai.app.data.Seed.MEMORIES.forEach { repo.addMemory(it) }
        com.personalai.app.data.Seed.sampleChats(idsByName).forEach { (chat, samples) ->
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
     *  plus a one-time demo-engine notice for brand-new chats. */
    private suspend fun maybeAddOpening(persona: Persona, chatId: Long, isNew: Boolean) {
        val existing = repo.lastMessage(chatId)
        if (existing == null) {
            val opening = persona.greeting ?: scenarioFor(persona).openingLine
            if (opening != null) {
                val choices = if (persona.scenarioId == Scenario.GAME_MAKER_ID) {
                    listOf(
                        str(R.string.game_choice_key),
                        str(R.string.game_choice_call),
                        str(R.string.game_choice_rail),
                    )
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
                        text = str(R.string.notice_demo_engine),
                    )
                )
            }
        }
    }

    fun sendMessage(
        chatId: Long,
        text: String,
        imagePaths: List<String> = emptyList(),
        useSearch: Boolean = false,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (_generations.value.containsKey(chatId)) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            repo.addMessage(
                Message(
                    chatId = chatId,
                    role = MessageRole.USER,
                    text = trimmed,
                    imagePaths = imagePaths,
                )
            )
            generateReply(chatId, persona, trimmed, imagePaths = imagePaths, useSearch = useSearch)
        }
    }

    fun chooseOption(chatId: Long, choice: String) = sendMessage(chatId, choice)

    /** Stops the reply in one chat without touching other chats. */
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

    fun isGenerating(chatId: Long): Boolean = _generations.value.containsKey(chatId)

    fun generationFor(chatId: Long): Generation? = _generations.value[chatId]

    fun importAttachment(uri: android.net.Uri, chatId: Long, onDone: (String?) -> Unit) {
        viewModelScope.launch { onDone(attachments.import(uri, chatId)) }
    }

    fun requestImageGeneration(chatId: Long, prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            val model = models.value.firstOrNull { it.id == persona.modelId }
            repo.addMessage(
                Message(
                    chatId = chatId, role = MessageRole.USER,
                    text = str(R.string.chat_image_request, trimmed),
                )
            )
            _generations.value = _generations.value + (chatId to Generation())
            when (val result = router.generateImage(model, trimmed)) {
                is AppResult.Ok -> {
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            text = "\"$trimmed\"" + if (model == null) " · demo placeholder" else "",
                            kind = MessageKind.IMAGE, imageAsset = result.value,
                        )
                    )
                }
                is AppResult.Err -> {
                    lastFailed[chatId] = trimmed
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            kind = MessageKind.ERROR, text = localizedError(result.error),
                        )
                    )
                }
            }
            _generations.value = _generations.value - chatId
        }
    }

    private suspend fun currentPersona(chatId: Long): Persona? {
        val chat = repo.chat(chatId) ?: return null
        return repo.persona(chat.personaId)
    }

    fun scenarioFor(persona: Persona): Scenario =
        scenarios.value.firstOrNull { it.id == persona.scenarioId }
            ?: Scenario.byId(Scenario.GENERAL_ID)

    /** The scenario prompt this companion actually receives. */
    fun effectiveScenarioPrompt(persona: Persona): String =
        persona.scenarioPromptOverride?.takeIf { it.isNotBlank() }
            ?: scenarioFor(persona).framingPrompt

    /** The whole prompt the model sees, for the "scenario prompt" viewer. */
    fun promptPreview(persona: Persona): String =
        PromptComposer.preview(
            globalPrompt = settings.value.globalSystemPrompt,
            scenario = scenarioFor(persona),
            persona = persona,
            appLanguageTag = settings.value.languageTag,
        )

    fun updateScenarioPrompt(personaId: Long, prompt: String?) {
        viewModelScope.launch {
            val persona = repo.persona(personaId) ?: return@launch
            repo.savePersona(
                persona.copy(scenarioPromptOverride = prompt?.trim()?.takeIf { it.isNotBlank() })
            )
            notify(R.string.persona_scenario_prompt_saved)
        }
    }

    fun saveScenario(scenario: Scenario, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (val result = repo.saveScenario(scenario)) {
                is AppResult.Ok -> {
                    notify(R.string.notice_scenario_saved)
                    onDone(true)
                }
                is AppResult.Err -> {
                    notify(localizedError(result.error))
                    onDone(false)
                }
            }
        }
    }

    fun deleteScenario(id: String) {
        viewModelScope.launch {
            repo.deleteScenario(id)
            notify(R.string.notice_scenario_deleted)
        }
    }

    // --- Generation ---------------------------------------------------------

    private fun generateReply(
        chatId: Long,
        persona: Persona,
        userText: String,
        isRetry: Boolean = false,
        imagePaths: List<String> = emptyList(),
        useSearch: Boolean = false,
    ) {
        generationJobs[chatId]?.cancel()
        _generations.value = _generations.value + (chatId to Generation(queued = true))
        val job = viewModelScope.launch {
            var errorShown = false
            try {
                val model = models.value.firstOrNull { it.id == persona.modelId }
                _engineStatus.value = engineLabelForModel(model)

                // Optional web grounding: only when the user asked for it and
                // the linked model can use it. Failures degrade silently.
                var searchContext: String? = null
                val canSearch = model?.capabilities?.webAccess == true ||
                    (model != null && model.source != ModelSource.LOCAL)
                if (useSearch && settings.value.webSearchEnabled && canSearch) {
                    val results = WebSearch.search(userText)
                    if (results.isEmpty()) {
                        notify(R.string.chat_notice_no_results)
                    } else {
                        searchContext = WebSearch.format(results)
                        repo.addMessage(
                            Message(
                                chatId = chatId,
                                role = MessageRole.SYSTEM_NOTICE,
                                kind = MessageKind.NOTICE,
                                text = str(R.string.search_results_header) + ": " +
                                    results.joinToString(" · ") {
                                        runCatching { java.net.URI(it.url).host ?: it.url }
                                            .getOrDefault(it.url)
                                    },
                            )
                        )
                    }
                } else if (useSearch) {
                    notify(R.string.chat_notice_search_unavailable)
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
                    scenario = scenarioFor(persona),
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

                // The on-device engine cannot run two conversations at once:
                // queue here, then flip the bubble from "waiting" to live.
                engineMutex.withLock {
                    _generations.value = _generations.value +
                        (chatId to Generation(queued = false))
                    engine.generate(
                        GenerateRequest(
                            model = model,
                            systemPrompt = systemPrompt,
                            history = history,
                            userText = userText,
                            scenarioId = persona.scenarioId,
                            imagePaths = imagePaths,
                            searchContext = searchContext,
                        )
                    ).collect { chunk ->
                        when (chunk) {
                            is GenerateChunk.Text -> {
                                finalText = chunk.text
                                _generations.value = _generations.value +
                                    (chatId to Generation(text = chunk.text))
                            }
                            is GenerateChunk.Image -> {
                                finalImage = chunk.assetOrPath
                                _generations.value = _generations.value +
                                    (chatId to Generation(text = finalText, image = finalImage))
                            }
                            is GenerateChunk.Choices -> {
                                finalChoices = chunk.choices
                                _generations.value = _generations.value +
                                    (chatId to Generation(text = finalText, choices = chunk.choices))
                            }
                            is GenerateChunk.Error -> {
                                errorShown = true
                                lastFailed[chatId] = userText
                                repo.addMessage(
                                    Message(
                                        chatId = chatId, role = MessageRole.ASSISTANT,
                                        kind = MessageKind.ERROR,
                                        text = chunk.error?.let(::localizedError) ?: chunk.message,
                                    )
                                )
                            }
                            GenerateChunk.Done -> Unit
                        }
                    }
                }

                if (!errorShown) {
                    var text = finalText.ifBlank { _generations.value[chatId]?.text.orEmpty() }
                    // Game Maker: lift the trailing numbered choices out of
                    // every reply so the chips always come from the model.
                    if (persona.scenarioId == Scenario.GAME_MAKER_ID && text.isNotBlank()) {
                        val parsed = GameChoiceParser.parse(text)
                        if (parsed.choices.isNotEmpty()) {
                            text = parsed.text
                            finalChoices = parsed.choices
                        }
                    }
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
                                text = str(R.string.err_empty_reply),
                            )
                        )
                    }
                    lastFailed.remove(chatId)
                    playReplyFeedback()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Stop button: persist whatever streamed so far.
                val partial = _generations.value[chatId]?.text.orEmpty()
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
                        text = str(R.string.error_with_detail, e.message ?: e.javaClass.simpleName),
                    )
                )
            } finally {
                _generations.value = _generations.value - chatId
                generationJobs.remove(chatId)
            }
        }
        generationJobs[chatId] = job
    }

    // --- Error localisation --------------------------------------------------

    /** Every typed error reaches the user in the selected language; technical
     *  detail (exception text) is kept verbatim inside the translated frame. */
    fun localizedError(error: AppError): String = when (error.kind) {
        ErrorKind.MODEL_NOT_FOUND -> str(R.string.err_model_not_found, error.detail)
        ErrorKind.MODEL_INVALID -> str(R.string.err_model_invalid, error.detail)
        ErrorKind.MODEL_IN_USE -> str(R.string.err_model_in_use)
        ErrorKind.ENGINE_NOT_READY -> str(R.string.err_engine_not_ready)
        ErrorKind.INFERENCE_FAILED -> str(R.string.err_inference_failed, error.detail)
        ErrorKind.VALIDATION -> error.detail
        ErrorKind.STORAGE -> str(R.string.err_storage, error.detail)
        ErrorKind.NETWORK -> str(R.string.err_network, error.detail)
        ErrorKind.UNSUPPORTED -> str(R.string.err_unsupported_feature, featureName(error.detail))
        ErrorKind.UNKNOWN -> str(R.string.err_unknown, error.detail)
        ErrorKind.MISSING_BASE_URL -> str(R.string.err_missing_base_url)
        ErrorKind.MISSING_MODEL_NAME -> str(R.string.err_missing_model_name)
        ErrorKind.MISSING_API_KEY -> str(R.string.err_missing_api_key)
        ErrorKind.IMAGE_PROMPT_REQUIRED -> str(R.string.err_image_prompt_required)
        ErrorKind.MODEL_PATH_REQUIRED -> str(R.string.err_model_path_required)
        ErrorKind.MODEL_BAD_TYPE -> str(R.string.err_model_bad_type)
        ErrorKind.MODEL_EMPTY -> str(R.string.err_model_empty)
        ErrorKind.NO_MODEL_LINKED -> str(R.string.err_not_linked)
        ErrorKind.EMPTY_REPLY -> str(R.string.err_empty_reply)
        ErrorKind.GGUF_UNAVAILABLE ->
            if (error.detail.isBlank()) str(R.string.err_gguf_unavailable)
            else str(R.string.err_gguf_unavailable_detail, error.detail)
    }

    private fun featureName(key: String): String = when (key) {
        "image" -> str(R.string.err_feature_image)
        else -> key
    }

    // --- Copy helpers --------------------------------------------------------

    /** What the per-message Copy button puts on the clipboard. */
    fun textForCopy(text: String): String =
        if (settings.value.copyRawMarkdown) text else Markdown.toPlainText(text)

    fun copyModeLabel(): String =
        if (settings.value.copyRawMarkdown) str(R.string.settings_copy_raw)
        else str(R.string.settings_copy_rendered)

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
                            gpuLayers = model.backend,
                            format = model.format,
                            capabilities = model.capabilities,
                        )
                    )
                }
                _downloads.value = _downloads.value +
                    (model.id to DownloadUi(model.id, 100, model.sizeBytes, model.sizeBytes))
                notify(str(R.string.model_ready_with_name, model.name))
                onReady?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                _downloads.value = _downloads.value + (
                    model.id to (_downloads.value[model.id]?.copy(error = str(R.string.download_paused))
                        ?: DownloadUi(model.id, 0, 0, model.sizeBytes, str(R.string.download_paused)))
                    )
            } catch (e: Exception) {
                _downloads.value = _downloads.value + (
                    model.id to DownloadUi(
                        model.id, _downloads.value[model.id]?.percent ?: 0, 0, model.sizeBytes,
                        e.message ?: str(R.string.download_failed),
                    )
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
                notify(R.string.notice_model_import_failed)
            } else {
                notify(R.string.notice_model_imported)
            }
            onDone(path)
        }
    }

    // --- Persona / model / memory CRUD -----------------------------------------

    fun savePersona(persona: Persona, onDone: (AppResult<Persona>) -> Unit) {
        viewModelScope.launch {
            val result = repo.savePersona(persona)
            if (result is AppResult.Err) notify(localizedError(result.error))
            onDone(result)
        }
    }

    fun deletePersona(persona: Persona) {
        viewModelScope.launch {
            when (val result = repo.deletePersona(persona)) {
                is AppResult.Ok -> notify(str(R.string.notice_persona_deleted, persona.name))
                is AppResult.Err -> notify(localizedError(result.error))
            }
        }
    }

    fun saveModel(model: AiModel, onDone: (AppResult<AiModel>) -> Unit) {
        viewModelScope.launch {
            val result = repo.saveModel(model.withDetectedFormat())
            if (result is AppResult.Err) notify(localizedError(result.error))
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
                        notify(str(R.string.notice_model_removed_file, model.name))
                    } else {
                        notify(str(R.string.notice_model_removed, model.name))
                    }
                }
                is AppResult.Err -> notify(localizedError(result.error))
            }
        }
    }

    /** Local models get their format from the file itself on every save, so
     *  a typed or renamed path still lands on the right engine. */
    private fun AiModel.withDetectedFormat(): AiModel {
        if (source != ModelSource.LOCAL) return this
        val path = localPath?.trim().orEmpty()
        if (path.isEmpty()) return this
        val detected = com.personalai.app.engine.ModelFormatDetector.detect(java.io.File(path))
            ?: com.personalai.app.engine.ModelFormatDetector.fromPath(path) ?: return this
        return copy(format = detected)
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
                            AppResult.Err(AppError.MissingBaseUrl())
                        model.remoteModelName.isNullOrBlank() ->
                            AppResult.Err(AppError.MissingModelName())
                        model.source != ModelSource.OPENAI_COMPATIBLE && model.apiKey.isNullOrBlank() ->
                            AppResult.Err(AppError.MissingApiKey())
                        else -> AppResult.Ok(Unit)
                    }
                }
            }
            if (result is AppResult.Ok) {
                notify(
                    if (model.source == ModelSource.LOCAL) {
                        str(R.string.model_test_loaded) + (router.activeBackend()?.let { " · $it" } ?: "")
                    } else {
                        str(R.string.model_test_config_ok)
                    }
                )
            } else {
                notify(localizedError((result as AppResult.Err).error))
            }
            onDone(result)
        }
    }

    fun unloadModels() {
        viewModelScope.launch { router.unload() }
    }

    fun loadedModelName(): String? = router.loadedModelName()

    private fun engineLabelForModel(model: AiModel?): String = when {
        model == null -> str(R.string.engine_demo)
        model.source == ModelSource.LOCAL && !model.localPath.isNullOrBlank() ->
            str(R.string.engine_on_device) + " · " + model.name
        model.source == ModelSource.LOCAL -> str(R.string.engine_demo)
        model.source == ModelSource.ANTHROPIC -> "Claude · " + model.name
        model.source == ModelSource.GEMINI -> "Gemini · " + model.name
        else -> str(R.string.engine_api) + " · " + model.name
    }

    /** Live engine label for a persona's linked model (recomposes with state). */
    fun engineLabelFor(persona: Persona?): String {
        val model = models.value.firstOrNull { it.id == persona?.modelId }
        return engineLabelForModel(model)
    }

    /** True when the companion answers through the on-device engine, whose
     *  first token can take a while (model load + warm-up). */
    fun usesOnDeviceEngine(persona: Persona?): Boolean {
        val model = models.value.firstOrNull { it.id == persona?.modelId } ?: return false
        return model.source == ModelSource.LOCAL && !model.localPath.isNullOrBlank()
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
                is AppResult.Ok -> notify(R.string.notice_memory_saved)
                is AppResult.Err -> notify(localizedError(result.error))
            }
        }
    }

    fun deleteMemory(memory: MemoryItem) {
        viewModelScope.launch { repo.deleteMemory(memory) }
    }

    fun resetMemories(personaId: Long? = null) {
        viewModelScope.launch {
            repo.resetMemories(personaId)
            notify(R.string.notice_memory_reset)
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
            appendLine("Personal AI — ${persona?.name ?: chat.title}")
            appendLine("Exported ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(java.util.Date())}")
            appendLine("=".repeat(40))
            msgs.forEach { m ->
                val who = when (m.role) {
                    MessageRole.USER -> str(R.string.chat_you)
                    MessageRole.ASSISTANT -> persona?.name ?: "AI"
                    else -> str(R.string.chat_notice)
                }
                appendLine()
                appendLine("[$who] ${com.personalai.app.util.formatMessageTime(m.createdAt)}")
                appendLine(m.text)
                if (m.choices.isNotEmpty()) appendLine("> " + m.choices.joinToString(" | "))
            }
        }
    }

    /** Clears every chat, companion, model and memory, then re-creates the
     *  built-in demo companions so the app is never left empty (the demo
     *  engine is always available, even with no model). */
    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllData()
            seedIfEmpty()
            notify(R.string.notice_data_cleared)
        }
    }

    // --- Voice (platform TTS; the model only decides when to speak) -------------

    fun speak(text: String) {
        if (tts == null) {
            tts = TextToSpeech(container.appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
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
                val v = if (android.os.Build.VERSION.SDK_INT >= 31) {
                    val manager = container.appContext
                        .getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                        as android.os.VibratorManager
                    manager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    container.appContext.getSystemService(android.content.Context.VIBRATOR_SERVICE)
                        as android.os.Vibrator
                }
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
