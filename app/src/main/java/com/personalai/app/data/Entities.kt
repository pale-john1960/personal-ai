package com.personalai.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.Chat
import com.personalai.app.domain.ChatDirection
import com.personalai.app.domain.MemoryItem
import com.personalai.app.domain.Message
import com.personalai.app.domain.MessageKind
import com.personalai.app.domain.MessageRole
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelFormat
import com.personalai.app.domain.ModelSource
import com.personalai.app.domain.Persona
import com.personalai.app.domain.ResponseLanguage
import com.personalai.app.domain.Scenario

/**
 * Room rows + mappers. Lists (traits, choices, capabilities) are stored as
 * "•"-delimited strings to keep the schema flat and export-friendly; the
 * separator never appears in normal typed text. Schema version 1.
 */

@Entity(tableName = "models")
data class ModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val source: String,
    val localPath: String?,
    /** [ModelFormat] name; `LITERT` for rows created before schema v5. */
    @ColumnInfo(defaultValue = "LITERT") val format: String,
    val baseUrl: String?,
    val remoteModelName: String?,
    val apiKey: String?,
    val contextSize: Int,
    val gpuLayers: String,
    val temperature: Double,
    val topK: Int,
    val topP: Double,
    @ColumnInfo(defaultValue = "12") val historyTurns: Int,
    /** "•"-delimited capability names that are ON. */
    val capabilities: String,
    val createdAt: Long,
) {
    fun toDomain(): AiModel = AiModel(
        id = id, name = name,
        source = runCatching { ModelSource.valueOf(source) }.getOrDefault(ModelSource.LOCAL),
        format = runCatching { ModelFormat.valueOf(format) }.getOrDefault(ModelFormat.LITERT),
        localPath = localPath, baseUrl = baseUrl, remoteModelName = remoteModelName,
        apiKey = apiKey, contextSize = contextSize, gpuLayers = gpuLayers,
        temperature = temperature, topK = topK, topP = topP,
        historyTurns = historyTurns,
        capabilities = capabilities.toCapabilities(),
        createdAt = createdAt,
    )

    companion object {
        fun from(m: AiModel): ModelEntity = ModelEntity(
            id = m.id, name = m.name, source = m.source.name,
            format = m.format.name,
            localPath = m.localPath, baseUrl = m.baseUrl, remoteModelName = m.remoteModelName,
            apiKey = m.apiKey, contextSize = m.contextSize, gpuLayers = m.gpuLayers,
            temperature = m.temperature, topK = m.topK, topP = m.topP,
            historyTurns = m.historyTurns,
            capabilities = m.capabilities.encode(), createdAt = m.createdAt,
        )
    }
}

private fun ModelCapabilities.encode(): String {
    val on = mutableListOf<String>()
    if (visionInput) on += "visionInput"
    if (imageGeneration) on += "imageGeneration"
    if (speechInput) on += "speechInput"
    if (speechOutput) on += "speechOutput"
    if (fileUpload) on += "fileUpload"
    if (webAccess) on += "webAccess"
    if (tools) on += "tools"
    return on.joinToString("•")
}

private fun String.toCapabilities(): ModelCapabilities {
    val set = split("•").filter { it.isNotBlank() }.toSet()
    return ModelCapabilities(
        text = true,
        visionInput = "visionInput" in set,
        imageGeneration = "imageGeneration" in set,
        speechInput = "speechInput" in set,
        speechOutput = "speechOutput" in set,
        fileUpload = "fileUpload" in set,
        webAccess = "webAccess" in set,
        tools = "tools" in set,
    )
}

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tagline: String,
    val description: String,
    val traits: String,
    val tone: String,
    val systemPrompt: String,
    val scenarioId: String,
    val modelId: Long?,
    val avatarAsset: String?,
    @ColumnInfo(defaultValue = "NULL") val backgroundAsset: String?,
    val greeting: String?,
    val isFavorite: Boolean,
    @ColumnInfo(defaultValue = "NULL") val scenarioPromptOverride: String?,
    @ColumnInfo(defaultValue = "USER") val responseLanguage: String,
    val createdAt: Long,
) {
    fun toDomain(): Persona = Persona(
        id = id, name = name, tagline = tagline, description = description,
        personalityTraits = traits.split("•").filter { it.isNotBlank() },
        tone = tone, systemPrompt = systemPrompt, scenarioId = scenarioId,
        modelId = modelId, avatarAsset = avatarAsset, backgroundAsset = backgroundAsset,
        greeting = greeting, isFavorite = isFavorite, createdAt = createdAt,
        scenarioPromptOverride = scenarioPromptOverride,
        responseLanguage = runCatching { ResponseLanguage.valueOf(responseLanguage) }
            .getOrDefault(ResponseLanguage.USER),
    )

    companion object {
        fun from(p: Persona): PersonaEntity = PersonaEntity(
            id = p.id, name = p.name, tagline = p.tagline, description = p.description,
            traits = p.personalityTraits.joinToString("•"),
            tone = p.tone, systemPrompt = p.systemPrompt, scenarioId = p.scenarioId,
            modelId = p.modelId, avatarAsset = p.avatarAsset, backgroundAsset = p.backgroundAsset,
            greeting = p.greeting, isFavorite = p.isFavorite, createdAt = p.createdAt,
            scenarioPromptOverride = p.scenarioPromptOverride,
            responseLanguage = p.responseLanguage.name,
        )
    }
}

