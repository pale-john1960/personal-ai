package com.personalai.app.data

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.Chat
import com.personalai.app.domain.MemoryItem
import com.personalai.app.domain.Message
import com.personalai.app.domain.Persona
import com.personalai.app.domain.Scenario
import com.personalai.app.engine.Turn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * One facade over the Room DAOs. All work happens on Dispatchers.IO; every
 * operation that can fail returns [AppResult] instead of throwing.
 * Deleting a model that personas still use is blocked ([AppError.ModelInUse])
 * — the UI re-points personas instead of orphaning them.
 */
class Repository(private val db: AppDatabase) {
    private val models = db.modelDao()
    private val personas = db.personaDao()
    private val chats = db.chatDao()
    private val messages = db.messageDao()
    private val memories = db.memoryDao()
    private val scenarios = db.scenarioDao()

    /** Attachment folders are removed alongside their chat. */
    var attachmentsRoot: java.io.File? = null

    // --- Models ------------------------------------------------------------

    fun observeModels(): Flow<List<AiModel>> =
        models.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun model(id: Long): AiModel? = withContext(Dispatchers.IO) {
        models.byId(id)?.toDomain()
    }

    suspend fun saveModel(model: AiModel): AppResult<AiModel> = withContext(Dispatchers.IO) {
        appResult {
            val entity = ModelEntity.from(model)
            val id = if (model.id == 0L) models.insert(entity) else { models.update(entity); model.id }
            model.copy(id = id)
        }
    }

    suspend fun deleteModel(model: AiModel): AppResult<Unit> = withContext(Dispatchers.IO) {
        val inUse = personas.byModel(model.id)
        if (inUse.isNotEmpty()) {
            AppResult.Err(AppError.ModelInUse())
        } else {
            models.delete(ModelEntity.from(model))
            AppResult.Ok(Unit)
        }
    }

    // --- Personas ----------------------------------------------------------

    fun observePersonas(): Flow<List<Persona>> =
        personas.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun persona(id: Long): Persona? = withContext(Dispatchers.IO) {
        personas.byId(id)?.toDomain()
    }

    suspend fun savePersona(persona: Persona): AppResult<Persona> = withContext(Dispatchers.IO) {
        appResult {
            val name = persona.name.trim()
            if (name.isEmpty()) throw IllegalArgumentException("Give your AI a name first.")
            if (name.length > 40) throw IllegalArgumentException("Names are limited to 40 characters.")
            if (persona.description.length > 500) {
                throw IllegalArgumentException("Descriptions are limited to 500 characters.")
            }
            val entity = PersonaEntity.from(persona.copy(name = name))
            val id = if (persona.id == 0L) personas.insert(entity) else { personas.update(entity); persona.id }
            persona.copy(id = id, name = name)
        }
    }

    suspend fun deletePersona(persona: Persona): AppResult<Unit> = withContext(Dispatchers.IO) {
        appResult {
            // Delete every chat + message of this persona, its memories, then the persona.
            chats.allForPersona(persona.id).forEach { messages.deleteForChat(it.id) }
            chats.deleteForPersona(persona.id)
            memories.deleteForPersona(persona.id)
            personas.delete(PersonaEntity.from(persona))
            Unit
        }
    }

    // --- Chats & messages ----------------------------------------------------

    fun observeChats(): Flow<List<Chat>> =
        chats.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMessages(chatId: Long): Flow<List<Message>> =
        messages.observeForChat(chatId).map { list -> list.map { it.toDomain() } }

    suspend fun chat(chatId: Long): Chat? = withContext(Dispatchers.IO) {
        chats.byId(chatId)?.toDomain()
    }

    suspend fun messagesFor(chatId: Long): List<Message> = withContext(Dispatchers.IO) {
        messages.forChat(chatId).map { it.toDomain() }
    }

    suspend fun lastMessage(chatId: Long): Message? = withContext(Dispatchers.IO) {
        messages.lastInChat(chatId)?.toDomain()
    }

