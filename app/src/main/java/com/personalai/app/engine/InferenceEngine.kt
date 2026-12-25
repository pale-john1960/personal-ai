package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.ModelCapabilities
import kotlinx.coroutines.flow.Flow

/** One prior conversation turn. */
data class Turn(val isUser: Boolean, val text: String)

data class GenerateRequest(
    val model: AiModel?,
    val systemPrompt: String,
    val history: List<Turn>,
    val userText: String,
    val scenarioId: String,
    /** Absolute paths of images attached to this turn (vision models). */
    val imagePaths: List<String> = emptyList(),
    /** Web-search results ("Search web results for …") shown to the model on
     *  this turn — either from the manual Web-search action or a fulfilled
     *  Gemma tool call. Prepended to the current user turn only, never to
     *  stored history. */
    val searchContext: String? = null,
)

/** The text of the CURRENT user turn with any web-search context prepended. */
internal fun GenerateRequest.currentTurnText(): String =
    searchContext?.takeIf { it.isNotBlank() }?.let { "$it\n\n$userText" } ?: userText

/** One streamed piece of a reply.
 *
 * The contract: [Text] chunks carry the **cumulative** text so far (the UI
 * replaces the streaming bubble content); [Choices] delivers the Game
 * Maker's tappable options as structured data instead of fragile parsed
 * text; [Image] announces an illustrated/generated image card. */
sealed class GenerateChunk {
    data class Text(val text: String) : GenerateChunk()
    data class Choices(val choices: List<String>) : GenerateChunk()
    data class Image(val assetOrPath: String) : GenerateChunk()
    data class Error(val message: String) : GenerateChunk()
    data object Done : GenerateChunk()
}

/**
 * The one contract every brain implements: the built-in demo engine, the
 * on-device LiteRT-LM engine, and the cloud API adapters. The UI and
 * ViewModel only ever talk to this interface — swapping engines never
 * touches a screen.
 */
interface InferenceEngine {
    val id: String

    fun capabilities(model: AiModel?): ModelCapabilities

    /** Prepares the engine for [model]. Cheap for API engines (validation);
     * potentially slow (seconds) for on-device models — never call on the
     * main thread. */
    suspend fun load(model: AiModel?): AppResult<Unit>

    fun generate(request: GenerateRequest): Flow<GenerateChunk>

    /** Generates (or illustrates) an image for [prompt]; returns a bundled
     *  artwork name or an absolute file path. Engines without image support
     *  return an explicit [AppError.Unsupported] — never a fake success. */
    suspend fun generateImage(model: AiModel?, prompt: String): AppResult<String> =
        AppResult.Err(
            com.personalai.app.domain.AppError.Unsupported(
                com.personalai.app.domain.L10n.t("feature.imageGeneration")
            )
        )

    suspend fun unload()
}
