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
            maybeAddOpening(persona, chatId, isNew = false)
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

    fun sendMessage(chatId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _generating.value) return
        viewModelScope.launch {
            val persona = currentPersona(chatId) ?: return@launch
            repo.addMessage(Message(chatId = chatId, role = MessageRole.USER, text = trimmed))
            generateReply(chatId, persona, trimmed)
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
                val history = repo.historyTurns(chatId)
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

    fun deleteModel(model: AiModel) {
        viewModelScope.launch {
            when (val result = repo.deleteModel(model)) {
                is AppResult.Ok -> notify("${model.name} removed.")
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

    fun deleteChat(chatId: Long) {
        viewModelScope.launch {
            repo.deleteChat(chatId)
            if (activeChatId == chatId) {
                activeChatId = null
                _messages.value = emptyList()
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
