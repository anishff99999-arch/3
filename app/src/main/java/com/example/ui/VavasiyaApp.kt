package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiTaskState
import com.example.data.model.AvatarEmotion
import com.example.ui.components.ConfirmDeviceActionDialog
import com.example.ui.screens.AvatarScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingStudioScreen
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.DocumentAiScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.screens.WebsiteBuilderScreen
import com.example.ui.viewmodel.VavasiyaViewModel

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PRIMARY_TABS = listOf(
    NavTab("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab("chat", "Chat", Icons.AutoMirrored.Rounded.Chat, Icons.Outlined.ChatBubbleOutline),
    NavTab("voice", "Voice", Icons.Rounded.Mic, Icons.Outlined.MicNone),
    NavTab("avatar", "Avatar", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab("hub", "Studio", Icons.Rounded.GridView, Icons.Outlined.GridView)
)

@Composable
fun VavasiyaApp(
    viewModel: VavasiyaViewModel,
    initialRoute: String = "home"
) {
    var currentRoute by rememberSaveable { mutableStateOf(initialRoute) }
    var previousRoute by rememberSaveable { mutableStateOf("home") }
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val messageCount by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val projectFiles by viewModel.projectFiles.collectAsStateWithLifecycle()
    val documentNotes by viewModel.documentNotes.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    val chatState by viewModel.chatTaskState.collectAsStateWithLifecycle()
    val companionState by viewModel.companionTaskState.collectAsStateWithLifecycle()
    val voiceReplyState by viewModel.voiceReplyState.collectAsStateWithLifecycle()
    val codingState by viewModel.codingTaskState.collectAsStateWithLifecycle()
    val websiteState by viewModel.websiteTaskState.collectAsStateWithLifecycle()
    val documentState by viewModel.documentTaskState.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()

    val isFloatingRunning by viewModel.isFloatingRunning.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val lastVoiceTranscript by viewModel.lastVoiceTranscript.collectAsStateWithLifecycle()
    val emotionOverride by viewModel.avatarEmotionOverride.collectAsStateWithLifecycle()

    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val generatedCode by viewModel.generatedCode.collectAsStateWithLifecycle()
    val generatedWebsiteHtml by viewModel.generatedWebsiteHtml.collectAsStateWithLifecycle()

    val navigate: (String) -> Unit = { target ->
        if (target != currentRoute) {
            previousRoute = if (PRIMARY_TABS.any { it.route == currentRoute }) currentRoute else "hub"
            currentRoute = target
        }
    }

    val liveEmotion = when {
        isListening -> AvatarEmotion.LISTENING
        isSpeaking -> AvatarEmotion.SPEAKING
        chatState is AiTaskState.Loading ||
            voiceReplyState is AiTaskState.Loading ||
            companionState is AiTaskState.Loading -> AvatarEmotion.THINKING
        emotionOverride != null -> emotionOverride!!
        else -> AvatarEmotion.IDLE
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute == "home" || currentRoute == "controls" || currentRoute == "avatar") {
            viewModel.refreshTelemetry()
        }
    }

    val isPrimaryTab = PRIMARY_TABS.any { it.route == currentRoute }

    // Safe back navigation so sub-screens return inside the app instead of closing unexpectedly.
    BackHandler(enabled = currentRoute != "home") {
        currentRoute = if (isPrimaryTab) "home" else previousRoute
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.background
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded && isPrimaryTab) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        PRIMARY_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigate(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (isExpanded && isPrimaryTab) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ) {
                        PRIMARY_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigate(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (currentRoute == "website" || currentRoute == "coding") 960.dp else 720.dp)

                    Crossfade(targetState = currentRoute, label = "screen_crossfade") { route ->
                        when (route) {
                            "home" -> HomeScreen(
                                settings = settings,
                                telemetry = telemetry,
                                messageCount = messageCount,
                                memoryCount = memories.size,
                                projectCount = projectFiles.size,
                                isFloatingRunning = isFloatingRunning,
                                emotion = liveEmotion,
                                audioLevel = audioLevel,
                                onNavigate = navigate,
                                onQuickAction = { action ->
                                    when (action) {
                                        "youtube" -> viewModel.controls.searchYouTube("")
                                        "whatsapp" -> viewModel.controls.launchPackage("com.whatsapp", "https://web.whatsapp.com")
                                        "instagram" -> viewModel.controls.launchPackage("com.instagram.android", "https://www.instagram.com")
                                        "camera" -> viewModel.controls.openCamera()
                                        "alarm" -> viewModel.controls.setAlarm(7, 0, "Vavasiya Morning Alarm")
                                    }
                                },
                                modifier = contentModifier
                            )

                            "chat" -> ChatScreen(
                                settings = settings,
                                sessions = sessions,
                                activeSessionId = activeSessionId,
                                messages = messages,
                                taskState = chatState,
                                isListening = isListening,
                                partialTranscript = partialTranscript,
                                onSendMessage = { txt, uri -> viewModel.sendChatMessage(txt, uri, false) },
                                onStopGeneration = viewModel::stopActiveGeneration,
                                onStartVoice = {
                                    viewModel.voice.startListening(settings.languageMode.speechLocaleTag) { spoken ->
                                        viewModel.sendChatMessage(spoken, null, false)
                                    }
                                },
                                onSpeakText = { viewModel.voice.speak(it, settings) },
                                onCopyText = {
                                    viewModel.controls.copyToClipboard("Vavasiya AI", it)
                                    viewModel.emitMessage("Copied to clipboard")
                                },
                                onSaveToMemory = { viewModel.addMemory(it, "Preference") },
                                onSetLanguage = viewModel::setLanguage,
                                onSelectSession = viewModel::selectSession,
                                onNewSession = { viewModel.createNewChatSession() },
                                onDeleteSession = viewModel::deleteSession,
                                onClearChat = viewModel::clearActiveChat,
                                modifier = contentModifier
                            )

                            "voice" -> VoiceScreen(
                                settings = settings,
                                emotion = liveEmotion,
                                audioLevel = audioLevel,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                voiceStatus = voiceStatus,
                                transcript = partialTranscript.ifBlank { lastVoiceTranscript },
                                replyState = voiceReplyState,
                                onStartListening = viewModel::startVoiceCapture,
                                onStopListening = viewModel::stopVoiceCapture,
                                onStopSpeaking = { viewModel.voice.stopSpeaking() },
                                onQuickVoiceQuery = viewModel::handleVoiceQuery,
                                onSetLanguage = viewModel::setLanguage,
                                modifier = contentModifier
                            )

                            "avatar" -> AvatarScreen(
                                settings = settings,
                                currentEmotion = liveEmotion,
                                audioLevel = audioLevel,
                                isFloatingRunning = isFloatingRunning,
                                hasOverlayPermission = viewModel.controls.canDrawOverlays(),
                                onSelectStyle = viewModel::setAvatarStyle,
                                onSelectPalette = viewModel::setAvatarPalette,
                                onSelectEmotionPreview = viewModel::setAvatarEmotionPreview,
                                onSetOrbSize = viewModel::setFloatingOrbSize,
                                onToggleFloatingService = viewModel::toggleFloatingService,
                                onOpenOverlaySettings = { viewModel.controls.openOverlayPermissionSettings() },
                                onOpenBatterySettings = { viewModel.controls.openBatteryOptimizationSettings() },
                                modifier = contentModifier
                            )

                            "hub" -> HubScreen(
                                onNavigate = navigate,
                                modifier = contentModifier
                            )

                            "companion" -> CompanionScreen(
                                settings = settings,
                                emotion = liveEmotion,
                                audioLevel = audioLevel,
                                taskState = companionState,
                                onBack = { currentRoute = "hub" },
                                onToggleCompanion = viewModel::setCompanionEnabled,
                                onSetName = viewModel::setCompanionName,
                                onSetPersonality = viewModel::setCompanionPersonality,
                                onSendPrompt = { viewModel.runCompanionPrompt(it, true) },
                                onSpeak = { viewModel.voice.speak(it, settings) },
                                modifier = contentModifier
                            )

                            "coding" -> CodingStudioScreen(
                                generatedCode = generatedCode,
                                taskState = codingState,
                                onBack = { currentRoute = "hub" },
                                onRunTask = viewModel::runCodingStudio,
                                onSaveFile = { name, lang, code -> viewModel.saveProjectFile(name, "code", lang, code) },
                                onCopyCode = {
                                    viewModel.controls.copyToClipboard("Code", it)
                                    viewModel.emitMessage("Code copied!")
                                },
                                onShareFile = { name, code -> viewModel.controls.exportAndShareFile(name, code, "text/plain") },
                                modifier = contentModifier
                            )

                            "website" -> WebsiteBuilderScreen(
                                htmlCode = generatedWebsiteHtml,
                                taskState = websiteState,
                                onBack = { currentRoute = "hub" },
                                onGenerateWebsite = viewModel::generateWebsite,
                                onUpdateHtml = viewModel::updateWebsiteHtml,
                                onSaveWebsite = { name, html -> viewModel.saveProjectFile(name, "website", "HTML", html) },
                                onExportHtml = { name, html -> viewModel.controls.exportAndShareFile(name, html, "text/html") },
                                modifier = contentModifier
                            )

                            "documents" -> DocumentAiScreen(
                                taskState = documentState,
                                savedNotes = documentNotes,
                                onBack = { currentRoute = "hub" },
                                onReadTextUri = viewModel::readTextFromUri,
                                onAnalyze = viewModel::analyzeDocumentOrImage,
                                onCopyText = {
                                    viewModel.controls.copyToClipboard("Document AI", it)
                                    viewModel.emitMessage("Copied!")
                                },
                                onDeleteNote = viewModel::deleteDocumentNote,
                                modifier = contentModifier
                            )

                            "controls" -> ControlsScreen(
                                telemetry = telemetry,
                                installedApps = installedApps,
                                reminders = reminders,
                                onBack = { currentRoute = "hub" },
                                onRefreshTelemetry = viewModel::refreshTelemetry,
                                onLaunchPackage = { pkg, fallback -> viewModel.controls.launchPackage(pkg, fallback) },
                                onSearchYouTube = { viewModel.controls.searchYouTube(it) },
                                onOpenCamera = { viewModel.controls.openCamera() },
                                onSetAlarm = { h, m, label -> viewModel.controls.setAlarm(h, m, label) },
                                onMediaKey = { viewModel.controls.dispatchMediaKey(it) },
                                onSetVolume = {
                                    viewModel.controls.setMediaVolume(it)
                                    viewModel.refreshTelemetry()
                                },
                                onRequestAction = viewModel::setPendingAction,
                                onAddReminder = viewModel::addReminder,
                                onToggleReminder = viewModel::toggleReminder,
                                onDeleteReminder = viewModel::deleteReminder,
                                onOpenNotificationSettings = { viewModel.controls.openNotificationListenerSettings() },
                                modifier = contentModifier
                            )

                            "memory" -> MemoryScreen(
                                settings = settings,
                                memories = memories,
                                onBack = { currentRoute = "hub" },
                                onToggleMemoryEnabled = viewModel::setMemoryEnabled,
                                onSaveCustomInstructions = {
                                    viewModel.setCustomInstructions(it)
                                    viewModel.emitMessage("Custom instructions saved")
                                },
                                onAddMemory = viewModel::addMemory,
                                onUpdateMemory = viewModel::updateMemory,
                                onDeleteMemory = viewModel::deleteMemory,
                                modifier = contentModifier
                            )

                            "files" -> FileManagerScreen(
                                files = projectFiles,
                                onBack = { currentRoute = "hub" },
                                onCopyContent = {
                                    viewModel.controls.copyToClipboard("Project file", it)
                                    viewModel.emitMessage("Copied!")
                                },
                                onShareFile = { name, content ->
                                    val mime = if (name.endsWith(".html", true)) "text/html" else "text/plain"
                                    viewModel.controls.exportAndShareFile(name, content, mime)
                                },
                                onDeleteFile = viewModel::deleteProjectFile,
                                onExportBackup = viewModel::exportAllBackup,
                                modifier = contentModifier
                            )

                            "settings" -> SettingsScreen(
                                settings = settings,
                                voices = availableVoices,
                                connectionTestState = connectionTestState,
                                hasOverlayPermission = viewModel.controls.canDrawOverlays(),
                                onBack = { currentRoute = "hub" },
                                onSetDarkTheme = viewModel::setDarkTheme,
                                onSetProvider = viewModel::setProvider,
                                onSetHybridOffline = viewModel::setHybridOffline,
                                onTestConnection = viewModel::testAiConnection,
                                onSaveOpenAiKey = viewModel::saveOpenAiKey,
                                onSaveClaudeKey = viewModel::saveClaudeKey,
                                onSetVoiceSpeed = viewModel::setVoiceSpeed,
                                onSetVoicePitch = viewModel::setVoicePitch,
                                onSetVoiceName = viewModel::setVoiceName,
                                onSetAutoSpeak = viewModel::setAutoSpeak,
                                onTestVoice = {
                                    viewModel.voice.speak("Namaste! Main Vavasiya AI hoon. Aapki awaaz aur settings bilkul ready hain.", settings)
                                },
                                onSetMemoryEnabled = viewModel::setMemoryEnabled,
                                onSetSaveHistory = viewModel::setSaveHistory,
                                onOpenOverlaySettings = { viewModel.controls.openOverlayPermissionSettings() },
                                onOpenAppSettings = { viewModel.controls.openAppSettings() },
                                onOpenBatterySettings = { viewModel.controls.openBatteryOptimizationSettings() },
                                onRequestClearAll = viewModel::setPendingAction,
                                modifier = contentModifier
                            )

                            else -> HomeScreen(
                                settings = settings,
                                telemetry = telemetry,
                                messageCount = messageCount,
                                memoryCount = memories.size,
                                projectCount = projectFiles.size,
                                isFloatingRunning = isFloatingRunning,
                                emotion = liveEmotion,
                                audioLevel = audioLevel,
                                onNavigate = navigate,
                                onQuickAction = {},
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        ConfirmDeviceActionDialog(
            action = action,
            onConfirm = viewModel::confirmPendingAction,
            onDismiss = { viewModel.setPendingAction(null) }
        )
    }
}
