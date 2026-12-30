package com.example.ui.screens

import android.view.KeyEvent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.model.AppLaunchInfo
import com.example.data.model.DeviceTelemetry
import com.example.data.model.PendingDeviceAction
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import java.util.Locale

@Composable
fun ControlsScreen(
    telemetry: DeviceTelemetry,
    installedApps: List<AppLaunchInfo>,
    reminders: List<ReminderEntity>,
    onBack: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onLaunchPackage: (String, String?) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onSetAlarm: (Int, Int, String) -> Unit,
    onMediaKey: (Int) -> Unit,
    onSetVolume: (Int) -> Unit,
    onRequestAction: (PendingDeviceAction) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ytQuery by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var smsInput by remember { mutableStateOf("") }
    var alarmHour by remember { mutableStateOf("7") }
    var alarmMin by remember { mutableStateOf("00") }
    var reminderTitle by remember { mutableStateOf("") }
    var volumeDraft by remember(telemetry.volumeCurrent) { mutableFloatStateOf(telemetry.volumeCurrent.toFloat()) }

    val filteredApps = remember(installedApps, appFilter) {
        if (appFilter.isBlank()) installedApps.take(12)
        else installedApps.filter { it.label.contains(appFilter, ignoreCase = true) }.take(20)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Android Controls", style = MaterialTheme.typography.headlineSmall)
                    Text("Real intents, telemetry & media control", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onRefreshTelemetry) { Icon(Icons.Rounded.Refresh, "Refresh device info") }
            }
        }

        // Device Telemetry
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${telemetry.manufacturer} ${telemetry.model}", style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        label = "${telemetry.batteryPercent}% ${if (telemetry.isCharging) "⚡" else ""}",
                        accentColor = if (telemetry.batteryPercent > 20) EmeraldGlow else AmberPulse
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Android ${telemetry.androidVersion} (SDK ${telemetry.sdkInt}) • ${telemetry.networkLabel}\n" +
                        "RAM: ${String.format(Locale.US, "%.1f", telemetry.usedRamGb)} / ${String.format(Locale.US, "%.1f", telemetry.totalRamGb)} GB • " +
                        "Storage Free: ${String.format(Locale.US, "%.1f", telemetry.freeStorageGb)} GB\n" +
                        "Battery Temp: ${String.format(Locale.US, "%.1f", telemetry.batteryTempC)}°C • Health: ${telemetry.batteryHealth}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Media Playback & Volume
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Media & Volume Control", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous track", modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                        Icon(Icons.Rounded.PlayArrow, "Play or pause", tint = ElectricCyan, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                        Icon(Icons.Rounded.SkipNext, "Next track", modifier = Modifier.size(30.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = ElectricCyan)
                    Slider(
                        value = volumeDraft,
                        onValueChange = { volumeDraft = it },
                        onValueChangeFinished = { onSetVolume(volumeDraft.toInt()) },
                        valueRange = 0f..telemetry.volumeMax.coerceAtLeast(1).toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Text("${volumeDraft.toInt()}/${telemetry.volumeMax}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // YouTube & Quick Shortcuts
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("YouTube & Quick Launch", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ytQuery,
                        onValueChange = { ytQuery = it },
                        label = { Text("Search YouTube") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSearchYouTube(ytQuery) }) {
                        Icon(Icons.Rounded.Search, "Search YouTube")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onLaunchPackage("com.whatsapp", "https://web.whatsapp.com") }, modifier = Modifier.weight(1f)) { Text("WhatsApp") }
                    Button(onClick = { onLaunchPackage("com.instagram.android", "https://www.instagram.com") }, modifier = Modifier.weight(1f)) { Text("Instagram") }
                    Button(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CameraAlt, "Camera", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Alarm & Reminders
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Alarm & Local Reminders", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = alarmHour,
                        onValueChange = { alarmHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hr") },
                        singleLine = true,
                        modifier = Modifier.width(72.dp)
                    )
                    OutlinedTextField(
                        value = alarmMin,
                        onValueChange = { alarmMin = it.filter(Char::isDigit).take(2) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.width(72.dp)
                    )
                    Button(
                        onClick = {
                            onSetAlarm(alarmHour.toIntOrNull() ?: 7, alarmMin.toIntOrNull() ?: 0, "Vavasiya AI Alarm")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Alarm, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Set Alarm")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reminderTitle,
                        onValueChange = { reminderTitle = it },
                        label = { Text("Add quick reminder") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (reminderTitle.isNotBlank()) {
                            onAddReminder(reminderTitle, "Today")
                            reminderTitle = ""
                        }
                    }) { Text("Add") }
                }
                reminders.take(5).forEach { rem ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = rem.isDone, onCheckedChange = { onToggleReminder(rem) })
                        Text(rem.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onDeleteReminder(rem) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete reminder", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Call & SMS Preparation (always confirmation-gated!)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Call & SMS Preparation (Confirmed)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = smsInput,
                    onValueChange = { smsInput = it },
                    label = { Text("SMS message (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (phoneInput.isNotBlank()) {
                                onRequestAction(PendingDeviceAction.CallNumber(phoneInput, phoneInput))
                            }
                        },
                        enabled = phoneInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call")
                    }
                    Button(
                        onClick = {
                            if (phoneInput.isNotBlank()) {
                                onRequestAction(PendingDeviceAction.SendSms(phoneInput, smsInput))
                            }
                        },
                        enabled = phoneInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sms, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SMS")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenNotificationSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Notification Access Settings")
                }
            }
        }

        // Installed Apps Launcher
        item {
            Text("Installed Apps", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                label = { Text("Search installed apps") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredApps, key = { it.packageName }) { app ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onLaunchPackage(app.packageName, null) },
                contentPadding = 12
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.Launch, "Launch ${app.label}", tint = ElectricCyan)
                }
            }
        }
    }
}
