package com.example.data.local

import com.example.core.security.KeystoreVault
import com.example.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class VavasiyaRepository(
    database: VavasiyaDatabase,
    val settingsStore: SettingsStore,
    val keyVault: KeystoreVault
) {
    private val chatDao = database.chatDao()
    private val memoryDao = database.memoryDao()
    private val projectFileDao = database.projectFileDao()
    private val documentNoteDao = database.documentNoteDao()
    private val reminderDao = database.reminderDao()

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow
    val sessionsFlow: Flow<List<ChatSessionEntity>> = chatDao.observeSessions()
    val messageCountFlow: Flow<Int> = chatDao.observeMessageCount()
    val memoriesFlow: Flow<List<MemoryEntity>> = memoryDao.observeAll()
    val projectFilesFlow: Flow<List<ProjectFileEntity>> = projectFileDao.observeAll()
    val documentNotesFlow: Flow<List<DocumentNoteEntity>> = documentNoteDao.observeAll()
    val remindersFlow: Flow<List<ReminderEntity>> = reminderDao.observeAll()

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId)

    suspend fun getOrCreateSession(isCompanion: Boolean, defaultTitle: String): ChatSessionEntity {
        val existing = chatDao.getLatestSession(isCompanion)
        if (existing != null) return existing
        val newId = chatDao.insertSession(
            ChatSessionEntity(title = defaultTitle, isCompanion = isCompanion)
        )
        return ChatSessionEntity(id = newId, title = defaultTitle, isCompanion = isCompanion)
    }

    suspend fun createSession(title: String, isCompanion: Boolean = false): Long {
        return chatDao.insertSession(
            ChatSessionEntity(title = title.ifBlank { "New Chat" }, isCompanion = isCompanion)
        )
    }

    suspend fun renameSession(sessionId: Long, title: String) {
        chatDao.updateSessionTitle(sessionId, title.take(48))
    }

    suspend fun addMessage(
        sessionId: Long,
        role: String,
        content: String,
        modelTag: String = "",
        attachmentLabel: String = ""
    ): Long {
        val id = chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                modelTag = modelTag,
                attachmentLabel = attachmentLabel
            )
        )
        chatDao.touchSession(sessionId)
        return id
    }

    suspend fun getMessagesOnce(sessionId: Long): List<ChatMessageEntity> =
        chatDao.getMessagesOnce(sessionId)

    suspend fun deleteSession(sessionId: Long) = chatDao.deleteSession(sessionId)
    suspend fun clearSessionMessages(sessionId: Long) = chatDao.clearSessionMessages(sessionId)

    suspend fun getActiveMemoriesOnce(): List<MemoryEntity> = memoryDao.getActiveOnce()
    suspend fun addMemory(fact: String, category: String): Long =
        memoryDao.insert(MemoryEntity(fact = fact.trim(), category = category))

    suspend fun updateMemory(memory: MemoryEntity) =
        memoryDao.update(memory.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteMemory(memory: MemoryEntity) = memoryDao.delete(memory)

    suspend fun saveProjectFile(
        name: String,
        type: String,
        language: String,
        content: String,
        existingId: Long = 0L
    ): Long {
        return projectFileDao.insert(
            ProjectFileEntity(
                id = existingId,
                name = name.trim(),
                type = type,
                language = language,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteProjectFile(file: ProjectFileEntity) = projectFileDao.delete(file)

    suspend fun saveDocumentNote(
        title: String,
        sourceType: String,
        prompt: String,
        analysis: String
    ): Long {
        return documentNoteDao.insert(
            DocumentNoteEntity(
                title = title.trim().ifEmpty { "Analysis" },
                sourceType = sourceType,
                prompt = prompt,
                analysis = analysis
            )
        )
    }

    suspend fun deleteDocumentNote(note: DocumentNoteEntity) = documentNoteDao.delete(note)

    suspend fun addReminder(title: String, timeLabel: String): Long =
        reminderDao.insert(ReminderEntity(title = title.trim(), timeLabel = timeLabel.trim()))

    suspend fun toggleReminder(reminder: ReminderEntity) =
        reminderDao.update(reminder.copy(isDone = !reminder.isDone))

    suspend fun deleteReminder(reminder: ReminderEntity) = reminderDao.delete(reminder)

    suspend fun saveOpenAiKey(key: String) {
        keyVault.saveSecret(KeystoreVault.KEY_OPENAI, key)
        settingsStore.bumpKeyRevision()
    }

    suspend fun saveClaudeKey(key: String) {
        keyVault.saveSecret(KeystoreVault.KEY_CLAUDE, key)
        settingsStore.bumpKeyRevision()
    }

    suspend fun exportAllDataAsJson(): String {
        val root = JSONObject()
        root.put("app", "Vavasiya AI")
        root.put("exportedAt", System.currentTimeMillis())

        val memArr = JSONArray()
        memoriesFlow.first().forEach { m ->
            memArr.put(
                JSONObject()
                    .put("fact", m.fact)
                    .put("category", m.category)
                    .put("active", m.isActive)
            )
        }
        root.put("memories", memArr)

        val fileArr = JSONArray()
        projectFilesFlow.first().forEach { f ->
            fileArr.put(
                JSONObject()
                    .put("name", f.name)
                    .put("type", f.type)
                    .put("language", f.language)
                    .put("content", f.content)
            )
        }
        root.put("projects", fileArr)

        val docArr = JSONArray()
        documentNotesFlow.first().forEach { d ->
            docArr.put(
                JSONObject()
                    .put("title", d.title)
                    .put("sourceType", d.sourceType)
                    .put("prompt", d.prompt)
                    .put("analysis", d.analysis)
            )
        }
        root.put("documents", docArr)

        return root.toString(2)
    }

    suspend fun clearAllUserData() {
        chatDao.deleteAllSessions()
        memoryDao.deleteAll()
        projectFileDao.deleteAll()
        documentNoteDao.deleteAll()
        reminderDao.deleteAll()
        keyVault.clearAll()
        settingsStore.clearPreferences()
    }
}
