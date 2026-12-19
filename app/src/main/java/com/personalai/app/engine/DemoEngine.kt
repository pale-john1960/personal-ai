package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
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
            return AppResult.Err(com.personalai.app.domain.AppError.Validation("Describe the image you want first."))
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
            return Reply(
                "I can see you attached an image. The demo engine can't actually view " +
                    "pictures — link a vision model (like Gemma 4 E2B/E4B from Get a Model) " +
                    "and I'll really see it."
            )
        }
        val input = request.userText.trim()
        return when (request.scenarioId) {
            Scenario.STORYTELLER_ID -> storyReply(request)
            Scenario.GAME_MAKER_ID -> gameReply(request, input)
            Scenario.COMPANION_ID -> companionReply(request, input)
            else -> generalReply(input)
        }
    }

    private fun generalReply(input: String): Reply = Reply(
        "Here's how I'd approach \"${input.take(80)}\": start with the core idea, " +
            "break it into small steps, and check each one as you go. " +
            "(This is the demo engine — link a real model in Model Manager and this " +
            "persona will answer with it; everything else stays the same.)"
    )

    private fun companionReply(request: GenerateRequest, input: String): Reply {
        val turns = request.history.count { !it.isUser }
        return when (turns % 3) {
            0 -> Reply(
                "Thank you for sharing that with me. I'm here, and I'm listening — " +
                    "tell me a little more about \"${input.take(60)}\" and how it made you feel."
            )
            1 -> Reply(
                "That makes a lot of sense. It sounds like it mattered to you — and it's okay " +
                    "to feel whatever you're feeling about it. I'm curious: what would feel " +
                    "like a good next step for you?"
            )
            else -> Reply(
                "I really enjoy talking with you. Whatever else is going on today, " +
                    "I hope you remember that you're allowed to take things one moment at a time."
            )
        }
    }

    private fun storyReply(request: GenerateRequest): Reply {
        val turns = request.history.count { !it.isUser }
        return when (turns % 3) {
            0 -> Reply(
                "The mapmaker turned the small brass handle — and the door in the oak " +
                    "opened onto a staircase spiralling down into warm, golden light, " +
                    "with the faint sound of a river far below. She took a breath, " +
                    "lifted her lantern, and stepped inside…",
                imageAsset = "story_forest_bridge.webp",
            )
            1 -> Reply(
                "Halfway down, the staircase ended at a landing where fireflies drifted " +
                    "like slow sparks. On the wall, someone had carved a single sentence: " +
                    "\"Every map is a promise.\" Below it, two paths led on into the dark…"
            )
            else -> Reply(
                "She chose the left-hand path, and the walls began to shine with thin " +
                    "veins of silver — an old map, drawn in the stone itself, marking " +
                    "every place the river had ever been. Somewhere ahead, water was singing."
            )
        }
    }

    private fun gameReply(request: GenerateRequest, input: String): Reply {
        val step = request.history.count { !it.isUser }
        return when (step % 3) {
            0 -> Reply(
                "You pocket the brass key. The wheel creaks as the airship banks gently " +
                    "toward a lighthouse floating among the clouds, its lamp blinking in " +
                    "a slow, deliberate pattern — almost like a signal.",
                choices = listOf(
                    "Steer toward the lighthouse",
                    "Search the captain's cabin",
                    "Climb the mast to look around",
                ),
            )
            1 -> Reply(
                "The wind picks up, carrying the smell of rain. Below the clouds you glimpse " +
                    "dark water and the pale shapes of sails. A gull lands on the rail, " +
                    "watches you with one bright eye, and drops a tiny rolled-up chart.",
                choices = listOf(
                    "Unroll the chart",
                    "Offer the gull a biscuit",
                    "Ring the ship's bell",
                ),
            )
            else -> Reply(
                "Your action — \"${input.take(50)}\" — sends the airship humming through " +
                    "the silver clouds. Ahead, the sky opens like the first page of a " +
                    "brand-new book, and far below, a city of lanterns is waking up.",
                choices = listOf(
                    "Descend toward the lantern city",
                    "Follow the chart's red line",
                    "Rest until dawn",
                ),
            )
        }
    }
}
