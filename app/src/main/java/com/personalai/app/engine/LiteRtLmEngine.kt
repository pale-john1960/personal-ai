package com.personalai.app.engine

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Role
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.GameChoiceParser
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.Scenario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Real on-device inference via LiteRT-LM
 * (`com.google.ai.edge.litertlm:litertlm-android` 0.18.1, Apache 2.0).
 *
 * API signatures below were verified against the shipped 0.18.1 AAR — see
 * docs/EDGE_GALLERY_ANALYSIS.md. Key facts baked into this class:
 *
 * - One [Engine] per loaded model file, kept alive between turns
 *   (`initialize()` takes seconds). All engine/conversation operations are
 *   serialised through a [Mutex] — LiteRT-LM does not tolerate concurrent
 *   conversations on one engine.
 * - One [Conversation] per generate call, seeded with the composed system
 *   prompt as the NATIVE `systemInstruction` and history as
 *   `initialMessages`. Conversations are closed after use (isolation over
 *   KV-cache speed — a documented v0.1 choice).
 * - `sendMessageAsync` emits CUMULATIVE messages; each emission is
 *   re-emitted as [GenerateChunk.Text] carrying the full text so far.
 * - GPU first (when the model says so), with exactly one CPU fallback at
 *   load time. The engine reference is stored only AFTER `initialize()`
 *   succeeds (closing a failed-init engine throws).
 */
class LiteRtLmEngine(context: Context) : InferenceEngine {
    override val id: String = "litertlm"

    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private var engine: Engine? = null
    private var loadedPath: String? = null

    /** File name of the currently loaded model, for UI status. */
    @Volatile
    var loadedModelName: String? = null
        private set

    /** Backend actually in use after the last successful load ("GPU"/"CPU"). */
    @Volatile
    var activeBackend: String? = null
        private set

