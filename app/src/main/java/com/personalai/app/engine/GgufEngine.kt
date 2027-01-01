package com.personalai.app.engine

import android.content.Context
import android.os.Build
import android.util.Log
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.GameChoiceParser
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelFormat
import com.personalai.app.domain.Scenario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.ladenthin.llama.LlamaModel
import net.ladenthin.llama.args.LogFormat
import net.ladenthin.llama.kotlin.generateChatFlow
import net.ladenthin.llama.parameters.InferenceParameters
import net.ladenthin.llama.parameters.ModelParameters
import net.ladenthin.llama.value.LogLevel
import net.ladenthin.llama.value.Pair

/**
 * Real on-device inference for GGUF models via llama.cpp
 * (`net.ladenthin:llama-android` 6.0.0 — the java-llama.cpp Android AAR,
 * MIT; CPU backend, arm64-v8a + x86_64; plus the `llama-kotlin` Flow
 * facade for streaming and cancellation).
 *
 * Design, mirroring [LiteRtLmEngine] so companions behave the same on
 * either format:
 * - One [LlamaModel] per loaded file, kept alive between turns and freed
 *   with `close()` on unload/switch (the native memory is not GC-managed).
 * - Every request carries the composed system prompt and the alternating
 *   history ([HistoryPreparer]) as chat **messages**; llama.cpp applies the
 *   model's own chat template (Jinja) — so system prompts, scenario framing,
 *   memories and reply-language instructions all work exactly as with
 *   LiteRT-LM, for every model family (Llama, Qwen, Gemma, Phi, …).
 * - `cachePrompt` lets llama.cpp reuse the KV cache of the shared prefix
 *   between turns — the reason a GGUF companion answers at the same speed
 *   as a native conversation.
 * - Tokens stream through a Kotlin Flow; cancelling the collector (the
 *   chat's Stop button) cancels the native generation at the next token.
 * - Prompt caching and history are budgeted from the model's context size.
 * - The bundled backend is CPU-only (NEON on arm64, AVX2 on x86_64); the
 *   thread count defaults to 4 and is capped by the device's core count —
 *   deliberately not `availableProcessors()` alone, which would also
 *   schedule work on little cores.
 * - Android 8.x: the AAR needs API 28. On older devices this engine reports
 *   [AppError.GgufUnavailable] without touching the native library.
 */
class GgufEngine(context: Context) : InferenceEngine {
    override val id: String = "gguf"

    private val appContext = context.applicationContext

    /** Guards model creation/teardown. */
    private val stateMutex = Mutex()

    /** Held for the whole generation so the model is never freed mid-decode. */
    private val runMutex = Mutex()

    private var model: LlamaModel? = null
    private var loadedPath: String? = null

    /** File name of the currently loaded model, for UI status. */
    @Volatile
    var loadedModelName: String? = null
        private set

    /** Backend actually in use after the last successful load. */
    @Volatile
    var activeBackend: String? = null
        private set

    override fun capabilities(model: AiModel?): ModelCapabilities =
        (model?.capabilities ?: ModelCapabilities()).copy(text = true)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        val target = model ?: return AppResult.Err(AppError.EngineNotReady())
        val path = target.localPath?.trim() ?: return AppResult.Err(AppError.EngineNotReady())
        val validatedFile = when (val validation = ModelFileValidator.validate(path)) {
            is AppResult.Err -> return validation
            is AppResult.Ok -> validation.value
        }
        if (Build.VERSION.SDK_INT < MIN_SDK) {
            return AppResult.Err(AppError.GgufUnavailable("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"))
        }
        if (ModelFormatDetector.detect(validatedFile) != ModelFormat.GGUF) {
            return AppResult.Err(
                AppError.ModelInvalid("the file is not a GGUF model (its header does not start with \"GGUF\").")
            )
        }
        return try {
            ensureModel(target, path)
            AppResult.Ok(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            // UnsatisfiedLinkError and friends must surface as a typed error,
            // never as a crash: the native library may be missing on an
            // unsupported ABI or fail to initialise on an odd device.
            AppResult.Err(AppError.GgufUnavailable(t.message ?: t.javaClass.simpleName))
        }
    }

    /** Returns the live model for [path], (re)creating it if needed. */
    private suspend fun ensureModel(target: AiModel, path: String): LlamaModel = stateMutex.withLock {
        val existing = model
        if (existing != null && loadedPath == path) return@withLock existing
        unloadLocked()
        val created = withContext(Dispatchers.Default) { createModel(target, path) }
        model = created
        loadedPath = path
        loadedModelName = target.name
        activeBackend = BACKEND_LABEL
        created
    }

    private fun createModel(target: AiModel, path: String): LlamaModel {
        silenceLlamaLogs()
        val threads = DEFAULT_THREADS.coerceAtMost(Runtime.getRuntime().availableProcessors().coerceAtLeast(1))
        val params = ModelParameters()
            .setModel(path)
            .setCtxSize(target.contextSize.coerceIn(MIN_CONTEXT, MAX_CONTEXT))
            .setThreads(threads)
            .setThreadsBatch(threads)
            // The bundled AAR ships the CPU backend only; GPU layers would
            // only trigger a (harmless but slow) failed GPU probe.
            .setGpuLayers(0)
        return LlamaModel(params)
    }