    suspend fun historyTurns(chatId: Long): List<Turn> = messagesFor(chatId)
        .filter { it.kind == com.personalai.app.domain.MessageKind.NORMAL }
        .map { Turn(isUser = it.role == com.personalai.app.domain.MessageRole.USER, text = it.text) }

    suspend fun createChat(persona: Persona, title: String? = null): Long =
        withContext(Dispatchers.IO) {
            chats.insert(
                ChatEntity.from(
                    Chat(
                        personaId = persona.id,
                        title = title ?: persona.name,
                    )
                )
            )
        }

    suspend fun openChatFor(persona: Persona): Long = withContext(Dispatchers.IO) {
        val existing = chats.latestForPersona(persona.id)
        existing?.id ?: createChat(persona)
    }

    suspend fun addMessage(message: Message): Long = withContext(Dispatchers.IO) {
        val id = messages.insert(MessageEntity.from(message))
        chats.byId(message.chatId)?.let {
            chats.update(
                it.copy(
                    lastMessageAt = message.createdAt,
                    lastMessagePreview = message.text.take(80),
                )
            )
        }
        id
    }

    suspend fun updateChat(chat: Chat) = withContext(Dispatchers.IO) {
        chats.update(ChatEntity.from(chat))
    }

    suspend fun deleteChat(chatId: Long) = withContext(Dispatchers.IO) {
        messages.deleteForChat(chatId)
        chats.delete(chatId)
        attachmentsRoot?.let { root -> java.io.File(root, chatId.toString()).deleteRecursively() }
    }

    suspend fun deleteMessage(message: Message) = withContext(Dispatchers.IO) {
        messages.delete(message.id)
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        attachmentsRoot?.deleteRecursively()
    }

    // --- Scenarios (Scenario Maker) -----------------------------------------

    fun observeScenarios(): Flow<List<Scenario>> =
        scenarios.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveScenario(scenario: Scenario): AppResult<Scenario> = withContext(Dispatchers.IO) {
        appResult {
            val title = scenario.title.trim()
            if (title.isEmpty()) throw IllegalArgumentException("Give the scenario a name.")
            if (scenario.framingPrompt.isBlank()) {
                throw IllegalArgumentException("Describe how the AI should behave.")
            }
            val id = scenario.id.ifBlank { java.util.UUID.randomUUID().toString() }
            scenarios.insert(
                ScenarioEntity.from(scenario.copy(id = id, title = title, builtin = false)),
            )
            scenario.copy(id = id, title = title, builtin = false)
        }
    }

    suspend fun deleteScenario(id: String) = withContext(Dispatchers.IO) {
        scenarios.delete(id)
    }

    // --- Memories ------------------------------------------------------------

    fun observeMemories(): Flow<List<MemoryItem>> =
        memories.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMemoriesFor(personaId: Long): Flow<List<MemoryItem>> =
        memories.observeForPersona(personaId).map { list -> list.map { it.toDomain() } }

    suspend fun addMemory(memory: MemoryItem): AppResult<MemoryItem> = withContext(Dispatchers.IO) {
        appResult {
            val text = memory.text.trim()
            if (text.isEmpty()) throw IllegalArgumentException("Memory text can't be empty.")
            if (text.length > 300) throw IllegalArgumentException("Memories are limited to 300 characters.")
            val id = memories.insert(MemoryEntity.from(memory.copy(text = text)))
            memory.copy(id = id, text = text)
        }
    }

    suspend fun deleteMemory(memory: MemoryItem) = withContext(Dispatchers.IO) {
        memories.delete(MemoryEntity.from(memory))
    }

    suspend fun resetMemories(personaId: Long? = null) = withContext(Dispatchers.IO) {
        if (personaId == null) memories.deleteAll() else memories.deleteForPersona(personaId)
    }

    private inline fun <T> appResult(block: () -> T): AppResult<T> = try {
        AppResult.Ok(block())
    } catch (e: IllegalArgumentException) {
        AppResult.Err(AppError.Validation(e.message ?: "Invalid input."))
    } catch (e: Exception) {
        AppResult.Err(AppError.Storage(e.message ?: e.javaClass.simpleName))
    }
}
