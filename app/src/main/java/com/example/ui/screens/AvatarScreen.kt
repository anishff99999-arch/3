package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AppSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.AvatarPalette
import com.example.data.model.AvatarStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VavasiyaAvatar
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NovaRose

@Composable
fun AvatarScreen(
    settings: AppSettings,
    currentEmotion: AvatarEmotion,
    audioLevel: Float,
    isFloatingRunning: Boolean,
    hasOverlayPermission: Boolean,
    onSelectStyle: (AvatarStyle) -> Unit,
    onSelectPalette: (AvatarPalette) -> Unit,
    onSelectEmotionPreview: (AvatarEmotion?) -> Unit,
    onSetOrbSize: (Int) -> Unit,
    onToggleFloatingService: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingStart by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (pendingStart) {
            pendingStart = false
            onToggleFloatingService(true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "3D AI Avatar & Floating Orb",
                subtitle = "Real-time 60fps canvas animation • Tap to interact",
                trailing = {
                    StatusPill(
                        label = currentEmotion.label,
                        accentColor = ElectricCyan,
                        icon = Icons.Rounded.AutoAwesome
                    )
                }
            )
        }

        // Showcase Canvas
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(276.dp),
                    contentAlignment = Alignment.Center
                ) {
                    VavasiyaAvatar(
                        style = settings.avatarStyle,
                        palette = settings.avatarPalette,
                        emotion = currentEmotion,
                        audioLevel = audioLevel,
                        modifier = Modifier.size(256.dp),
                        onTap = {
                            val next = when (currentEmotion) {
                                AvatarEmotion.IDLE -> AvatarEmotion.HAPPY
                                AvatarEmotion.HAPPY -> AvatarEmotion.CURIOUS
                                AvatarEmotion.CURIOUS -> AvatarEmotion.SPEAKING
                                else -> AvatarEmotion.IDLE
                            }
                            onSelectEmotionPreview(next)
                        }
                    )
                }
            }
        }

        // Style Switcher (3D Orb vs Holographic Face)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Avatar Mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarStyle.entries.forEach { style ->
                        val selected = settings.avatarStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .testTag("avatar_style_${style.id}")
                                .clickable { onSelectStyle(style) }
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(style.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(3.dp))
                                Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // Expression Tester
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Test Expressions & Lip-Sync", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarEmotion.entries.forEach { em ->
                        FilterChip(
                            selected = currentEmotion == em,
                            onClick = { onSelectEmotionPreview(em) },
                            label = { Text(em.label) }
                        )
                    }
                }
            }
        }

        // Color Palette
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Palette, null, tint = NovaRose, modifier = Modifier.size(20.dp))
                    Text("Lighting Palette", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarPalette.entries.forEach { palette ->
                        val selected = settings.avatarPalette == palette
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(palette.secondaryHex) else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectPalette(palette) }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(palette.primaryHex))
                                    .border(3.dp, Color(palette.secondaryHex), CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(palette.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Floating Overlay & Background Service
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Layers, null, tint = ElectricCyan)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Floating Assistant Orb", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (isFloatingRunning) "Background service active" else "Optional movable screen orb",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isFloatingRunning,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                pendingStart = true
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleFloatingService(enable)
                            }
                        },
                        modifier = Modifier.testTag("floating_orb_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        label = if (hasOverlayPermission) "Overlay Allowed" else "Overlay Needed",
                        accentColor = if (hasOverlayPermission) EmeraldGlow else AmberPulse
                    )
                    StatusPill(
                        label = if (isFloatingRunning) "Service ON" else "Service OFF",
                        accentColor = if (isFloatingRunning) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text("Floating Orb Size: ${settings.floatingOrbSizeDp} dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = settings.floatingOrbSizeDp.toFloat(),
                    onValueChange = { onSetOrbSize(it.toInt()) },
                    valueRange = 48f..96f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenOverlaySettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Overlay Perm")
                    }
                    Button(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Battery Opt")
                    }
                }
            }
        }
    }
}
