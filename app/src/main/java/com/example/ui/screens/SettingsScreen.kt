package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiProvider
import com.example.data.model.AiTaskState
import com.example.data.model.AppSettings
import com.example.data.model.PendingDeviceAction
import com.example.data.model.VoiceOption
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow

@Composable
fun SettingsScreen(
    settings: AppSettings,
    voices: List<VoiceOption>,
    connectionTestState: AiTaskState,
    hasOverlayPermission: Boolean,
    onBack: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetProvider: (AiProvider) -> Unit,
    onSetHybridOffline: (Boolean) -> Unit,
    onTestConnection: () -> Unit,
    onSaveOpenAiKey: (String) -> Unit,
    onSaveClaudeKey: (String) -> Unit,
    onSetVoiceSpeed: (Float) -> Unit,
    onSetVoicePitch: (Float) -> Unit,
    onSetVoiceName: (String) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onSetSaveHistory: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestClearAll: (PendingDeviceAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var openAiInput by remember { mutableStateOf("") }
    var claudeInput by remember { mutableStateOf("") }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column {
                    Text("Settings & Privacy", style = MaterialTheme.typography.headlineSmall)
                    Text("Models, encrypted API keys, voice & permissions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Theme
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(if (settings.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, null, tint = ElectricCyan)
                        Column {
                            Text("Dark Theme", style = MaterialTheme.typography.titleMedium)
                            Text("Obsidian glass dark / Porcelain light", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = settings.darkTheme, onCheckedChange = onSetDarkTheme)
                }
            }
        }

        // AI Model Selector & Test
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("AI Model Provider", style = MaterialTheme.typography.titleMedium)
                    StatusPill("Built-in Gemini Ready", accentColor = EmeraldGlow)
                }
                Spacer(Modifier.height(6.dp))
                AiProvider.entries.forEach { provider ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetProvider(provider) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = settings.selectedProvider == provider, onClick = { onSetProvider(provider) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(provider.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Hybrid Offline Fallback", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.hybridOfflineMode, onCheckedChange = onSetHybridOffline)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onTestConnection) { Text("Test AI Connection") }
                    when (connectionTestState) {
                        is AiTaskState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        is AiTaskState.Success -> Text(connectionTestState.text, style = MaterialTheme.typography.bodySmall, color = EmeraldGlow, modifier = Modifier.weight(1f))
                        is AiTaskState.Error -> Text(connectionTestState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                        else -> Unit
                    }
                }
            }
        }

        // Optional Encrypted BYOK API Keys
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Key, null, tint = AmberPulse)
                    Text("API Key Management (Optional)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gemini runs via Firebase AI Logic (App Check) with NO API key required. Optional OpenAI/Claude keys are encrypted locally using Android Keystore AES-256-GCM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = openAiInput,
                    onValueChange = { openAiInput = it },
                    label = { Text(if (settings.hasOpenAiKey) "OpenAI Key (Saved — replace)" else "OpenAI API Key (sk-...)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onSaveOpenAiKey(openAiInput); openAiInput = "" }) { Text("Save OpenAI") }
                    if (settings.hasOpenAiKey) {
                        Button(
                            onClick = { onSaveOpenAiKey("") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("Clear") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = claudeInput,
                    onValueChange = { claudeInput = it },
                    label = { Text(if (settings.hasClaudeKey) "Claude Key (Saved — replace)" else "Claude API Key (sk-ant-...)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onSaveClaudeKey(claudeInput); claudeInput = "" }) { Text("Save Claude") }
                    if (settings.hasClaudeKey) {
                        Button(
                            onClick = { onSaveClaudeKey("") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("Clear") }
                    }
                }
            }
        }

        // Voice Settings
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = ElectricCyan)
                    Text("Voice & Speech Settings", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Auto-speak AI chat replies", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.autoSpeakReplies, onCheckedChange = onSetAutoSpeak)
                }
                Spacer(Modifier.height(8.dp))
                Text("Speed: ${"%.2f".format(settings.voiceSpeed)}x", style = MaterialTheme.typography.bodySmall)
                Slider(value = settings.voiceSpeed, onValueChange = onSetVoiceSpeed, valueRange = 0.6f..1.8f)
                Text("Pitch: ${"%.2f".format(settings.voicePitch)}x", style = MaterialTheme.typography.bodySmall)
                Slider(value = settings.voicePitch, onValueChange = onSetVoicePitch, valueRange = 0.7f..1.5f)
                if (voices.isNotEmpty()) {
                    Text("Select Installed Voice", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.voiceName.isBlank(),
                            onClick = { onSetVoiceName("") },
                            label = { Text("Auto Natural") }
                        )
                        voices.take(10).forEach { v ->
                            FilterChip(
                                selected = settings.voiceName == v.name,
                                onClick = { onSetVoiceName(v.name) },
                                label = { Text(v.displayLabel) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onTestVoice) { Text("Test Voice") }
            }
        }

        // Permissions
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = EmeraldGlow)
                    Text("Android Permissions", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(if (micGranted) "Mic OK" else "Mic Off", accentColor = if (micGranted) EmeraldGlow else AmberPulse)
                    StatusPill(if (notifGranted) "Notif OK" else "Notif Off", accentColor = if (notifGranted) EmeraldGlow else AmberPulse)
                    StatusPill(if (hasOverlayPermission) "Overlay OK" else "Overlay Off", accentColor = if (hasOverlayPermission) EmeraldGlow else AmberPulse)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onOpenOverlaySettings, modifier = Modifier.weight(1f)) { Text("Overlay") }
                    Button(onClick = onOpenBatterySettings, modifier = Modifier.weight(1f)) { Text("Battery") }
                    Button(onClick = onOpenAppSettings, modifier = Modifier.weight(1f)) { Text("App Info") }
                }
            }
        }

        // Privacy
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, null, tint = ElectricCyan)
                    Text("Privacy Controls", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Enable Smart Memory", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.memoryEnabled, onCheckedChange = onSetMemoryEnabled)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Save Chat History Locally", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.saveHistory, onCheckedChange = onSetSaveHistory)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "No hidden microphone recording. No unauthorized telemetry. Data stays on your device unless you send a prompt to your selected AI model.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onRequestClearAll(
                            PendingDeviceAction.DeleteAllData(
                                "This will permanently delete all local chats, memories, saved projects, document analyses, reminders, and encrypted API keys on this device."
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear All Local Data")
                }
            }
        }
    }
}
