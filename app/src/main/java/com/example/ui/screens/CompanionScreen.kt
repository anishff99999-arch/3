package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiTaskState
import com.example.data.model.AppSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.CompanionPersonality
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.components.VavasiyaAvatar
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NovaRose

@Composable
fun CompanionScreen(
    settings: AppSettings,
    emotion: AvatarEmotion,
    audioLevel: Float,
    taskState: AiTaskState,
    onBack: () -> Unit,
    onToggleCompanion: (Boolean) -> Unit,
    onSetName: (String) -> Unit,
    onSetPersonality: (CompanionPersonality) -> Unit,
    onSendPrompt: (String) -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var nameDraft by remember(settings.companionName) { mutableStateOf(settings.companionName) }
    var customPrompt by remember { mutableStateOf("") }
    val previewAura = if (LocalInspectionMode.current) painterResource(R.drawable.img_companion_aura) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Companion Mode", style = MaterialTheme.typography.headlineSmall)
                    Text("Friendly, cheerful virtual AI buddy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = settings.companionEnabled,
                    onCheckedChange = onToggleCompanion
                )
            }
        }

        // Transparent AI disclosure + animated hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_companion_aura,
                    contentDescription = "Companion aura",
                    placeholder = previewAura,
                    error = previewAura,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x660B0D1D), Color(0xE00B0D1D))))
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VavasiyaAvatar(
                        style = settings.avatarStyle,
                        palette = settings.avatarPalette,
                        emotion = if (settings.companionEnabled) AvatarEmotion.HAPPY else emotion,
                        audioLevel = audioLevel,
                        modifier = Modifier.size(132.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            label = if (settings.companionEnabled) "Active" else "Paused",
                            accentColor = NovaRose,
                            icon = Icons.Rounded.AutoAwesome
                        )
                        Text(settings.companionName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            text = stringResource(R.string.companion_disclosure),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7DAFA)
                        )
                    }
                }
            }
        }

        // Quick Greetings & Fun Moments
        item {
            Text("Quick Moments", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val quickMoments = listOf(
                Triple("Good Morning", Icons.Rounded.LightMode, "Give me a cute, energetic good morning greeting with a positive tip for today."),
                Triple("Good Night", Icons.Rounded.NightsStay, "Give me a calm, sweet good night wish to help me relax and sleep well."),
                Triple("Birthday Wish", Icons.Rounded.Cake, "Write a joyful, warm, funny birthday wish with a sweet celebration vibe!"),
                Triple("Tell a Joke", Icons.Rounded.Mood, "Tell me a clean, genuinely funny Hinglish joke that makes me smile."),
                Triple("Motivate Me", Icons.Rounded.RocketLaunch, "Give me a powerful, warm 4-line motivational pep talk to crush my goals today.")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickMoments.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, icon, prompt) ->
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                onClick = { onSendPrompt(prompt) },
                                contentPadding = 12
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(icon, null, tint = NovaRose, modifier = Modifier.size(20.dp))
                                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Custom message box
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    label = { Text("Talk to ${settings.companionName}") },
                    placeholder = { Text("Aaj mera mood thoda low hai, baat karo...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = "Send & Speak",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    enabled = settings.companionEnabled && customPrompt.isNotBlank() && taskState !is AiTaskState.Loading,
                    onClick = {
                        onSendPrompt(customPrompt)
                        customPrompt = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Response Area
        item {
            when (taskState) {
                is AiTaskState.Loading -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NovaRose)
                        Text("${settings.companionName} is thinking...")
                    }
                }

                is AiTaskState.Streaming -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.text, style = MaterialTheme.typography.bodyLarge)
                }

                is AiTaskState.Success -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.text, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(taskState.modelLabel.ifBlank { "Companion" }, accentColor = ElectricCyan)
                        IconButton(onClick = { onSpeak(taskState.text) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Speak reply")
                        }
                    }
                }

                is AiTaskState.Error -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                AiTaskState.Idle -> Unit
            }
        }

        // Personality & Name settings
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Customize Companion", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Companion Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSetName(nameDraft) }) { Text("Save") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Personality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompanionPersonality.entries.forEach { p ->
                        FilterChip(
                            selected = settings.companionPersonality == p,
                            onClick = { onSetPersonality(p) },
                            label = { Text("${p.emoji} ${p.label}") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(R.string.companion_disclosure),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
