package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.device.AndroidControlManager
import com.example.core.security.KeystoreVault
import com.example.core.service.FloatingAssistantService
import com.example.core.voice.VoiceManager
import com.example.data.ai.VavasiyaAiEngine
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.DocumentNoteEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SettingsStore
import com.example.data.local.VavasiyaDatabase
import com.example.data.local.VavasiyaRepository
import com.example.data.model.AiProvider
import com.example.data.model.AiTaskState
import com.example.data.model.AppLaunchInfo
import com.example.data.model.AppSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.AvatarPalette
import com.example.data.model.AvatarStyle
import com.example.data.model.CodeLanguage
import com.example.data.model.CompanionPersonality
import com.example.data.model.DeviceTelemetry
import com.example.data.model.LanguageMode
import com.example.data.model.PendingDeviceAction
import com.example.data.model.VoiceOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.min

private const val TAG = "VavasiyaViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class VavasiyaViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val vault = KeystoreVault(application)
    private val database = VavasiyaDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application, vault)
    val repository = VavasiyaRepository(database, settingsStore, vault)
    val aiEngine = VavasiyaAiEngine(vault)
    val controls = AndroidControlManager(application)
    val voice = VoiceManager(application)

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val sessions: StateFlow<List<ChatSessionEntity>> = repository.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalMessageCount: StateFlow<Int> = repository.messageCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val memories: StateFlow<List<MemoryEntity>> = repository.memoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectFiles: StateFlow<List<ProjectFileEntity>> = repository.projectFilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documentNotes: StateFlow<List<DocumentNoteEntity>> = repository.documentNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.remindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isFloatingRunning: StateFlow<Boolean> = FloatingAssistantService.isRunning
    val isListening: StateFlow<Boolean> = voice.isListening
    val isSpeaking: StateFlow<Boolean> = voice.isSpeaking
    val audioLevel: StateFlow<Float> = voice.audioLevel
    val partialTranscript: StateFlow<String> = voice.partialTranscript
    val voiceStatus: StateFlow<String> = voice.voiceStatus
    val availableVoices: StateFlow<List<VoiceOption>> = voice.availableVoices

    private val _activeSessionId = MutableStateFlow(0L)
    val activeSessionId: StateFlow<Long> = _activeSessionId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { id ->
            if (id == 0L) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val chatTaskState: StateFlow<AiTaskState> = _chatTaskState.asStateFlow()

    private val _companionTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val companionTaskState: StateFlow<AiTaskState> = _companionTaskState.asStateFlow()

    private val _voiceReplyState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val voiceReplyState: StateFlow<AiTaskState> = _voiceReplyState.asStateFlow()

    private val _codingTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val codingTaskState: StateFlow<AiTaskState> = _codingTaskState.asStateFlow()

    private val _websiteTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val websiteTaskState: StateFlow<AiTaskState> = _websiteTaskState.asStateFlow()

    private val _documentTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val documentTaskState: StateFlow<AiTaskState> = _documentTaskState.asStateFlow()

    private val _connectionTestState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val connectionTestState: StateFlow<AiTaskState> = _connectionTestState.asStateFlow()

    private val _avatarEmotionOverride = MutableStateFlow<AvatarEmotion?>(null)
    val avatarEmotionOverride: StateFlow<AvatarEmotion?> = _avatarEmotionOverride.asStateFlow()

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppLaunchInfo>>(emptyList())
    val installedApps: StateFlow<List<AppLaunchInfo>> = _installedApps.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingDeviceAction?>(null)
    val pendingAction: StateFlow<PendingDeviceAction?> = _pendingAction.asStateFlow()

    private val _generatedCode = MutableStateFlow("")
    val generatedCode: StateFlow<String> = _generatedCode.asStateFlow()

    private val _generatedWebsiteHtml = MutableStateFlow(DEFAULT_PREVIEW_HTML)
    val generatedWebsiteHtml: StateFlow<String> = _generatedWebsiteHtml.asStateFlow()

    private val _lastVoiceTranscript = MutableStateFlow("")
    val lastVoiceTranscript: StateFlow<String> = _lastVoiceTranscript.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var activeChatJob: Job? = null

    init {
        refreshTelemetry()
        loadInstalledApps()
        viewModelScope.launch {
            try {
                val session = repository.getOrCreateSession(isCompanion = false, defaultTitle = "Main Chat")
                _activeSessionId.value = session.id
            } catch (e: Exception) {
                Log.e(TAG, "Initial session creation failed", e)
            }
        }
    }

    fun emitMessage(text: String) {
        _snackbarEvents.tryEmit(text)
    }

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _telemetry.value = controls.getDeviceTelemetry()
            } catch (e: Exception) {
                Log.w(TAG, "Telemetry refresh error", e)
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = controls.getLaunchableApps()
        }
    }

    fun setPendingAction(action: PendingDeviceAction?) {
        _pendingAction.value = action
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        when (action) {
            is PendingDeviceAction.CallNumber -> {
                val ok = controls.openDialer(action.phoneNumber)
                emitMessage(if (ok) "Dialer opened for ${action.displayLabel}" else "Unable to open dialer")
            }

            is PendingDeviceAction.SendSms -> {
                val ok = controls.openSmsComposer(action.phoneNumber, action.message)
                emitMessage(if (ok) "SMS composer ready" else "Unable to open SMS app")
            }

            is PendingDeviceAction.DeleteAllData -> {
                viewModelScope.launch {
                    try {
                        repository.clearAllUserData()
                        val newSession = repository.getOrCreateSession(false, "Main Chat")
                        _activeSessionId.value = newSession.id
                        _chatTaskState.value = AiTaskState.Idle
                        _generatedCode.value = ""
                        _generatedWebsiteHtml.value = DEFAULT_PREVIEW_HTML
                        emitMessage("All local data cleared securely.")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed clearing data", e)
                        emitMessage("Could not clear all data.")
                    }
                }
            }
        }
    }

    // ---- Session & Chat ----

    fun selectSession(sessionId: Long) {
        _activeSessionId.value = sessionId
        _chatTaskState.value = AiTaskState.Idle
    }

    fun createNewChatSession(title: String = "New Chat") {
        viewModelScope.launch {
            val id = repository.createSession(title, isCompanion = false)
            _activeSessionId.value = id
            _chatTaskState.value = AiTaskState.Idle
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                val replacement = repository.getOrCreateSession(false, "Main Chat")
                _activeSessionId.value = replacement.id
            }
        }
    }

    fun clearActiveChat() {
        val sid = _activeSessionId.value
        if (sid == 0L) return
        viewModelScope.launch {
            repository.clearSessionMessages(sid)
            _chatTaskState.value = AiTaskState.Idle
            emitMessage("Chat cleared")
        }
    }

    fun stopActiveGeneration() {
        activeChatJob?.cancel()
        activeChatJob = null
        _chatTaskState.value = AiTaskState.Idle
        voice.stopSpeaking()
    }

    fun sendChatMessage(
        text: String,
        attachedImageUri: Uri? = null,
        isCompanionContext: Boolean = false
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && attachedImageUri == null) return
        val prompt = trimmed.ifEmpty { "Please analyze this image carefully." }

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            val currentSettings = settings.value
            val sid = if (_activeSessionId.value == 0L) {
                val created = repository.getOrCreateSession(isCompanionContext, "Main Chat")
                _activeSessionId.value = created.id
                created.id
            } else {
                _activeSessionId.value
            }

            // First check local real Android device commands (YouTube, WhatsApp, battery, alarm, calc)
            if (attachedImageUri == null) {
                val cmd = controls.tryExecuteNaturalCommand(prompt)
                if (cmd.handled) {
                    if (currentSettings.saveHistory) {
                        repository.addMessage(sid, "user", prompt)
                        repository.addMessage(sid, "model", cmd.replyText, modelTag = "Device Action")
                    }
                    if (cmd.pendingAction != null) {
                        _pendingAction.value = cmd.pendingAction
                    }
                    _chatTaskState.value = AiTaskState.Success(cmd.replyText, "Device Action")
                    if (currentSettings.autoSpeakReplies) {
                        voice.speak(cmd.replyText, currentSettings)
                    }
                    return@launch
                }
            }

            val existingHistory = repository.getMessagesOnce(sid)
            if (currentSettings.saveHistory) {
                repository.addMessage(
                    sessionId = sid,
                    role = "user",
                    content = prompt,
                    attachmentLabel = if (attachedImageUri != null) "Image attached" else ""
                )
                if (existingHistory.isEmpty()) {
                    repository.renameSession(sid, prompt.take(36))
                }
            }

            _chatTaskState.value = AiTaskState.Loading
            try {
                val bitmap = attachedImageUri?.let { decodeSampledBitmap(it, 1280) }
                val mems = if (currentSettings.memoryEnabled) repository.getActiveMemoriesOnce() else emptyList()
                val info = withContext(Dispatchers.IO) { controls.getDeviceTelemetry() }
                _telemetry.value = info

                if (!info.isOnline && currentSettings.hybridOfflineMode) {
                    val offlineReply = buildOfflineHybridReply(prompt, mems, info)
                    if (currentSettings.saveHistory) {
                        repository.addMessage(sid, "model", offlineReply, modelTag = "Offline Hybrid")
                    }
                    _chatTaskState.value = AiTaskState.Success(offlineReply, "Offline Hybrid")
                    if (currentSettings.autoSpeakReplies) voice.speak(offlineReply, currentSettings)
                    return@launch
                }

                val result = aiEngine.streamChat(
                    userPrompt = prompt,
                    history = existingHistory,
                    settings = currentSettings,
                    memories = mems,
                    isCompanionMode = isCompanionContext,
                    attachedBitmap = bitmap,
                    onDelta = { partial ->
                        _chatTaskState.value = AiTaskState.Streaming(partial)
                    }
                )

                if (currentSettings.saveHistory) {
                    repository.addMessage(sid, "model", result.text, modelTag = result.modelLabel)
                }
                _chatTaskState.value = AiTaskState.Success(result.text, result.modelLabel)
                if (currentSettings.autoSpeakReplies) {
                    voice.speak(result.text, currentSettings)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatTaskState.value = AiTaskState.Error("Request timed out. Please check your internet and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate AI response.")
            }
        }
    }

    // ---- Voice Assistant Mode ----

    fun startVoiceCapture() {
        val localeTag = settings.value.languageMode.speechLocaleTag
        voice.startListening(localeTag) { transcript ->
            _lastVoiceTranscript.value = transcript
            handleVoiceQuery(transcript)
        }
    }

    fun stopVoiceCapture() {
        voice.stopListening()
    }

    fun handleVoiceQuery(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        _lastVoiceTranscript.value = clean

        viewModelScope.launch {
            val currentSettings = settings.value
            val cmd = controls.tryExecuteNaturalCommand(clean)
            if (cmd.handled) {
                if (cmd.pendingAction != null) _pendingAction.value = cmd.pendingAction
                _voiceReplyState.value = AiTaskState.Success(cmd.replyText, "Device Action")
                voice.speak(cmd.replyText, currentSettings)
                return@launch
            }

            _voiceReplyState.value = AiTaskState.Loading
            try {
                val mems = if (currentSettings.memoryEnabled) repository.getActiveMemoriesOnce() else emptyList()
                val system = aiEngine.buildSystemInstruction(
                    settings = currentSettings,
                    memories = mems,
                    isCompanionMode = currentSettings.companionEnabled,
                    extraRolePrompt = "Keep your reply concise (2-4 natural spoken sentences) and friendly for voice playback."
                )
                val result = aiEngine.streamSinglePrompt(
                    prompt = clean,
                    systemInstruction = system,
                    settings = currentSettings,
                    onDelta = { partial ->
                        _voiceReplyState.value = AiTaskState.Streaming(partial)
                    }
                )
                _voiceReplyState.value = AiTaskState.Success(result.text, result.modelLabel)
                voice.speak(result.text, currentSettings)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI timed out", e)
                _voiceReplyState.value = AiTaskState.Error("Voice response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI failed", e)
                _voiceReplyState.value = AiTaskState.Error(e.localizedMessage ?: "Voice AI failed.")
            }
        }
    }

    // ---- Companion Mode ----

    fun runCompanionPrompt(prompt: String, speakOut: Boolean = true) {
        viewModelScope.launch {
            val currentSettings = settings.value
            if (!currentSettings.companionEnabled) {
                _companionTaskState.value = AiTaskState.Error("Companion Mode is turned OFF. Enable it above to chat.")
                return@launch
            }
            _companionTaskState.value = AiTaskState.Loading
            try {
                val mems = if (currentSettings.memoryEnabled) repository.getActiveMemoriesOnce() else emptyList()
                val system = aiEngine.buildSystemInstruction(
                    settings = currentSettings,
                    memories = mems,
                    isCompanionMode = true
                )
                val result = aiEngine.streamSinglePrompt(
                    prompt = prompt,
                    systemInstruction = system,
                    settings = currentSettings,
                    onDelta = { partial ->
                        _companionTaskState.value = AiTaskState.Streaming(partial)
                    }
                )
                _companionTaskState.value = AiTaskState.Success(result.text, result.modelLabel)
                if (speakOut) voice.speak(result.text, currentSettings)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Companion timed out", e)
                _companionTaskState.value = AiTaskState.Error("Companion response timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Companion error", e)
                _companionTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Companion reply failed.")
            }
        }
    }

    // ---- Coding Studio ----

    fun runCodingStudio(
        language: CodeLanguage,
        action: String, // "Generate", "Debug", "Explain", "Fix"
        promptOrCode: String
    ) {
        val clean = promptOrCode.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _codingTaskState.value = AiTaskState.Loading
            try {
                val system = "You are a senior software engineer in Vavasiya AI Coding Studio. " +
                    "Write clean, production-quality, well-commented ${language.label} code. " +
                    "For Generate/Fix actions, give complete runnable code without placeholders."
                val fullPrompt = "Task: $action\nLanguage: ${language.label}\n\nRequest/Code:\n$clean"
                val result = aiEngine.streamSinglePrompt(
                    prompt = fullPrompt,
                    systemInstruction = system,
                    settings = settings.value,
                    onDelta = { partial ->
                        _codingTaskState.value = AiTaskState.Streaming(partial)
                        _generatedCode.value = partial
                    }
                )
                _generatedCode.value = result.text
                _codingTaskState.value = AiTaskState.Success(result.text, result.modelLabel)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coding studio timed out", e)
                _codingTaskState.value = AiTaskState.Error("Code generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coding studio error", e)
                _codingTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Coding task failed.")
            }
        }
    }

    fun updateGeneratedCode(text: String) {
        _generatedCode.value = text
    }

    fun saveProjectFile(name: String, type: String, language: String, content: String) {
        if (content.isBlank()) {
            emitMessage("Nothing to save yet.")
            return
        }
        viewModelScope.launch {
            repository.saveProjectFile(
                name = name.ifBlank { if (type == "website") "index.html" else "snippet.$language" },
                type = type,
                language = language,
                content = content
            )
            emitMessage("Saved to File Manager!")
        }
    }

    // ---- Website Builder ----

    fun generateWebsite(prompt: String, styleLabel: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _websiteTaskState.value = AiTaskState.Loading
            try {
                val system = "You are an expert front-end web developer in Vavasiya AI Website Builder. " +
                    "Output ONLY a complete, valid, self-contained, responsive HTML5 document (<!DOCTYPE html>...</html>) " +
                    "with modern embedded CSS and JavaScript. No markdown fences, no commentary before or after the HTML."
                val fullPrompt = "Build a complete responsive $styleLabel website for:\n$clean"
                val result = aiEngine.streamSinglePrompt(
                    prompt = fullPrompt,
                    systemInstruction = system,
                    settings = settings.value,
                    onDelta = { partial ->
                        _websiteTaskState.value = AiTaskState.Streaming(partial)
                    }
                )
                val html = extractCleanHtml(result.text)
                _generatedWebsiteHtml.value = html
                _websiteTaskState.value = AiTaskState.Success(html, result.modelLabel)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Website builder timed out", e)
                _websiteTaskState.value = AiTaskState.Error("Website generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Website builder error", e)
                _websiteTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to build website.")
            }
        }
    }

    fun updateWebsiteHtml(html: String) {
        _generatedWebsiteHtml.value = html
    }

    // ---- Document & Image Intelligence ----

    fun analyzeDocumentOrImage(
        title: String,
        sourceType: String,
        prompt: String,
        textBody: String = "",
        imageUri: Uri? = null,
        pdfUri: Uri? = null
    ) {
        viewModelScope.launch {
            _documentTaskState.value = AiTaskState.Loading
            try {
                val bitmaps = mutableListOf<Bitmap>()
                var pdfMeta = ""
                if (imageUri != null) {
                    decodeSampledBitmap(imageUri, 1280)?.let { bitmaps.add(it) }
                }
                if (pdfUri != null) {
                    val (pages, totalPages) = renderPdfPages(pdfUri, maxPages = 3)
                    bitmaps.addAll(pages)
                    pdfMeta = "PDF document attached ($totalPages pages total; showing first ${pages.size} rendered pages).\n"
                }

                val combinedPrompt = buildString {
                    append(pdfMeta)
                    append(prompt.trim().ifEmpty { "Summarize, explain key points, and solve any questions clearly." })
                    if (textBody.isNotBlank()) {
                        append("\n\nContent:\n")
                        append(textBody.take(16000))
                    }
                }

                val result = aiEngine.streamSinglePrompt(
                    prompt = combinedPrompt,
                    systemInstruction = "You are Vavasiya AI Document & Study Assistant. Provide structured summaries, accurate translations, clear step-by-step math solutions, and insightful image/PDF analysis.",
                    settings = settings.value,
                    bitmaps = bitmaps,
                    onDelta = { partial ->
                        _documentTaskState.value = AiTaskState.Streaming(partial)
                    }
                )
                _documentTaskState.value = AiTaskState.Success(result.text, result.modelLabel)
                repository.saveDocumentNote(
                    title = title.ifBlank { "$sourceType Analysis" },
                    sourceType = sourceType,
                    prompt = prompt.take(180),
                    analysis = result.text
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document AI timed out", e)
                _documentTaskState.value = AiTaskState.Error("Analysis timed out. Please try a smaller file or shorter prompt.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document AI failed", e)
                _documentTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Analysis failed.")
            }
        }
    }

    suspend fun readTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText().take(20000)
            }.orEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading text URI", e)
            ""
        }
    }

    // ---- Smart Memory & Reminders ----

    fun addMemory(fact: String, category: String) {
        if (fact.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(fact, category)
            emitMessage("Saved to Smart Memory")
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.updateMemory(memory) }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.deleteMemory(memory) }
    }

    fun addReminder(title: String, timeLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addReminder(title, timeLabel.ifBlank { "Anytime" })
            emitMessage("Reminder saved")
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch { repository.toggleReminder(reminder) }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch { repository.deleteReminder(reminder) }
    }

    fun deleteProjectFile(file: ProjectFileEntity) {
        viewModelScope.launch { repository.deleteProjectFile(file) }
    }

    fun deleteDocumentNote(note: DocumentNoteEntity) {
        viewModelScope.launch { repository.deleteDocumentNote(note) }
    }

    // ---- Settings & Connections ----

    fun testAiConnection() {
        viewModelScope.launch {
            _connectionTestState.value = AiTaskState.Loading
            try {
                val res = aiEngine.testConnection(settings.value)
                _connectionTestState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _connectionTestState.value = AiTaskState.Error("Connection timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Connection test failed", e)
                _connectionTestState.value = AiTaskState.Error(e.localizedMessage ?: "Connection failed.")
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { settingsStore.setDarkTheme(enabled) }
    fun setLanguage(mode: LanguageMode) = viewModelScope.launch { settingsStore.setLanguage(mode) }
    fun setProvider(provider: AiProvider) = viewModelScope.launch { settingsStore.setProvider(provider) }
    fun setHybridOffline(enabled: Boolean) = viewModelScope.launch { settingsStore.setHybridOffline(enabled) }
    fun setCompanionEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setCompanionEnabled(enabled) }
    fun setCompanionName(name: String) = viewModelScope.launch { settingsStore.setCompanionName(name) }
    fun setCompanionPersonality(p: CompanionPersonality) = viewModelScope.launch { settingsStore.setCompanionPersonality(p) }
    fun setCustomInstructions(text: String) = viewModelScope.launch { settingsStore.setCustomInstructions(text) }
    fun setAvatarStyle(style: AvatarStyle) = viewModelScope.launch { settingsStore.setAvatarStyle(style) }
    fun setAvatarPalette(palette: AvatarPalette) = viewModelScope.launch { settingsStore.setAvatarPalette(palette) }
    fun setAvatarScale(scale: Float) = viewModelScope.launch { settingsStore.setAvatarScale(scale) }
    fun setAvatarEmotionPreview(emotion: AvatarEmotion?) { _avatarEmotionOverride.value = emotion }
    fun setVoiceSpeed(speed: Float) = viewModelScope.launch { settingsStore.setVoiceSpeed(speed) }
    fun setVoicePitch(pitch: Float) = viewModelScope.launch { settingsStore.setVoicePitch(pitch) }
    fun setVoiceName(name: String) = viewModelScope.launch { settingsStore.setVoiceName(name) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoSpeak(enabled) }
    fun setFloatingOrbSize(dp: Int) = viewModelScope.launch { settingsStore.setFloatingOrbSize(dp) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setMemoryEnabled(enabled) }
    fun setSaveHistory(enabled: Boolean) = viewModelScope.launch { settingsStore.setSaveHistory(enabled) }

    fun saveOpenAiKey(key: String) = viewModelScope.launch {
        repository.saveOpenAiKey(key)
        emitMessage(if (key.isBlank()) "OpenAI key removed" else "OpenAI key encrypted & saved locally")
    }

    fun saveClaudeKey(key: String) = viewModelScope.launch {
        repository.saveClaudeKey(key)
        emitMessage(if (key.isBlank()) "Claude key removed" else "Claude key encrypted & saved locally")
    }

    fun toggleFloatingService(enable: Boolean) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            settingsStore.setFloatingOrbEnabled(enable)
            if (enable) {
                val hasOverlay = controls.canDrawOverlays()
                FloatingAssistantService.start(
                    context = app,
                    orbSizeDp = settings.value.floatingOrbSizeDp,
                    showOverlay = hasOverlay
                )
                emitMessage(
                    if (hasOverlay) "Floating AI Orb started!"
                    else "Background service started. Grant 'Display over other apps' to show the orb."
                )
            } else {
                FloatingAssistantService.stop(app)
                emitMessage("Floating AI assistant stopped.")
            }
        }
    }

    fun exportAllBackup() {
        viewModelScope.launch {
            try {
                val json = repository.exportAllDataAsJson()
                controls.exportAndShareFile("vavasiya_backup.json", json, "application/json")
            } catch (e: Exception) {
                Log.e(TAG, "Export backup failed", e)
                emitMessage("Export failed.")
            }
        }
    }

    private fun extractCleanHtml(raw: String): String {
        val fenceMatch = Regex("```(?:html)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE).find(raw)
        val candidate = fenceMatch?.groupValues?.getOrNull(1)?.trim() ?: raw.trim()
        val idx = candidate.indexOf("<!DOCTYPE", ignoreCase = true)
            .takeIf { it >= 0 } ?: candidate.indexOf("<html", ignoreCase = true)
        return if (idx >= 0) candidate.substring(idx) else candidate
    }

    private fun buildOfflineHybridReply(
        prompt: String,
        memories: List<MemoryEntity>,
        telemetry: DeviceTelemetry
    ): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("memory") || lower.contains("yaad") -> {
                if (memories.isEmpty()) "[Offline Hybrid] Abhi koi saved memory nahi hai."
                else "[Offline Hybrid] Aapki saved memories:\n" + memories.take(5).joinToString("\n") { "• ${it.fact}" }
            }

            lower.contains("time") || lower.contains("date") || lower.contains("samay") -> {
                "[Offline Hybrid] Abhi device time hai: ${java.text.SimpleDateFormat("hh:mm a, dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())}"
            }

            else -> "[Offline Hybrid Mode] Internet abhi offline hai. Battery ${telemetry.batteryPercent}%, Device ${telemetry.model}. Aap offline app launch, alarms, calculator (e.g. 25*4), reminders, aur saved files use kar sakte hain. Online aate hi Gemini AI dubara active ho jayega!"
        }
    }

    private suspend fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (largest / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Exception) {
            Log.e(TAG, "Bitmap decode failed", e)
            null
        }
    }

    private suspend fun renderPdfPages(uri: Uri, maxPages: Int): Pair<List<Bitmap>, Int> = withContext(Dispatchers.IO) {
        val bitmaps = mutableListOf<Bitmap>()
        var total = 0
        try {
            getApplication<Application>().contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    total = renderer.pageCount
                    val count = min(total, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = (900f / page.width.coerceAtLeast(1)).coerceAtMost(1.5f)
                            val w = (page.width * scale).toInt().coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "PDF render failed", e)
        }
        bitmaps to total
    }

    override fun onCleared() {
        voice.release()
        super.onCleared()
    }

    companion object {
        val DEFAULT_PREVIEW_HTML = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>Vavasiya AI Web Preview</title>
              <style>
                body { margin: 0; font-family: system-ui, sans-serif; background: radial-gradient(circle at top, #1b1f4a, #070812); color: #f4f6ff; min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px; box-sizing: border-box; }
                .card { max-width: 460px; width: 100%; background: rgba(21,25,51,0.85); border: 1px solid rgba(139,92,246,0.45); border-radius: 24px; padding: 28px; text-align: center; box-shadow: 0 20px 60px rgba(34,211,238,0.18); }
                .badge { display: inline-block; padding: 6px 14px; border-radius: 99px; font-size: 12px; background: rgba(34,211,238,0.15); color: #22d3ee; border: 1px solid rgba(34,211,238,0.4); margin-bottom: 14px; }
                h1 { margin: 0 0 10px; font-size: 26px; background: linear-gradient(90deg, #c4b5fd, #22d3ee); -webkit-background-clip: text; -webkit-text-fill-color: transparent; }
                p { color: #aeb8df; line-height: 1.55; font-size: 14px; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="badge">Live WebView Preview</div>
                <h1>Vavasiya Website Builder</h1>
                <p>Enter a prompt or pick a template above to generate a complete responsive HTML, CSS &amp; JavaScript website right here.</p>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
