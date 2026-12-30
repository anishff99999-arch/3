package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NovaRose

@Composable
fun HubScreen(
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        HubItem("Companion Mode", "Cute friendly virtual AI companion, jokes, greetings & custom personality", Icons.Rounded.AutoAwesome, NovaRose, "companion"),
        HubItem("AI Coding Studio", "Generate, debug, explain & fix Kotlin, Python, Java, JS, React & Compose", Icons.Rounded.Code, ElectricCyan, "coding"),
        HubItem("AI Website Builder", "Build responsive HTML/CSS/JS websites with live WebView preview & export", Icons.Rounded.Language, NeonViolet, "website"),
        HubItem("Document & Image AI", "Analyze PDFs, photos, summarize text, translate & solve math problems", Icons.Rounded.Description, AmberPulse, "documents"),
        HubItem("Smart Android Controls", "Launch apps, media playback, volume, battery info, alarms, call & SMS", Icons.Rounded.PhoneAndroid, EmeraldGlow, "controls"),
        HubItem("Smart Memory", "User-controlled memories, custom instructions & context toggles", Icons.Rounded.Psychology, ElectricCyan, "memory"),
        HubItem("File Manager & Exports", "Browse, preview, share & delete saved code, websites & backups", Icons.Rounded.FolderOpen, NeonViolet, "files"),
        HubItem("Settings, Models & Privacy", "Gemini models, encrypted BYOK keys, voice picker, permissions & theme", Icons.Rounded.Settings, AmberPulse, "settings")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Vavasiya AI Studio",
                subtitle = "Every tool runs natively on Android with real AI & device controls"
            )
            Spacer(Modifier.height(4.dp))
        }
        entries.forEach { item ->
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_item_${item.route}"),
                    onClick = { onNavigate(item.route) },
                    contentPadding = 16
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(item.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = "Open ${item.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class HubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String
)
