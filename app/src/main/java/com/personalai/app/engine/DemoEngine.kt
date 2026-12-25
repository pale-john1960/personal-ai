package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.L10n
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.Scenario
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Deterministic, offline demo engine — the default brain. It implements the
 * real [InferenceEngine] contract (streaming, scenario awareness, structured
 * choices, illustrated story beats) so the whole app is explorable before
 * any real model is added, and so real engines slot in with zero UI changes.
 *
 * Honesty rule: the chat header always shows "Demo engine" while this brain
 * answers, and replies never pretend to be a live LLM.
 */
class DemoEngine : InferenceEngine {
    override val id: String = "demo"

    /** The demo brain supports everything that is app-side code: dictation
     *  and TTS are platform features, text-file attach is parsing, and the
     *  image card is a clearly-labelled placeholder. Web/tools need real
     *  integrations and stay off. */
    override fun capabilities(model: AiModel?): ModelCapabilities = ModelCapabilities(
        text = true,
        imageGeneration = true,
        speechInput = true,
        speechOutput = true,
        fileUpload = true,
    )

    override suspend fun load(model: AiModel?): AppResult<Unit> = AppResult.Ok(Unit)

    override suspend fun unload() = Unit

    /** Demo "image generation": returns a bundled theme illustration as a
     *  clearly-labelled placeholder so the image-card UI is explorable. */
    override suspend fun generateImage(model: AiModel?, prompt: String): AppResult<String> {
        val promptTrimmed = prompt.trim()
        if (promptTrimmed.isEmpty()) {
            return AppResult.Err(
                com.personalai.app.domain.AppError.Validation(L10n.t("engine.imagePromptFirst"))
            )
        }
        val art = listOf(
            "story_forest_bridge.webp",
            "welcome_sakura_night.webp",
            "theme_midnight_ocean.webp",
            "theme_persian_night.webp",
            "theme_sunset_desert.webp",
        )[(promptTrimmed.hashCode().let { if (it < 0) -it else it }) % 5]
        return AppResult.Ok(art)
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val reply = replyFor(request)
        // Stream word-by-word so the chat UI's streaming path is exercised
        // exactly as it will be with a real model.
        val words = reply.text.split(" ")
        val buffer = StringBuilder()
        for ((index, word) in words.withIndex()) {
            if (index > 0) buffer.append(' ')
            buffer.append(word)
            emit(GenerateChunk.Text(buffer.toString()))
            delay(16)
        }
        reply.imageAsset?.let { emit(GenerateChunk.Image(it)) }
        if (reply.choices.isNotEmpty()) emit(GenerateChunk.Choices(reply.choices))
        emit(GenerateChunk.Done)
    }

    internal data class Reply(
        val text: String,
        val choices: List<String> = emptyList(),
        val imageAsset: String? = null,
    )

    internal fun replyFor(request: GenerateRequest): Reply {
        if (request.imagePaths.isNotEmpty()) {
            return Reply(L10n.t("demo.visionNotice"))
        }
        val input = request.userText.trim()
        return when (request.scenarioId) {
            Scenario.STORYTELLER_ID -> storyReply(request)
            Scenario.GAME_MAKER_ID -> gameReply(request, input)
            Scenario.COMPANION_ID -> companionReply(request, input)
            else -> generalReply(input)
        }
    }

    private fun generalReply(input: String): Reply =
        Reply(L10n.t("demo.general", input.take(80)))

    private fun companionReply(request: GenerateRequest, input: String): Reply {
        val turns = request.history.count { !it.isUser }
        return when (turns % 3) {
            0 -> Reply(L10n.t("demo.companion1", input.take(60)))
            1 -> Reply(L10n.t("demo.companion2"))
            else -> Reply(L10n.t("demo.companion3"))
        }
    }

    private fun storyReply(request: GenerateRequest): Reply {
        val turns = request.history.count { !it.isUser }
        return when (turns % 3) {
            0 -> Reply(L10n.t("demo.story1"), imageAsset = "story_forest_bridge.webp")
            1 -> Reply(L10n.t("demo.story2"))
            else -> Reply(L10n.t("demo.story3"))
        }
    }

    private fun gameReply(request: GenerateRequest, input: String): Reply {
        val step = request.history.count { !it.isUser }
        return when (step % 3) {
            0 -> Reply(
                L10n.t("demo.game1"),
                choices = listOf(
                    L10n.t("demo.game1.choice1"),
                    L10n.t("demo.game1.choice2"),
                    L10n.t("demo.game1.choice3"),
                ),
            )
            1 -> Reply(
                L10n.t("demo.game2"),
                choices = listOf(
                    L10n.t("demo.game2.choice1"),
                    L10n.t("demo.game2.choice2"),
                    L10n.t("demo.game2.choice3"),
                ),
            )
            else -> Reply(
                L10n.t("demo.game3", input.take(50)),
                choices = listOf(
                    L10n.t("demo.game3.choice1"),
                    L10n.t("demo.game3.choice2"),
                    L10n.t("demo.game3.choice3"),
                ),
            )
        }
    }
}
