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
 * Real streaming adapter for the Google Gemini generateContent API
 * (`POST {baseUrl}/v1beta/models/{model}:streamGenerateContent?alt=sse`).
 *
 * Wire format notes (from the public Gemini API docs):
 * - Auth: `x-goog-api-key` header (never in the URL, where logs would eat it).
 * - System prompt is a top-level `system_instruction` — native.
 * - Roles are "user"/"model" (not "assistant").
 * - With `alt=sse` the response is server-sent events; each data line is a
 *   full GenerateContentResponse and text arrives in
 *   `candidates[0].content.parts[].text` — cumulative text is accumulated
 *   from the deltas.
 */
class GeminiEngine : InferenceEngine {
    override val id: String = "gemini"

    override fun capabilities(model: AiModel?): ModelCapabilities =
        (model?.capabilities ?: ModelCapabilities()).copy(text = true)

    override suspend fun load(model: AiModel?): AppResult<Unit> {
        val m = model ?: return AppResult.Err(AppError.EngineNotReady())
        if (m.baseUrl.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Gemini model has no base URL yet. Edit it in Model Manager."))
        }
        if (m.remoteModelName.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Gemini model has no model name yet. Edit it in Model Manager."))
        }
        if (m.apiKey.isNullOrBlank()) {
            return AppResult.Err(AppError.Validation("This Gemini model has no API key yet. Edit it in Model Manager."))
        }
        return AppResult.Ok(Unit)
    }

    override fun generate(request: GenerateRequest): Flow<GenerateChunk> = flow {
        val model = request.model
        if (model == null) {
            emit(GenerateChunk.Error("This persona isn't linked to a Gemini model yet."))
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
            if (base.endsWith("/v1beta")) "$base/models/${model.remoteModelName}:streamGenerateContent?alt=sse"
            else "$base/v1beta/models/${model.remoteModelName}:streamGenerateContent?alt=sse"

        fun parts(text: String) = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))

        val body = JSONObject().apply {
            if (request.systemPrompt.isNotBlank()) {
                put("system_instruction", parts(request.systemPrompt))
            }
            put("contents", JSONArray().apply {
                historyWithoutCurrentTurn(request).forEach { turn ->
                    put(
                        JSONObject()
                            .put("role", if (turn.isUser) "user" else "model")
                            .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    )
                }
                put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", request.currentTurnText())))
                )
            })
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", model.temperature)
                    .put("topP", model.topP)
                    .put("topK", model.topK)
                    .put("maxOutputTokens", model.contextSize.coerceIn(256, 8192))
            )
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", model.apiKey)
            }
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code !in 200..299) {
                emit(GenerateChunk.Error(httpError("Gemini", code, connection)))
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
                    val textParts = event.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                    var delta = ""
                    if (textParts != null) {
                        for (i in 0 until textParts.length()) {
                            delta += textParts.optJSONObject(i)?.optString("text", "") ?: ""
                        }
                    }
                    if (delta.isNotEmpty()) {
                        full.append(delta)
                        emit(GenerateChunk.Text(full.toString()))
                    }
                }
            }
            finishReply(request, full.toString())
        } catch (e: Exception) {
            emit(GenerateChunk.Error("Gemini request failed: ${e.message ?: e.javaClass.simpleName}"))
            emit(GenerateChunk.Done)
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun unload() = Unit
}
