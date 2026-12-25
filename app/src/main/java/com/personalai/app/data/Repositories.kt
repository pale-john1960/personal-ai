package com.personalai.app.data

import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppError
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.Chat
import com.personalai.app.domain.L10n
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

    // --- Scenarios ------------------------------------------------------------

    fun observeScenarios(): Flow<List<Scenario>> =
        scenarios.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun scenario(id: String): Scenario? = withContext(Dispatchers.IO) {
        scenarios.byId(id)?.toDomain() ?: Scenario.byId(id) // fall back to code catalogue
    }

    /** Seeds the built-in scenarios once (first run / after clear-all). */
    suspend fun seedScenariosIfEmpty() = withContext(Dispatchers.IO) {
        if (scenarios.count() > 0) return@withContext
        Scenario.ALL.forEach { scenarios.insert(ScenarioEntity.from(it, isBuiltIn = true)) }
    }

    /** Creates or updates a scenario. Built-ins are updated in place; new
     *  scenarios get a fresh unique id when [scenario.id] is blank. */
    suspend fun saveScenario(scenario: Scenario, isBuiltIn: Boolean = false): AppResult<Scenario> =
        withContext(Dispatchers.IO) {
            appResult {
                val id = scenario.id.ifBlank {
                    "custom_" + java.util.UUID.randomUUID().toString().take(8)
                }
                val title = scenario.title.trim()
                if (title.isEmpty()) throw IllegalArgumentException(L10n.t("validation.scenarioNameFirst"))
                if (title.length > 40) throw IllegalArgumentException(L10n.t("validation.scenarioNameLength"))
                if (scenario.framingPrompt.isBlank()) {
                    throw IllegalArgumentException(L10n.t("validation.scenarioPromptFirst"))
                }
                val builtIn = isBuiltIn || scenarios.byId(id)?.isBuiltIn == true
                val saved = scenario.copy(id = id, title = title)
                scenarios.insert(ScenarioEntity.from(saved, isBuiltIn = builtIn))
                saved
            }
        }

    /** Deletes a scenario (built-ins included is blocked); personas using it
     *  are re-pointed to the general scenario so nothing dangles. */
    suspend fun deleteScenario(id: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        appResult {
            val row = scenarios.byId(id)
            if (row == null) {
                // Not a DB row (code catalogue id) — only custom rows can go.
                if (Scenario.ALL.any { it.id == id }) {
                    throw IllegalArgumentException(L10n.t("validation.scenarioBuiltInNoDelete"))
                }
            } else if (row.isBuiltIn) {
                throw IllegalArgumentException(L10n.t("validation.scenarioBuiltInNoDelete"))
            }
            scenarios.delete(id)
            personas.allForScenario(id).forEach {
                personas.update(it.copy(scenarioId = Scenario.GENERAL_ID))
            }
            Unit
        }
    }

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
            if (name.isEmpty()) throw IllegalArgumentException(L10n.t("validation.personaNameFirst"))
            if (name.length > 40) throw IllegalArgumentException(L10n.t("validation.personaNameLength"))
            if (persona.description.length > 500) {
                throw IllegalArgumentException(L10n.t("validation.personaDescriptionLength"))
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
    }

    suspend fun deleteMessage(message: Message) = withContext(Dispatchers.IO) {
        messages.delete(message.id)
    }

    /** Rewrites one message row in place (seed re-localization). */
    suspend fun updateMessage(message: Message) = withContext(Dispatchers.IO) {
        messages.update(com.personalai.app.data.MessageEntity.from(message))
        chats.byId(message.chatId)?.let { chat ->
            // Keep the denormalized preview in sync with the last message.
            val last = messages.lastInChat(message.chatId)
            if (last != null && last.id == message.id) {
                chats.update(chat.copy(lastMessagePreview = message.text.take(80)))
            }
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
    }

    // --- Memories ------------------------------------------------------------

    fun observeMemories(): Flow<List<MemoryItem>> =
        memories.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMemoriesFor(personaId: Long): Flow<List<MemoryItem>> =
        memories.observeForPersona(personaId).map { list -> list.map { it.toDomain() } }

    suspend fun addMemory(memory: MemoryItem): AppResult<MemoryItem> = withContext(Dispatchers.IO) {
        appResult {
            val text = memory.text.trim()
            if (text.isEmpty()) throw IllegalArgumentException(L10n.t("validation.memoryEmpty"))
            if (text.length > 300) throw IllegalArgumentException(L10n.t("validation.memoryLength"))
            val id = memories.insert(MemoryEntity.from(memory.copy(text = text)))
            memory.copy(id = id, text = text)
        }
    }

    /** Rewrites one memory row in place (seed re-localization). */
    suspend fun updateMemory(memory: MemoryItem) = withContext(Dispatchers.IO) {
        memories.update(MemoryEntity.from(memory))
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
        AppResult.Err(AppError.Validation(e.message ?: L10n.t("validation.invalid")))
    } catch (e: Exception) {
        AppResult.Err(AppError.Storage(e.message ?: e.javaClass.simpleName))
    }
}
