package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.security.KeystoreVault
import com.example.data.model.AiProvider
import com.example.data.model.AppSettings
import com.example.data.model.AvatarPalette
import com.example.data.model.AvatarStyle
import com.example.data.model.CompanionPersonality
import com.example.data.model.LanguageMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.vavasiyaDataStore: DataStore<Preferences> by preferencesDataStore(name = "vavasiya_prefs")

class SettingsStore(
    context: Context,
    private val vault: KeystoreVault
) {
    private val dataStore = context.applicationContext.vavasiyaDataStore

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            AppSettings(
                darkTheme = prefs[KEY_DARK_THEME] ?: true,
                languageMode = LanguageMode.fromId(prefs[KEY_LANGUAGE] ?: LanguageMode.HINGLISH.id),
                selectedProvider = AiProvider.fromId(prefs[KEY_PROVIDER] ?: AiProvider.GEMINI_HYDROGEN.id),
                hybridOfflineMode = prefs[KEY_HYBRID_OFFLINE] ?: true,
                companionEnabled = prefs[KEY_COMPANION_ENABLED] ?: true,
                companionName = prefs[KEY_COMPANION_NAME] ?: "Vavasiya",
                companionPersonality = CompanionPersonality.fromId(
                    prefs[KEY_COMPANION_PERSONALITY] ?: CompanionPersonality.SWEET.id
                ),
                customInstructions = prefs[KEY_CUSTOM_INSTRUCTIONS] ?: "",
                avatarStyle = AvatarStyle.fromId(prefs[KEY_AVATAR_STYLE] ?: AvatarStyle.ORB_3D.id),
                avatarPalette = AvatarPalette.fromId(prefs[KEY_AVATAR_PALETTE] ?: AvatarPalette.CYBER_VIOLET.id),
                avatarScale = prefs[KEY_AVATAR_SCALE] ?: 1.0f,
                voiceSpeed = prefs[KEY_VOICE_SPEED] ?: 1.0f,
                voicePitch = prefs[KEY_VOICE_PITCH] ?: 1.08f,
                voiceName = prefs[KEY_VOICE_NAME] ?: "",
                autoSpeakReplies = prefs[KEY_AUTO_SPEAK] ?: false,
                continuousListening = prefs[KEY_CONTINUOUS_LISTEN] ?: false,
                floatingOrbEnabled = prefs[KEY_FLOATING_ORB] ?: false,
                floatingOrbSizeDp = prefs[KEY_FLOATING_ORB_SIZE] ?: 64,
                memoryEnabled = prefs[KEY_MEMORY_ENABLED] ?: true,
                saveHistory = prefs[KEY_SAVE_HISTORY] ?: true,
                hasOpenAiKey = vault.hasSecret(KeystoreVault.KEY_OPENAI),
                hasClaudeKey = vault.hasSecret(KeystoreVault.KEY_CLAUDE)
            )
        }

    suspend fun update(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { transform(it) }
    }

    suspend fun setDarkTheme(enabled: Boolean) = update { it[KEY_DARK_THEME] = enabled }
    suspend fun setLanguage(mode: LanguageMode) = update { it[KEY_LANGUAGE] = mode.id }
    suspend fun setProvider(provider: AiProvider) = update { it[KEY_PROVIDER] = provider.id }
    suspend fun setHybridOffline(enabled: Boolean) = update { it[KEY_HYBRID_OFFLINE] = enabled }
    suspend fun setCompanionEnabled(enabled: Boolean) = update { it[KEY_COMPANION_ENABLED] = enabled }
    suspend fun setCompanionName(name: String) = update { it[KEY_COMPANION_NAME] = name.trim().ifEmpty { "Vavasiya" } }
    suspend fun setCompanionPersonality(p: CompanionPersonality) = update { it[KEY_COMPANION_PERSONALITY] = p.id }
    suspend fun setCustomInstructions(text: String) = update { it[KEY_CUSTOM_INSTRUCTIONS] = text }
    suspend fun setAvatarStyle(style: AvatarStyle) = update { it[KEY_AVATAR_STYLE] = style.id }
    suspend fun setAvatarPalette(palette: AvatarPalette) = update { it[KEY_AVATAR_PALETTE] = palette.id }
    suspend fun setAvatarScale(scale: Float) = update { it[KEY_AVATAR_SCALE] = scale.coerceIn(0.75f, 1.3f) }
    suspend fun setVoiceSpeed(speed: Float) = update { it[KEY_VOICE_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    suspend fun setVoicePitch(pitch: Float) = update { it[KEY_VOICE_PITCH] = pitch.coerceIn(0.6f, 1.6f) }
    suspend fun setVoiceName(name: String) = update { it[KEY_VOICE_NAME] = name }
    suspend fun setAutoSpeak(enabled: Boolean) = update { it[KEY_AUTO_SPEAK] = enabled }
    suspend fun setContinuousListening(enabled: Boolean) = update { it[KEY_CONTINUOUS_LISTEN] = enabled }
    suspend fun setFloatingOrbEnabled(enabled: Boolean) = update { it[KEY_FLOATING_ORB] = enabled }
    suspend fun setFloatingOrbSize(dp: Int) = update { it[KEY_FLOATING_ORB_SIZE] = dp.coerceIn(48, 96) }
    suspend fun setMemoryEnabled(enabled: Boolean) = update { it[KEY_MEMORY_ENABLED] = enabled }
    suspend fun setSaveHistory(enabled: Boolean) = update { it[KEY_SAVE_HISTORY] = enabled }

    suspend fun bumpKeyRevision() = update {
        it[KEY_SECRET_REV] = (it[KEY_SECRET_REV] ?: 0) + 1
    }

    suspend fun clearPreferences() {
        dataStore.edit { it.clear() }
    }

    companion object {
        val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
        val KEY_LANGUAGE = stringPreferencesKey("language_mode")
        val KEY_PROVIDER = stringPreferencesKey("ai_provider")
        val KEY_HYBRID_OFFLINE = booleanPreferencesKey("hybrid_offline")
        val KEY_COMPANION_ENABLED = booleanPreferencesKey("companion_enabled")
        val KEY_COMPANION_NAME = stringPreferencesKey("companion_name")
        val KEY_COMPANION_PERSONALITY = stringPreferencesKey("companion_personality")
        val KEY_CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val KEY_AVATAR_STYLE = stringPreferencesKey("avatar_style")
        val KEY_AVATAR_PALETTE = stringPreferencesKey("avatar_palette")
        val KEY_AVATAR_SCALE = floatPreferencesKey("avatar_scale")
        val KEY_VOICE_SPEED = floatPreferencesKey("voice_speed")
        val KEY_VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val KEY_VOICE_NAME = stringPreferencesKey("voice_name")
        val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val KEY_CONTINUOUS_LISTEN = booleanPreferencesKey("continuous_listen")
        val KEY_FLOATING_ORB = booleanPreferencesKey("floating_orb_enabled")
        val KEY_FLOATING_ORB_SIZE = intPreferencesKey("floating_orb_size_dp")
        val KEY_MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val KEY_SAVE_HISTORY = booleanPreferencesKey("save_history")
        val KEY_SECRET_REV = intPreferencesKey("secret_revision")
    }
}
