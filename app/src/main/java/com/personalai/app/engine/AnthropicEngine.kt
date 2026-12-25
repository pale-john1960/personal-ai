package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.ModelCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Real streaming adapter for the Anthropic Messages API
 * (`POST {baseUrl}/v1/messages`, `stream: true`, SSE).
 *
 * Wire format notes (from the public Messages API docs):
 * - Auth: `x-api-key` header + `anthropic-version: 2023-06-01`.
 * - System prompt is a top-level `system` field — native, not smuggled
 *   into the first user turn.
 * - SSE data lines carry events; text arrives as
 *   `content_block_delta` → `delta.text_delta`; `message_stop` ends it.
 *
 * HttpURLConnection + org.json only, like the OpenAI adapter.
 */
class AnthropicEngine : InferenceEngine {
    override val id: String = "anthropic"

    override fun capabilities(model: AiModel?): ModelCapabilities =
        (model?.capabilities ?: ModelCapabilities()).copy(text = true)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        val m = model ?: return AppResult.Err(AppError.EngineNotReady())
        if (m.baseUrl.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Anthropic model has no base URL yet. Edit it in Model Manager."))
        }
        if (m.remoteModelName.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Anthropic model has no model name yet. Edit it in Model Manager."))
        }
        if (m.apiKey.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Anthropic model has no API key yet. Edit it in Model Manager."))
        }
        return AppResult.Ok(Unit)
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val model = request.model
        if (model == null) {
            emit(GenerateChunk.Error("This persona isn't linked to an Anthropic model yet."))
            emit(GenerateChunk.Done)
            return@flow
        }
        when (val ready = load(model)) {
            is AppResult.Err -> {
                emit(GenerateChunk.Error(ready.error.userMessage))
                emit(GenerateChunk.Done)
                return@flow
            }
            is AppResult.Ok -> Unit
        }

        val base = model.baseUrl!!.trimEnd('/')
        val endpoint =
            if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"

        val body = JSONObject().apply {
            put("model", model.remoteModelName)
            put("max_tokens", model.contextSize.coerceIn(256, 8192))
            put("stream", true)
            put("temperature", model.temperature)
            put("top_p", model.topP)
            put("top_k", model.topK)
            if (request.systemPrompt.isNotBlank()) put("system", request.systemPrompt)
            put("messages", JSONArray().apply {
                historyWithoutCurrentTurn(request).forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "assistant")
                            .put("content", turn.text)
                    )
                }
                put(JSONObject().put("role", "user").put("content", request.currentTurnText()))
            })
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", model.apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
            }
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code !in 200..299) {
                emit(GenerateChunk.Error(httpError("Anthropic", code, connection)))
                emit(GenerateChunk.Done)
                return@flow
            }
            val full = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val data = line!!.trim()
                    if (!data.startsWith("data:")) continue
                    val payload = data.removePrefix("data:").trim()
                    val event = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    when (event.optString("type")) {
                        "content_block_delta" -> {
                            val delta = event.optJSONObject("delta")?.optString("text", "") ?: ""
                            if (delta.isNotEmpty()) {
                                full.append(delta)
                                emit(GenerateChunk.Text(full.toString()))
                            }
                        }
                        "error" -> {
                            val message = event.optJSONObject("error")?.optString("message")
                                ?: "The provider reported a streaming error."
                            emit(GenerateChunk.Error("Anthropic error: $message"))
                        }
                        "message_stop" -> return@use
                    }
                }
            }
            finishReply(request, full.toString())
        } catch (e: Exception) {
            emit(GenerateChunk.Error("Anthropic request failed: ${e.message ?: e.javaClass.simpleName}"))
            emit(GenerateChunk.Done)
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun unload() = Unit
}
