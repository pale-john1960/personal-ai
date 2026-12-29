package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.GameChoiceParser
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.Scenario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Real cloud inference for OpenAI-compatible providers
 * (`POST {baseUrl}/chat/completions`, streamed via server-sent events).
 * Covers "OpenAI Compatible API" and "Other API" — OpenAI itself plus the
 * many compatible gateways (OpenRouter, Together, local servers such as
 * LM Studio / Ollama's OpenAI endpoint…).
 *
 * No third-party HTTP/JSON dependencies: HttpURLConnection + Android's
 * built-in org.json. The API key is only ever sent to the model's own
 * base URL.
 */
class OpenAiApiEngine : InferenceEngine {
    override val id: String = "openai-compatible"

    override fun capabilities(model: AiModel?): ModelCapabilities =
        (model?.capabilities ?: ModelCapabilities()).copy(text = true)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        val m = model ?: return AppResult.Err(AppError.EngineNotReady())
        if (m.baseUrl.isNullOrBlank()) {
            return AppResult.Err(AppError.MissingBaseUrl())
        }
        if (m.remoteModelName.isNullOrBlank()) {
            return AppResult.Err(AppError.MissingModelName())
        }
        return AppResult.Ok(Unit)
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val model = request.model
        if (model == null) {
            emit(GenerateChunk.Error("This persona isn't linked to an API model yet.", AppError.NoModelLinked()))
            emit(GenerateChunk.Done)
            return@flow
        }
        when (val ready = load(model)) {
            is AppResult.Err -> {
                emit(GenerateChunk.Error(ready.error.userMessage, ready.error))
                emit(GenerateChunk.Done)
                return@flow
            }
            is AppResult.Ok -> Unit
        }

        val endpoint = model.baseUrl!!.trimEnd('/') + "/chat/completions"
        val body = JSONObject().apply {
            put("model", model.remoteModelName)
            put("stream", true)
            put("temperature", model.temperature)
            put("top_p", model.topP)
            put("messages", JSONArray().apply {
                if (request.systemPrompt.isNotBlank()) {
                    put(JSONObject().put("role", "system").put("content", request.systemPrompt))
                }
                historyWithoutCurrentTurn(request).forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "assistant")
                            .put("content", turn.text)
                    )
                }
                put(JSONObject().put("role", "user").put("content", withSearchContext(request.userText, request.searchContext)))
            })
        }

        var connection: HttpURLConnection? = null
        try {
            connection = open(endpoint, model.apiKey).apply {
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                emit(GenerateChunk.Error(httpError("The provider", code, connection), AppError.InferenceFailed(httpError("The provider", code, connection))))
                emit(GenerateChunk.Done)
                return@flow
            }
            // Server-sent events: lines of "data: {json}" ending with [DONE].
            val full = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val data = line!!.trim()
                    if (!data.startsWith("data:")) continue
                    val payload = data.removePrefix("data:").trim()
                    if (payload == "[DONE]") break
                    val delta = runCatching {
                        JSONObject(payload)
                            .optJSONArray("choices")
                            ?.optJSONObject(0)
                            ?.optJSONObject("delta")
                            ?.optString("content", "")
                    }.getOrNull() ?: continue
                    if (delta.isNotEmpty()) {
                        full.append(delta)
                        emit(GenerateChunk.Text(full.toString()))
                    }
                }
            }
            finishReply(request, full.toString())
        } catch (e: Exception) {
            emit(GenerateChunk.Error("API request failed: ${e.message ?: e.javaClass.simpleName}", AppError.InferenceFailed(e.message ?: e.javaClass.simpleName)))
            emit(GenerateChunk.Done)
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun unload() = Unit
}

/** Shared helpers for the streaming API adapters (no extra dependencies). */
internal fun historyWithoutCurrentTurn(request: GenerateRequest): List<Turn> =
    request.history.let { all ->
        if (all.isNotEmpty() && all.last().isUser && all.last().text == request.userText) {
            all.dropLast(1)
        } else {
            all
        }
    }

internal fun open(endpoint: String, apiKey: String?): HttpURLConnection =
    (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20_000
        readTimeout = 120_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        if (!apiKey.isNullOrBlank()) {
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
    }

internal fun httpError(provider: String, code: Int, connection: HttpURLConnection): String {
    val errorBody = runCatching {
        connection.errorStream?.bufferedReader()?.readText()?.take(300)
    }.getOrNull()
    return "$provider returned HTTP $code." + if (!errorBody.isNullOrBlank()) " $errorBody" else ""
}

/** Applies Game Maker choice parsing to a completed reply, then emits Done. */
internal suspend fun FlowCollector<GenerateChunk>.finishReply(
    request: GenerateRequest,
    text: String,
) {
    if (text.isBlank()) {
        emit(GenerateChunk.Error("The provider returned an empty reply.", AppError.EmptyReply()))
    } else if (request.scenarioId == Scenario.GAME_MAKER_ID) {
        val parsed = GameChoiceParser.parse(text)
        if (parsed.choices.isNotEmpty()) {
            if (parsed.text != text) emit(GenerateChunk.Text(parsed.text))
            emit(GenerateChunk.Choices(parsed.choices))
        }
    }
    emit(GenerateChunk.Done)
}