    /** llama.cpp logs every tensor at load time; keep logcat readable and
     *  keep only warnings and errors. Best effort — never blocks a load. */
    private fun silenceLlamaLogs() {
        if (loggerInstalled) return
        runCatching {
            LlamaModel.setLogger(LogFormat.TEXT) { level: LogLevel, message: String ->
                if (level >= LogLevel.WARN) Log.w(TAG, message)
            }
            loggerInstalled = true
        }
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val target = request.model
        val path = target?.localPath?.trim()
        if (target == null || path.isNullOrEmpty()) {
            emit(
                GenerateChunk.Error(
                    "This companion isn't linked to a local model file yet. Add one in Model Manager.",
                    AppError.NoModelLinked(),
                )
            )
            emit(GenerateChunk.Done)
            return@flow
        }
        when (val loaded = load(target)) {
            is AppResult.Err -> {
                emit(GenerateChunk.Error(loaded.error.userMessage, loaded.error))
                emit(GenerateChunk.Done)
                return@flow
            }
            is AppResult.Ok -> Unit
        }
        val live = model
        if (live == null) {
            emit(
                GenerateChunk.Error(
                    "The model engine is not ready. Try loading the model again from Model Manager.",
                    AppError.EngineNotReady(),
                )
            )
            emit(GenerateChunk.Done)
            return@flow
        }

        runMutex.withLock {
            val maxReplyTokens = maxReplyTokens(target)
            val history = HistoryPreparer.prepare(request, reservedForReplyTokens = maxReplyTokens)
            val messages = ArrayList<Pair<String, String>>(history.size + 1)
            history.forEach { turn ->
                messages += Pair(if (turn.isUser) ROLE_USER else ROLE_ASSISTANT, turn.text)
            }
            // Search results and attached text files ride inside the user turn.
            messages += Pair(ROLE_USER, withSearchContext(request.userText, request.searchContext))

            val params = InferenceParameters("")
                .withMessages(request.systemPrompt.ifBlank { DEFAULT_SYSTEM_PROMPT }, messages)
                .withNPredict(maxReplyTokens)
                .withTemperature(target.temperature.toFloat().coerceIn(0f, 2f))
                .withTopK(target.topK.coerceIn(1, 1000))
                .withTopP(target.topP.toFloat().coerceIn(0f, 1f))
                .withCachePrompt(true)

            var fullText = ""
            try {
                live.generateChatFlow(params).collect { output ->
                    if (output.text.isNotEmpty()) {
                        fullText += output.text
                        emit(GenerateChunk.Text(fullText))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(
                    GenerateChunk.Error(
                        "GGUF inference failed: ${e.message ?: e.javaClass.simpleName}",
                        AppError.InferenceFailed(e.message ?: e.javaClass.simpleName),
                    )
                )
                return@withLock
            }

            if (request.scenarioId == Scenario.GAME_MAKER_ID && fullText.isNotBlank()) {
                val parsed = GameChoiceParser.parse(fullText)
                if (parsed.choices.isNotEmpty()) {
                    if (parsed.text != fullText) emit(GenerateChunk.Text(parsed.text))
                    emit(GenerateChunk.Choices(parsed.choices))
                }
            }
            if (fullText.isBlank()) {
                emit(
                    GenerateChunk.Error(
                        "The model returned an empty reply. Try again, or check the model and context size.",
                        AppError.EmptyReply(),
                    )
                )
            }
        }
        emit(GenerateChunk.Done)
    }.flowOn(Dispatchers.Default)

    override suspend fun unload() {
        // Wait for a running generation first: freeing the native model while
        // it decodes would crash. Stop (cancel) ends the generation, then this
        // proceeds.
        runMutex.withLock {
            stateMutex.withLock { unloadLocked() }
        }
    }

    private fun unloadLocked() {
        model?.let { runCatching { it.close() } }
        model = null
        loadedPath = null
        loadedModelName = null
        activeBackend = null
    }

    companion object {
        private const val TAG = "GgufEngine"

        /** The AAR's hard floor (bionic symbols used by the native helper). */
        const val MIN_SDK = 28

        /** llama.cpp runs the CPU backend; 4 big-core threads is the sweet
         *  spot on modern ARM SoCs. */
        const val DEFAULT_THREADS = 4

        const val MIN_CONTEXT = 512
        const val MAX_CONTEXT = 32_768
        const val BACKEND_LABEL = "llama.cpp · CPU"

        private const val ROLE_USER = "user"
        private const val ROLE_ASSISTANT = "assistant"
        private const val DEFAULT_SYSTEM_PROMPT = "You are a helpful assistant."

        /** Longest reply we ask for: enough for a story instalment, while
         *  leaving the bulk of the window to the prompt. */
        fun maxReplyTokens(model: AiModel): Int =
            (model.contextSize / 2).coerceIn(256, 1024)

        @Volatile
        private var loggerInstalled = false
    }
}
