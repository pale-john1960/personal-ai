package com.personalai.app.engine

import android.content.Context
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelFormat
import com.personalai.app.domain.ModelSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Routes each request to the real engine for the persona's linked model.
 * This is the ViewModel's single [InferenceEngine].
 *
 * Routing rules — and the honesty rule that comes with them:
 * - No model linked → [DemoEngine]. The chat header shows "Demo engine"
 *   and a one-time notice explains how to add a real model. The demo brain
 *   answers ONLY here; it never silently impersonates a real model.
 * - LOCAL with a file path → by **file format**: a GGUF file runs on
 *   [GgufEngine] (llama.cpp, CPU), a LiteRT-LM file on [LiteRtLmEngine].
 *   The format is read from the file's magic bytes, never trusted from the
 *   stored record alone, so a renamed file still lands on the right engine.
 * - OPENAI_COMPATIBLE / OTHER_API → [OpenAiApiEngine] (streaming SSE).
 * - ANTHROPIC → [AnthropicEngine] (streaming Messages API).
 * - GEMINI → [GeminiEngine] (streaming generateContent).
 * Real load/inference failures surface as errors with Retry — never as a
 * quiet demo reply.
 *
 * Only one on-device model is kept in memory: switching between a GGUF and a
 * LiteRT-LM companion unloads the other engine first (phones cannot hold
 * both), while staying on one format keeps the model warm between turns.
 */
class EngineRouter(context: Context) : InferenceEngine {
    override val id: String = "router"

    private val demo = DemoEngine()
    private val liteRt = LiteRtLmEngine(context)
    private val gguf = GgufEngine(context)
    private val openAi = OpenAiApiEngine()
    private val anthropic = AnthropicEngine()
    private val gemini = GeminiEngine()

    /** Human-readable engine label for a model, for status UI. */
    fun labelFor(model: AiModel?): String = when {
        model == null -> "Demo engine"
        model.source == ModelSource.LOCAL && !model.localPath.isNullOrBlank() ->
            "On-device · ${model.name}"
        model.source == ModelSource.LOCAL -> "Demo engine"
        model.source == ModelSource.OPENAI_COMPATIBLE -> "API · ${model.name}"
        model.source == ModelSource.OTHER_API -> "API · ${model.name}"
        model.source == ModelSource.ANTHROPIC -> "Claude · ${model.name}"
        model.source == ModelSource.GEMINI -> "Gemini · ${model.name}"
        else -> "Demo engine"
    }

    /** The container format a local model will be run as (file-first). */
    fun formatOf(model: AiModel?): ModelFormat? {
        if (model == null || model.source != ModelSource.LOCAL) return null
        val path = model.localPath?.trim().orEmpty()
        if (path.isEmpty()) return null
        return ModelFormatDetector.fromPath(path) ?: model.format
    }

    /** True when [model] runs through the GGUF (llama.cpp) engine. */
    fun isGguf(model: AiModel?): Boolean = formatOf(model) == ModelFormat.GGUF

    fun loadedModelName(): String? = liteRt.loadedModelName ?: gguf.loadedModelName

    fun activeBackend(): String? = liteRt.activeBackend ?: gguf.activeBackend

    /** Format of the model currently in memory, if any. */
    fun loadedFormat(): ModelFormat? = when {
        liteRt.loadedModelName != null -> ModelFormat.LITERT
        gguf.loadedModelName != null -> ModelFormat.GGUF
        else -> null
    }

    private fun engineFor(model: AiModel?): InferenceEngine = when {
        model == null -> demo
        model.source == ModelSource.LOCAL ->
            if (model.localPath.isNullOrBlank()) demo else if (isGguf(model)) gguf else liteRt
        model.source == ModelSource.OPENAI_COMPATIBLE ||
            model.source == ModelSource.OTHER_API -> openAi
        model.source == ModelSource.ANTHROPIC -> anthropic
        model.source == ModelSource.GEMINI -> gemini
        else -> demo
    }

    /** Frees the on-device model of the *other* format before [model] loads. */
    private suspend fun releaseOtherEngine(model: AiModel?) {
        if (model == null || model.source != ModelSource.LOCAL) return
        if (isGguf(model)) liteRt.unload() else gguf.unload()
    }

    override fun capabilities(model: AiModel?): ModelCapabilities =
        engineFor(model).capabilities(model)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        releaseOtherEngine(model)
        return engineFor(model).load(model)
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        releaseOtherEngine(request.model)
        emitAll(engineFor(request.model).generate(request))
    }

    override suspend fun generateImage(model: AiModel?, prompt: String): AppResult<String> =
        engineFor(model).generateImage(model, prompt)

    override suspend fun unload() {
        liteRt.unload()
        gguf.unload()
    }
}