@Entity(
    tableName = "chats",
    indices = [Index("personaId")],
)
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personaId: Long,
    val title: String,
    val directionOverride: String,
    val pinned: Boolean,
    val favorite: Boolean,
    val lastMessageAt: Long,
    val lastMessagePreview: String,
    val createdAt: Long,
) {
    fun toDomain(): Chat = Chat(
        id = id, personaId = personaId, title = title,
        directionOverride = runCatching { ChatDirection.valueOf(directionOverride) }
            .getOrDefault(ChatDirection.AUTO),
        pinned = pinned, favorite = favorite,
        lastMessageAt = lastMessageAt, lastMessagePreview = lastMessagePreview,
        createdAt = createdAt,
    )

    companion object {
        fun from(c: Chat): ChatEntity = ChatEntity(
            id = c.id, personaId = c.personaId, title = c.title,
            directionOverride = c.directionOverride.name,
            pinned = c.pinned, favorite = c.favorite,
            lastMessageAt = c.lastMessageAt, lastMessagePreview = c.lastMessagePreview,
            createdAt = c.createdAt,
        )
    }
}

@Entity(
    tableName = "messages",
    indices = [Index("chatId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val role: String,
    val text: String,
    val kind: String,
    val choices: String,
    val imageAsset: String?,
    @ColumnInfo(defaultValue = "NULL") val imagePaths: String?,
    val createdAt: Long,
) {
    fun toDomain(): Message = Message(
        id = id, chatId = chatId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.USER),
        text = text,
        kind = runCatching { MessageKind.valueOf(kind) }.getOrDefault(MessageKind.NORMAL),
        choices = choices.split("•").filter { it.isNotBlank() },
        imageAsset = imageAsset,
        imagePaths = imagePaths?.split("•")?.filter { it.isNotBlank() } ?: emptyList(),
        createdAt = createdAt,
    )

    companion object {
        fun from(m: Message): MessageEntity = MessageEntity(
            id = m.id, chatId = m.chatId, role = m.role.name, text = m.text,
            kind = m.kind.name, choices = m.choices.joinToString("•"),
            imageAsset = m.imageAsset,
            imagePaths = m.imagePaths.takeIf { it.isNotEmpty() }?.joinToString("•"),
            createdAt = m.createdAt,
        )
    }
}

@Entity(
    tableName = "memories",
    indices = [Index("personaId")],
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(defaultValue = "NULL") val personaId: Long?,
    val text: String,
    val createdAt: Long,
) {
    fun toDomain(): MemoryItem = MemoryItem(id = id, personaId = personaId, text = text, createdAt = createdAt)

    companion object {
        fun from(m: MemoryItem): MemoryEntity =
            MemoryEntity(id = m.id, personaId = m.personaId, text = m.text, createdAt = m.createdAt)
    }
}


@Entity(tableName = "scenarios")
data class ScenarioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tagline: String,
    val framingPrompt: String,
    val openingLine: String?,
    val createdAt: Long,
) {
    fun toDomain(): Scenario = Scenario(
        id = id, title = title, tagline = tagline, framingPrompt = framingPrompt,
        openingLine = openingLine, builtin = false,
    )

    companion object {
        fun from(s: Scenario): ScenarioEntity = ScenarioEntity(
            id = s.id, title = s.title, tagline = s.tagline,
            framingPrompt = s.framingPrompt, openingLine = s.openingLine,
            createdAt = System.currentTimeMillis(),
        )
    }
}
