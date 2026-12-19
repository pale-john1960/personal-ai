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
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The single ViewModel behind every screen. It owns the active chat, the
 * streaming generation lifecycle, CRUD passthroughs, and one-off events.
 *
 * Streaming contract (mirrors the engine layer): [streamingText] carries the
 * CUMULATIVE text of the reply being generated; on Done the full text is
 * persisted as an ASSISTANT message. Errors persist as ERROR messages with
 * a Retry action (see [retryLast]).
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val router: EngineRouter = container.engineRouter
    private val engine: InferenceEngine = router

    val settings: StateFlow<AppSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val personas: StateFlow<List<Persona>> = repo.observePersonas()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val models: StateFlow<List<AiModel>> = repo.observeModels()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val chats: StateFlow<List<Chat>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val memories: StateFlow<List<MemoryItem>> = repo.observeMemories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText

    private val _streamingImage = MutableStateFlow<String?>(null)
    val streamingImage: StateFlow<String?> = _streamingImage

    private val _pendingChoices = MutableStateFlow<List<String>>(emptyList())
    val pendingChoices: StateFlow<List<String>> = _pendingChoices

    private val _generating = MutableStateFlow(false)
    val generating: StateFlow<Boolean> = _generating

    private val _engineStatus = MutableStateFlow("Demo engine")
    val engineStatus: StateFlow<String> = _engineStatus

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    var activeChatId: Long? = null
        private set

    private var messagesJob: Job? = null
    private var generationJob: Job? = null
    private var lastFailed: Pair<Long, String>? = null
    private var tts: TextToSpeech? = null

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
     *  plus a one-time demo-engine notice for brand-new chats. */
    private suspend fun maybeAddOpening(persona: Persona, chatId: Long, isNew: Boolean) {
        val existing = repo.lastMessage(chatId)
        if (existing == null) {
            val opening = persona.greeting ?: Scenario.byId(persona.scenarioId).openingLine
            if (opening != null) {
                val choices = if (persona.scenarioId == Scenario.GAME_MAKER_ID) {
                    listOf("Pick up the brass key", "Call out for the captain", "Look over the rail")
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
                        text = "Demo engine — replies are pre-written samples. " +
                            "Link a real model in Model Manager any time; everything else stays the same.",
                    )
                )
            }
        }
    }

    fun sendMessage(chatId: Long, text: String, imagePaths: List<String> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _generating.value) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            repo.addMessage(Message(chatId = chatId, role = MessageRole.USER, text = trimmed))
            generateReply(chatId, persona, trimmed, imagePaths = imagePaths)
        }
    }

    fun chooseOption(chatId: Long, choice: String) = sendMessage(chatId, choice)

    fun stopGeneration() {
        generationJob?.cancel()
    }

    /** Removes ERROR bubbles and regenerates using the same user turn. */
    fun retryLast() {
        val (chatId, userText) = lastFailed ?: return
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
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            val model = models.value.firstOrNull { it.id == persona.modelId }
            repo.addMessage(
                Message(
                    chatId = chatId, role = MessageRole.USER,
                    text = "Generate an image: $trimmed",
                )
            )
            _generating.value = true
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
                    lastFailed = chatId to trimmed
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            kind = MessageKind.ERROR, text = result.error.userMessage,
                        )
                    )
                }
            }
            _generating.value = false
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
    ) {
        generationJob?.cancel()
        _generating.value = true
        _streamingText.value = ""
        _streamingImage.value = null
        _pendingChoices.value = emptyList()
        generationJob = viewModelScope.launch {
            var errorShown = false
            try {
                val model = models.value.firstOrNull { it.id == persona.modelId }
                _engineStatus.value = router.labelFor(model)
                val memoryTexts = if (settings.value.memoryEnabled) {
                    memories.value
                        .filter { it.personaId == null || it.personaId == persona.id }
                        .map { it.text }
                } else {
                    emptyList()
                }
                val systemPrompt = PromptComposer.compose(
                    globalPrompt = settings.value.globalSystemPrompt,
                    scenario = Scenario.byId(persona.scenarioId),
                    persona = persona,
                    memories = memoryTexts,
                )
                val history = repo.historyTurns(chatId).takeLast(
                    (model?.historyTurns ?: 12) * 2
                )
                var finalText = ""
                var finalImage: String? = null
                var finalChoices: List<String> = emptyList()
                engine.generate(
                    GenerateRequest(
                        model = model,
                        systemPrompt = systemPrompt,
                        history = history,
                        userText = userText,
                        scenarioId = persona.scenarioId,
                        imagePaths = imagePaths,
                    )
                ).collect { chunk ->
                    when (chunk) {
                        is GenerateChunk.Text -> {
                            finalText = chunk.text
                            _streamingText.value = chunk.text
                        }
                        is GenerateChunk.Image -> {
                            finalImage = chunk.assetOrPath
                            _streamingImage.value = chunk.assetOrPath
                        }
                        is GenerateChunk.Choices -> {
                            finalChoices = chunk.choices
                            _pendingChoices.value = chunk.choices
                        }
                        is GenerateChunk.Error -> {
                            errorShown = true
                            lastFailed = chatId to userText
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
                if (!errorShown) {
                    val text = finalText.ifBlank { _streamingText.value.orEmpty() }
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
                        lastFailed = chatId to userText
                        repo.addMessage(
                            Message(
                                chatId = chatId, role = MessageRole.ASSISTANT,
                                kind = MessageKind.ERROR,
                                text = "The reply came back empty. Tap Retry to try again.",
                            )
                        )
                    }
                    lastFailed = null
                    playReplyFeedback()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Stop button: persist whatever streamed so far.
                val partial = _streamingText.value.orEmpty()
                if (partial.isNotBlank()) {
                    repo.addMessage(
                        Message(
                            chatId = chatId, role = MessageRole.ASSISTANT,
                            text = partial, kind = MessageKind.NORMAL,
                        )
                    )
                }
            } catch (e: Exception) {
                lastFailed = chatId to userText
                repo.addMessage(
                    Message(
                        chatId = chatId, role = MessageRole.ASSISTANT,
                        kind = MessageKind.ERROR,
                        text = "Something went wrong: ${e.message ?: e.javaClass.simpleName}",
                    )
                )
            } finally {
                _generating.value = false
                _streamingText.value = null
                _streamingImage.value = null
                _pendingChoices.value = emptyList()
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
                notify("${model.name} is ready — link it to a persona in the AI Profile.")
                onReady?.invoke()
            } catch (e: kotlinx.coroutines.CancellationException) {
                // Stop: keep the .tmp partial; state keeps last percent for Resume.
                _downloads.value = _downloads.value + (
                    model.id to (_downloads.value[model.id]?.copy(error = "Paused — tap to resume") 
                        ?: DownloadUi(model.id, 0, 0, model.sizeBytes, "Paused"))
                    )
            } catch (e: Exception) {
                _downloads.value = _downloads.value + (
                    model.id to DownloadUi(model.id, _downloads.value[model.id]?.percent ?: 0, 0, model.sizeBytes, e.message ?: "Download failed")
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
                notify("That file could not be imported as a model.")
            } else {
                notify("Model copied into app storage — run Test Model to load it.")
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

    fun deletePersona(persona: Persona) {
        viewModelScope.launch {
            when (val result = repo.deletePersona(persona)) {
                is AppResult.Ok -> notify("${persona.name} and their chats were removed.")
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
                        notify("${model.name} removed and its file deleted.")
                    } else {
                        notify("${model.name} removed (model file kept on disk).")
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
                            AppResult.Err(com.personalai.app.domain.AppError.Validation("Add the API base URL first."))
                        model.remoteModelName.isNullOrBlank() ->
                            AppResult.Err(com.personalai.app.domain.AppError.Validation("Add the model name first."))
                        model.source != ModelSource.OPENAI_COMPATIBLE && model.apiKey.isNullOrBlank() ->
                            AppResult.Err(com.personalai.app.domain.AppError.Validation("Add the API key first."))
                        else -> AppResult.Ok(Unit)
                    }
                }
            }
            if (result is AppResult.Ok) {
                notify(
                    if (model.source == ModelSource.LOCAL) {
                        "Model loaded successfully" + (router.activeBackend()?.let { " · $it" } ?: "")
                    } else {
                        "Configuration looks good — it will be used on the next message."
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
                is AppResult.Ok -> notify("Memory saved.")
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
            notify("Memories reset.")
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
            appendLine("Exported ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
            appendLine("=".repeat(40))
            msgs.forEach { m ->
                val who = when (m.role) {
                    MessageRole.USER -> "You"
                    MessageRole.ASSISTANT -> persona?.name ?: "AI"
                    else -> "Notice"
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
            notify("All chats, personas and memories were cleared.")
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
