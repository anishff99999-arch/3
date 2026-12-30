package com.example.data.model

enum class AiProvider(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val requiresUserKey: Boolean = false
) {
    GEMINI_HYDROGEN(
        id = "gemini-4-hydrogen",
        displayName = "Gemini Hydrogen",
        subtitle = "Primary • Smart, fast & multimodal (Built-in)"
    ),
    GEMINI_FLASH_LITE(
        id = "gemini-3.5-flash-lite",
        displayName = "Gemini Flash Lite",
        subtitle = "Ultra-fast • Low latency & battery friendly (Built-in)"
    ),
    GEMINI_FLASH(
        id = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        subtitle = "Balanced • Deep reasoning & coding (Built-in)"
    ),
    OPENAI_BYOK(
        id = "openai-byok",
        displayName = "OpenAI (Your Key)",
        subtitle = "gpt-4o-mini via your encrypted API key",
        requiresUserKey = true
    ),
    CLAUDE_BYOK(
        id = "claude-byok",
        displayName = "Claude (Your Key)",
        subtitle = "Claude Sonnet via your encrypted API key",
        requiresUserKey = true
    );

    companion object {
        fun fromId(id: String): AiProvider = entries.firstOrNull { it.id == id } ?: GEMINI_HYDROGEN
    }
}

enum class LanguageMode(
    val id: String,
    val label: String,
    val ttsLocaleTag: String,
    val speechLocaleTag: String
) {
    HINGLISH("hinglish", "Hinglish", "hi-IN", "hi-IN"),
    HINDI("hindi", "हिन्दी", "hi-IN", "hi-IN"),
    ENGLISH("english", "English", "en-IN", "en-IN"),
    AUTO("auto", "Auto", "hi-IN", "en-IN");

    companion object {
        fun fromId(id: String): LanguageMode = entries.firstOrNull { it.id == id } ?: HINGLISH
    }
}

enum class AvatarStyle(val id: String, val label: String, val subtitle: String) {
    ORB_3D("orb_3d", "3D Luminous Orb", "Smooth volumetric energy sphere & plasma rings"),
    HOLO_FACE("holo_face", "Holographic AI Face", "Animated blinking eyes, head tilt & lip-sync");

    companion object {
        fun fromId(id: String): AvatarStyle = entries.firstOrNull { it.id == id } ?: ORB_3D
    }
}

enum class AvatarEmotion(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    HAPPY("Happy"),
    CURIOUS("Curious"),
    GREETING("Greeting")
}

enum class AvatarPalette(
    val id: String,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long
) {
    CYBER_VIOLET("cyber_violet", "Violet Cyan", 0xFF8B5CF6, 0xFF22D3EE, 0xFFE879F9),
    AURORA_BLUE("aurora_blue", "Aurora Blue", 0xFF38BDF8, 0xFF6366F1, 0xFF34D399),
    ROSE_NOVA("rose_nova", "Rose Nova", 0xFFE879F9, 0xFFFB7185, 0xFF8B5CF6),
    EMERALD_PULSE("emerald_pulse", "Emerald Pulse", 0xFF34D399, 0xFF22D3EE, 0xFFA78BFA);

    companion object {
        fun fromId(id: String): AvatarPalette = entries.firstOrNull { it.id == id } ?: CYBER_VIOLET
    }
}

enum class CompanionPersonality(
    val id: String,
    val label: String,
    val emoji: String,
    val promptHint: String
) {
    SWEET("sweet", "Sweet & Playful", "✨", "Be warm, cheerful, gentle, encouraging, and naturally playful."),
    FUNNY("funny", "Funny & Witty", "😄", "Include clever light humor, friendly jokes, and witty replies."),
    CALM("calm", "Calm & Supportive", "🌙", "Speak peacefully, empathetically, and help reduce stress."),
    COACH("coach", "Motivational Coach", "🚀", "Be energetic, uplifting, focused, and action-oriented.");

    companion object {
        fun fromId(id: String): CompanionPersonality = entries.firstOrNull { it.id == id } ?: SWEET
    }
}

enum class CodeLanguage(val label: String, val extension: String) {
    KOTLIN("Kotlin", "kt"),
    PYTHON("Python", "py"),
    JAVA("Java", "java"),
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    JAVASCRIPT("JavaScript", "js"),
    REACT("React", "jsx"),
    ANDROID("Android Compose", "kt")
}

enum class WebsiteTemplate(val label: String, val promptStarter: String) {
    PORTFOLIO("Portfolio", "Modern developer portfolio with hero, projects grid, skills, and contact form"),
    BUSINESS("Business", "Clean modern business website with services, pricing cards, testimonials, and CTA"),
    LANDING("Landing Page", "Futuristic SaaS product landing page with animated features, stats, and signup CTA"),
    CAFE("Cafe / Shop", "Warm modern cafe menu website with featured drinks, story section, and opening hours"),
    STUDY("Study Hub", "Minimalist student dashboard website with notes cards, pomodoro timer, and quiz")
}

data class AppSettings(
    val darkTheme: Boolean = true,
    val languageMode: LanguageMode = LanguageMode.HINGLISH,
    val selectedProvider: AiProvider = AiProvider.GEMINI_HYDROGEN,
    val hybridOfflineMode: Boolean = true,
    val companionEnabled: Boolean = true,
    val companionName: String = "Vavasiya",
    val companionPersonality: CompanionPersonality = CompanionPersonality.SWEET,
    val customInstructions: String = "",
    val avatarStyle: AvatarStyle = AvatarStyle.ORB_3D,
    val avatarPalette: AvatarPalette = AvatarPalette.CYBER_VIOLET,
    val avatarScale: Float = 1.0f,
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.08f,
    val voiceName: String = "",
    val autoSpeakReplies: Boolean = false,
    val continuousListening: Boolean = false,
    val floatingOrbEnabled: Boolean = false,
    val floatingOrbSizeDp: Int = 64,
    val memoryEnabled: Boolean = true,
    val saveHistory: Boolean = true,
    val hasOpenAiKey: Boolean = false,
    val hasClaudeKey: Boolean = false
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val batteryHealth: String = "Unknown",
    val model: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val totalStorageGb: Float = 0f,
    val isOnline: Boolean = true,
    val networkLabel: String = "Online",
    val volumeCurrent: Int = 0,
    val volumeMax: Int = 15
)

data class AppLaunchInfo(
    val label: String,
    val packageName: String
)

data class VoiceOption(
    val name: String,
    val localeTag: String,
    val displayLabel: String
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Success(val text: String, val modelLabel: String = "") : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface PendingDeviceAction {
    data class CallNumber(val phoneNumber: String, val displayLabel: String) : PendingDeviceAction
    data class SendSms(val phoneNumber: String, val message: String) : PendingDeviceAction
    data class DeleteAllData(val summary: String) : PendingDeviceAction
}

data class QuickCommandResult(
    val handled: Boolean,
    val replyText: String = "",
    val pendingAction: PendingDeviceAction? = null
)
