package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.DeviceTelemetry
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VavasiyaAvatar
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NovaRose
import java.util.Calendar

@Composable
fun HomeScreen(
    settings: AppSettings,
    telemetry: DeviceTelemetry,
    messageCount: Int,
    memoryCount: Int,
    projectCount: Int,
    isFloatingRunning: Boolean,
    emotion: AvatarEmotion,
    audioLevel: Float,
    onNavigate: (String) -> Unit,
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "Good Morning" to "Suprabhat"
            in 12..16 -> "Good Afternoon" to "Namaste"
            in 17..20 -> "Good Evening" to "Shubh Sandhya"
            else -> "Good Night" to "Hello"
        }
    }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_nebula) else null
    val previewCompanion = if (LocalInspectionMode.current) painterResource(R.drawable.img_companion_aura) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card with Live Mini Avatar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable { onNavigate("avatar") }
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_nebula,
                    contentDescription = "Vavasiya AI hero background",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE8070812),
                                    Color(0xB00B0E24),
                                    Color(0x38070812)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = if (telemetry.isOnline) "AI Ready" else "Offline Hybrid",
                            accentColor = if (telemetry.isOnline) EmeraldGlow else AmberPulse
                        )
                        Text(
                            text = "Vavasiya AI",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = "${greeting.first} • ${greeting.second}! Main aapki help ke liye ready hoon.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5DCF8),
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { onNavigate("chat") },
                                color = NeonViolet,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_chat_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask AI", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                            Surface(
                                onClick = { onNavigate("voice") },
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_voice_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Mic, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Voice", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                    VavasiyaAvatar(
                        style = settings.avatarStyle,
                        palette = settings.avatarPalette,
                        emotion = emotion,
                        audioLevel = audioLevel,
                        modifier = Modifier.size(116.dp),
                        onTap = { onNavigate("avatar") }
                    )
                }
            }
        }

        // Live Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryChip(
                    icon = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    label = "${telemetry.batteryPercent}%",
                    sub = if (telemetry.isCharging) "Charging" else "Battery",
                    accent = if (telemetry.batteryPercent > 20) EmeraldGlow else AmberPulse,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = if (telemetry.isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    label = telemetry.networkLabel,
                    sub = settings.languageMode.label,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = Icons.Rounded.Memory,
                    label = "$memoryCount",
                    sub = "Memories",
                    accent = NovaRose,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Android Actions
        item {
            SectionHeader(title = "Quick Actions", subtitle = "Real Android shortcuts & voice-ready controls")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutChip("YouTube", Icons.Rounded.PlayArrow, Color(0xFFFF4D67)) { onQuickAction("youtube") }
                QuickShortcutChip("WhatsApp", Icons.AutoMirrored.Rounded.Chat, EmeraldGlow) { onQuickAction("whatsapp") }
                QuickShortcutChip("Instagram", Icons.Rounded.CameraAlt, NovaRose) { onQuickAction("instagram") }
                QuickShortcutChip("Camera", Icons.Rounded.CameraAlt, ElectricCyan) { onQuickAction("camera") }
                QuickShortcutChip("Alarm 7 AM", Icons.Rounded.Alarm, AmberPulse) { onQuickAction("alarm") }
                QuickShortcutChip("Controls", Icons.Rounded.PhoneAndroid, NeonViolet) { onNavigate("controls") }
            }
        }

        // Companion Mode Teaser Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onNavigate("companion") }
            ) {
                AsyncImage(
                    model = R.drawable.img_companion_aura,
                    contentDescription = "Companion aura background",
                    placeholder = previewCompanion,
                    error = previewCompanion,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDA0B0D1D), Color(0x66160D2A))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            label = if (settings.companionEnabled) "Companion ON" else "Companion OFF",
                            accentColor = NovaRose,
                            icon = Icons.Rounded.AutoAwesome
                        )
                        Text(
                            text = "${settings.companionName} • ${settings.companionPersonality.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Jokes, motivation, greetings & friendly daily chat",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE3D7F8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SmartToy, "Open Companion", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Complete Modules Grid
        item {
            SectionHeader(title = "All Modules", subtitle = "$messageCount messages • $projectCount saved files")
            Spacer(Modifier.height(10.dp))
            val modules = listOf(
                ModuleTile("Coding Studio", "Kotlin, Python, JS & Fix", Icons.Rounded.Code, ElectricCyan, "coding"),
                ModuleTile("Website Builder", "Live HTML/CSS preview", Icons.Rounded.Language, NeonViolet, "website"),
                ModuleTile("Docs & Image AI", "PDF, Vision & Math", Icons.Rounded.Description, AmberPulse, "documents"),
                ModuleTile("3D Orb & Float", if (isFloatingRunning) "Running now" else "Overlay mode", Icons.Rounded.AutoAwesome, NovaRose, "avatar"),
                ModuleTile("Smart Memory", "Edit & control context", Icons.Rounded.Psychology, EmeraldGlow, "memory"),
                ModuleTile("Device Controls", "Apps, Media & Dialer", Icons.Rounded.PhoneAndroid, ElectricCyan, "controls"),
                ModuleTile("File Manager", "Saved code & backups", Icons.Rounded.FolderOpen, NeonViolet, "files"),
                ModuleTile("Settings & Keys", "Models, Voice & Privacy", Icons.Rounded.Settings, AmberPulse, "settings")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_${tile.route}"),
                                onClick = { onNavigate(tile.route) },
                                contentPadding = 14
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tile.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tile.icon, contentDescription = tile.title, tint = tile.accent, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String
)

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    label: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 12) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = sub, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
