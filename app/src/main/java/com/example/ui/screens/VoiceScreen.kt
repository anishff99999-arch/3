package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiTaskState
import com.example.data.model.AppSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.LanguageMode
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VavasiyaAvatar
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NovaRose

@Composable
fun VoiceScreen(
    settings: AppSettings,
    emotion: AvatarEmotion,
    audioLevel: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    voiceStatus: String,
    transcript: String,
    replyState: AiTaskState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onQuickVoiceQuery: (String) -> Unit,
    onSetLanguage: (LanguageMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartListening()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Voice Assistant", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        StatusPill(
            label = voiceStatus,
            accentColor = when {
                isListening -> ElectricCyan
                isSpeaking -> NovaRose
                replyState is AiTaskState.Loading -> AmberPulse
                else -> EmeraldGlow
            }
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LanguageMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.languageMode == mode,
                    onClick = { onSetLanguage(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        VavasiyaAvatar(
            style = settings.avatarStyle,
            palette = settings.avatarPalette,
            emotion = emotion,
            audioLevel = audioLevel,
            modifier = Modifier.size(256.dp),
            onTap = {
                if (isListening) onStopListening()
                else if (isSpeaking) onStopSpeaking()
                else {
                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (ok) onStartListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        )

        if (transcript.isNotBlank()) {
            Text(
                text = "“$transcript”",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(10.dp))
        }

        when (replyState) {
            is AiTaskState.Streaming -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(replyState.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }

            is AiTaskState.Success -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(replyState.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (replyState.modelLabel.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(replyState.modelLabel, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            }

            is AiTaskState.Error -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(replyState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            is AiTaskState.Loading -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Thinking...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            AiTaskState.Idle -> {
                Text(
                    text = "Tap the orb or mic button and speak in Hindi, English, or Hinglish.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Mic + Stop Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (isSpeaking) {
                IconButton(
                    onClick = onStopSpeaking,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                        .testTag("voice_stop_tts_btn")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = MaterialTheme.colorScheme.error)
                }
            }

            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (isListening) listOf(NovaRose, Color(0xFFFF4D67))
                            else listOf(NeonViolet, ElectricCyan)
                        )
                    )
                    .testTag("voice_main_mic_btn")
                    .clickable {
                        if (isListening) {
                            onStopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartListening() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Start listening",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Try saying:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val samples = listOf(
                "Battery kitni hai?",
                "Good morning Vavasiya",
                "YouTube search lo-fi music",
                "Ek motivation quote batao",
                "Alarm 7:00 lagao"
            )
            samples.forEach { sample ->
                AssistChip(
                    onClick = { onQuickVoiceQuery(sample) },
                    label = { Text(sample) },
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }
}