    override fun capabilities(model: AiModel?): ModelCapabilities =
        (model?.capabilities ?: ModelCapabilities()).copy(text = true)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        val local = model ?: return AppResult.Err(AppError.EngineNotReady())
        val path = local.localPath?.trim()
            ?: return AppResult.Err(AppError.EngineNotReady())
        when (val validation = ModelFileValidator.validate(path)) {
            is AppResult.Err -> return validation
            is AppResult.Ok -> Unit
        }
        return try {
            ensureEngine(local, path)
            AppResult.Ok(Unit)
        } catch (e: Exception) {
            AppResult.Err(
                AppError.InferenceFailed("Could not load the model: ${e.message ?: e.javaClass.simpleName}")
            )
        }
    }

    /** Returns the live engine for [path], (re)creating it if needed. */
    private suspend fun ensureEngine(model: AiModel, path: String): Engine = mutex.withLock {
        engine?.let { existing ->
            if (loadedPath == path && existing.isInitialized()) return@withLock existing
            runCatching { existing.close() }
            engine = null
            loadedPath = null
            loadedModelName = null
            activeBackend = null
        }
        val created = withContext(Dispatchers.Default) {
            createEngine(model, path, useGpu = model.gpuLayers != "CPU")
        }
        engine = created
        loadedPath = path
        loadedModelName = model.name
        created
    }

    private fun createEngine(model: AiModel, path: String, useGpu: Boolean): Engine {
        fun build(backend: Backend, label: String): Engine {
            val config = EngineConfig(
                modelPath = path,
                backend = backend,
                visionBackend = if (model.capabilities.visionInput) Backend.GPU() else null,
                audioBackend = if (model.capabilities.speechInput) Backend.CPU() else null,
                maxNumTokens = model.contextSize,
                cacheDir = appContext.cacheDir.absolutePath,
            )
            activeBackend = label
            return Engine(config).also { it.initialize() }
        }
        return if (useGpu) {
            try {
                build(Backend.GPU(), "GPU")
            } catch (gpuError: Exception) {
                // GPU support varies by device — one CPU retry, then a real error.
                build(Backend.CPU(), "CPU")
            }
        } else {
            build(Backend.CPU(), "CPU")
        }
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val model = request.model
        val path = model?.localPath?.trim()
        if (model == null || path.isNullOrEmpty()) {
            emit(GenerateChunk.Error("This persona isn't linked to a local model file yet. Add one in Model Manager.", AppError.NoModelLinked()))
            emit(GenerateChunk.Done)
            return@flow
        }
        when (val loaded = load(model)) {
            is AppResult.Err -> {
                emit(GenerateChunk.Error(loaded.error.userMessage, loaded.error))
                emit(GenerateChunk.Done)
                return@flow
            }
            is AppResult.Ok -> Unit
        }
        val liveEngine = engine
        if (liveEngine == null) {
            emit(GenerateChunk.Error("The model engine is not ready. Try loading the model again from Model Manager.", AppError.EngineNotReady()))
            emit(GenerateChunk.Done)
            return@flow
        }

        var conversation: Conversation? = null
        try {
            conversation = withContext(Dispatchers.Default) {
                liveEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(request.systemPrompt),
                        initialMessages = historyMessages(request),
                        samplerConfig = SamplerConfig(
                            topK = model.topK,
                            topP = model.topP,
                            temperature = model.temperature,
                        ),
                    )
                )
            }
            var fullText = ""
            // Multimodal: vision models receive image parts + the text.
            val userText = withSearchContext(request.userText, request.searchContext)
            val contents = if (request.imagePaths.isNotEmpty()) {
                val parts = mutableListOf<Content>()
                request.imagePaths.forEach { parts += Content.ImageFile(it) }
                parts += Content.Text(userText)
                Contents.of(*parts.toTypedArray())
            } else {
                Contents.of(Content.Text(userText))
            }
            conversation.sendMessageAsync(contents).collect { message ->
                val text = message.extractText()
                if (text.isNotBlank()) {
                    // LiteRT-LM may emit cumulative messages OR per-step
                    // deltas depending on model/version. Handle both: if
                    // the new text already contains everything we have,
                    // it is cumulative — replace; otherwise append.
                    fullText = if (text.startsWith(fullText)) text else fullText + text
                    emit(GenerateChunk.Text(fullText))
                }
            }
            if (request.scenarioId == Scenario.GAME_MAKER_ID && fullText.isNotBlank()) {
                val parsed = GameChoiceParser.parse(fullText)
                if (parsed.choices.isNotEmpty()) {
                    if (parsed.text != fullText) emit(GenerateChunk.Text(parsed.text))
                    emit(GenerateChunk.Choices(parsed.choices))
                }
            }
            if (fullText.isBlank()) {
                emit(GenerateChunk.Error("The model returned an empty reply. Try again, or check the model and context size.", AppError.EmptyReply()))
            }
            emit(GenerateChunk.Done)
        } catch (e: CancellationException) {
            runCatching { conversation?.cancelProcess() }
            throw e
        } catch (e: Exception) {
            emit(GenerateChunk.Error("On-device inference failed: ${e.message ?: e.javaClass.simpleName}", AppError.InferenceFailed(e.message ?: e.javaClass.simpleName)))
            emit(GenerateChunk.Done)
        } finally {
            runCatching { conversation?.close() }
        }
    }.flowOn(Dispatchers.Default)

    /** Chat history as LiteRT-LM initial messages. The current user turn is
     *  excluded (it is sent via sendMessageAsync); the ViewModel stores the
     *  user message before generating, so drop the matching trailing turn. */
    private fun historyMessages(request: GenerateRequest): List<Message> {
        val history = request.history.let { all ->
            if (all.isNotEmpty() && all.last().isUser && all.last().text == request.userText) {
                all.dropLast(1)
            } else {
                all
            }
        }
        val kept0 = history.filter { it.text.isNotBlank() }

        // Char budget from context size (keep headroom for the reply).
        val budget = ((request.model?.contextSize ?: 4096).coerceAtMost(32_768)) * 3L * 3 / 4
        var kept = kept0
        while (kept.size > 2 && kept.sumOf { it.text.length } > budget) {
            kept = kept.drop(1)
        }

        // Chat templates REQUIRE strict user/assistant alternation ("failed
        // to apply the template: conversation role must alternate") — merge
        // consecutive same-role turns (e.g. a user message right after an
        // erased error).
        val merged = mutableListOf<Turn>()
        for (turn in kept) {
            val last = merged.lastOrNull()
            if (last != null && last.isUser == turn.isUser) {
                merged[merged.size - 1] = last.copy(text = last.text + "\n\n" + turn.text)
            } else {
                merged += turn
            }
        }
        return merged.map { turn ->
            if (turn.isUser) Message.user(turn.text) else Message.model(turn.text)
        }
    }

    override suspend fun unload() {
        mutex.withLock {
            runCatching { engine?.close() }
            engine = null
            loadedPath = null
            loadedModelName = null
            activeBackend = null
        }
    }
}

/** Prepends app-side search results to the user turn when present. */
internal fun withSearchContext(userText: String, searchContext: String?): String =
    if (searchContext.isNullOrBlank()) userText
    else "$searchContext\n\nThe user asks: $userText"

/** Text of a LiteRT-LM message: its Text content parts joined together. */
internal fun Message.extractText(): String {
    val fromParts = contents.contents
        .filterIsInstance<Content.Text>()
        .joinToString("") { it.text }
    return fromParts.ifBlank { toString() }
}
