package com.personalai.app.engine

import android.content.Context
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.L10n
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelSource
import kotlinx.coroutines.flow.Flow

/**
 * Routes each request to the real engine for the persona's linked model.
 * This is the ViewModel's single [InferenceEngine].
 *
 * Routing rules — and the honesty rule that comes with them:
 * - No model linked → [DemoEngine]. The chat header shows "Demo engine"
 *   and a one-time notice explains how to add a real model. The demo brain
 *   answers ONLY here; it never silently impersonates a real model.
 * - LOCAL with a file path → [LiteRtLmEngine] (on-device).
 * - OPENAI_COMPATIBLE / OTHER_API → [OpenAiApiEngine] (streaming SSE).
 * - ANTHROPIC → [AnthropicEngine] (streaming Messages API).
 * - GEMINI → [GeminiEngine] (streaming generateContent).
 * Real load/inference failures surface as errors with Retry — never as a
 * quiet demo reply.
 */
class EngineRouter(context: Context) : InferenceEngine {
    override val id: String = "router"

    private val demo = DemoEngine()
    private val liteRt = LiteRtLmEngine(context)
    private val openAi = OpenAiApiEngine()
    private val anthropic = AnthropicEngine()
    private val gemini = GeminiEngine()

    /** Human-readable engine label for a model, for status UI. Localised
     *  via L10n (the ViewModel keeps currentTag synced with settings). */
    fun labelFor(model: AiModel?): String = when {
        model == null -> L10n.t("engine.demo")
        model.source == ModelSource.LOCAL && !model.localPath.isNullOrBlank() ->
            L10n.t("engine.onDevice", model.name)
        model.source == ModelSource.LOCAL -> L10n.t("engine.demo")
        model.source == ModelSource.OPENAI_COMPATIBLE -> L10n.t("engine.api", model.name)
        model.source == ModelSource.OTHER_API -> L10n.t("engine.api", model.name)
        model.source == ModelSource.ANTHROPIC -> L10n.t("engine.claude", model.name)
        model.source == ModelSource.GEMINI -> L10n.t("engine.gemini", model.name)
        else -> L10n.t("engine.demo")
    }

    fun loadedModelName(): String? = liteRt.loadedModelName

    fun activeBackend(): String? = liteRt.activeBackend

    private fun engineFor(model: AiModel?): InferenceEngine = when {
        model == null -> demo
        model.source == ModelSource.LOCAL ->
            if (model.localPath.isNullOrBlank()) demo else liteRt
        model.source == ModelSource.OPENAI_COMPATIBLE ||
            model.source == ModelSource.OTHER_API -> openAi
        model.source == ModelSource.ANTHROPIC -> anthropic
        model.source == ModelSource.GEMINI -> gemini
        else -> demo
    }

    override fun capabilities(model: AiModel?): ModelCapabilities =
        engineFor(model).capabilities(model)

    override suspend fun load(model: AiModel?): AppResult<Unit> =
        engineFor(model).load(model)

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> =
        engineFor(request.model).generate(request)

    override suspend fun generateImage(model: AiModel?, prompt: String): AppResult<String> =
        engineFor(model).generateImage(model, prompt)

    override suspend fun unload() {
        liteRt.unload()
    }
}
