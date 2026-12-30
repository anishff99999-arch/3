package com.example.core.device

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.FileProvider
import com.example.data.model.AppLaunchInfo
import com.example.data.model.DeviceTelemetry
import com.example.data.model.PendingDeviceAction
import com.example.data.model.QuickCommandResult
import java.io.File
import java.util.Locale

class AndroidControlManager(private val context: Context) {

    fun getDeviceTelemetry(): DeviceTelemetry {
        var batteryPct = 0
        var charging = false
        var tempC = 0f
        var healthStr = "Good"
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) batteryPct = (level * 100) / scale
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                healthStr = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Weak"
                    BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                    else -> "Normal"
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Battery info read failed", e)
        }

        var usedRam = 0f
        var totalRam = 0f
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val gb = 1024f * 1024f * 1024f
            totalRam = mi.totalMem / gb
            usedRam = (mi.totalMem - mi.availMem) / gb
        } catch (e: Exception) {
            Log.w(TAG, "RAM info read failed", e)
        }

        var freeStorage = 0f
        var totalStorage = 0f
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val gb = 1024f * 1024f * 1024f
            totalStorage = (stat.blockCountLong * stat.blockSizeLong) / gb
            freeStorage = (stat.availableBlocksLong * stat.blockSizeLong) / gb
        } catch (e: Exception) {
            Log.w(TAG, "Storage info read failed", e)
        }

        val (online, netLabel) = checkNetworkState()

        var curVol = 0
        var maxVol = 15
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null) {
                curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Volume read failed", e)
        }

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            batteryTempC = tempC,
            batteryHealth = healthStr,
            model = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            usedRamGb = usedRam,
            totalRamGb = totalRam,
            freeStorageGb = freeStorage,
            totalStorageGb = totalStorage,
            isOnline = online,
            networkLabel = netLabel,
            volumeCurrent = curVol,
            volumeMax = maxVol
        )
    }

    private fun checkNetworkState(): Pair<Boolean, String> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false to "Offline"
            val network = cm.activeNetwork ?: return false to "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
            val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val label = when {
                !connected -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Online"
            }
            connected to label
        } catch (_: Exception) {
            true to "Online"
        }
    }

    fun getLaunchableApps(): List<AppLaunchInfo> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm).toString()
                    AppLaunchInfo(label = label, packageName = pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed listing apps", e)
            emptyList()
        }
    }

    fun launchPackage(packageName: String, fallbackUrl: String? = null): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else if (!fallbackUrl.isNullOrBlank()) {
                openUrl(fallbackUrl)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Launch failed for $packageName", e)
            if (!fallbackUrl.isNullOrBlank()) openUrl(fallbackUrl) else false
        }
    }

    fun openUrl(url: String): Boolean {
        return try {
            val fixed = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "openUrl failed", e)
            false
        }
    }

    fun searchYouTube(query: String): Boolean {
        val clean = query.trim()
        val encoded = Uri.encode(clean)
        val url = if (clean.isEmpty()) "https://www.youtube.com" else "https://www.youtube.com/results?search_query=$encoded"
        return try {
            val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage("com.google.android.youtube")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(ytIntent)
            true
        } catch (_: Exception) {
            openUrl(url)
        }
    }

    fun searchWeb(query: String): Boolean {
        val encoded = Uri.encode(query.trim())
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    fun openCamera(): Boolean {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Camera open failed", e)
                false
            }
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String = "Vavasiya Alarm"): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Alarm intent failed", e)
            false
        }
    }

    fun setTimer(seconds: Int, label: String = "Vavasiya Timer"): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Timer intent failed", e)
            false
        }
    }

    fun openDialer(number: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number.trim())}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Dialer launch failed", e)
            false
        }
    }

    fun openSmsComposer(number: String, message: String): Boolean {
        return try {
            val uri = Uri.parse("smsto:${Uri.encode(number.trim())}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "SMS launch failed", e)
            false
        }
    }

    fun dispatchMediaKey(keyCode: Int): Boolean {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            true
        } catch (e: Exception) {
            Log.w(TAG, "Media key dispatch failed", e)
            false
        }
    }

    fun setMediaVolume(level: Int): Int {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val safe = level.coerceIn(0, max)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, safe, AudioManager.FLAG_SHOW_UI)
            safe
        } catch (e: Exception) {
            Log.w(TAG, "setMediaVolume failed", e)
            level
        }
    }

    fun adjustMediaVolume(delta: Int): Int {
        val current = getDeviceTelemetry()
        return setMediaVolume(current.volumeCurrent + delta)
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            openAppSettings()
        }
    }

    fun openBatteryOptimizationSettings() {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppSettings()
        }
    }

    fun openNotificationListenerSettings() {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppSettings()
        }
    }

    fun openAppSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Could not open app settings", e)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        } catch (e: Exception) {
            Log.w(TAG, "Clipboard copy failed", e)
        }
    }

    fun shareText(title: String, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.w(TAG, "shareText failed", e)
        }
    }

    fun exportAndShareFile(fileName: String, content: String, mimeType: String = "text/plain"): Boolean {
        return try {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share $safeName").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "exportAndShareFile failed", e)
            shareText(fileName, content)
            false
        }
    }

    /**
     * Parses natural English, Hindi, or Hinglish commands for instant real Android actions.
     */
    fun tryExecuteNaturalCommand(input: String): QuickCommandResult {
        val raw = input.trim()
        val lower = raw.lowercase(Locale.ROOT)

        // YouTube search / open
        if ((lower.contains("youtube") || lower.contains("यूट्यूब")) &&
            (lower.contains("open") || lower.contains("khol") || lower.contains("search") || lower.contains("play") || lower.contains("खोल"))
        ) {
            val query = lower
                .replace(Regex("(open|kholo|khol|search|play|on|in|youtube|यूट्यूब|खोलो|पर|सर्च|चलाओ)"), "")
                .trim()
            searchYouTube(query)
            val msg = if (query.isNotBlank()) "YouTube par \"$query\" open kar diya hai! 🎬" else "YouTube open kar diya hai! 🎬"
            return QuickCommandResult(true, msg)
        }

        // WhatsApp
        if (lower.contains("whatsapp") || lower.contains("व्हाट्सएप")) {
            val ok = launchPackage("com.whatsapp", "https://web.whatsapp.com")
            return QuickCommandResult(true, if (ok) "WhatsApp launch kar diya hai! 💬" else "WhatsApp is device par nahi mila.")
        }

        // Instagram
        if (lower.contains("instagram") || lower.contains("इंस्टाग्राम")) {
            val ok = launchPackage("com.instagram.android", "https://www.instagram.com")
            return QuickCommandResult(true, if (ok) "Instagram open kar diya hai! 📸" else "Instagram open nahi ho paya.")
        }

        // Camera
        if ((lower.contains("camera") || lower.contains("कैमरा")) &&
            (lower.contains("open") || lower.contains("khol") || lower.contains("khole") || lower.contains("launch") || lower.contains("खोल"))
        ) {
            openCamera()
            return QuickCommandResult(true, "Camera open kar diya hai! 📷")
        }

        // Battery telemetry
        if (lower.contains("battery") || lower.contains("बैटरी")) {
            val info = getDeviceTelemetry()
            val chargingText = if (info.isCharging) "charging par hai ⚡" else "normal discharge par hai"
            return QuickCommandResult(
                true,
                "Abhi battery ${info.batteryPercent}% hai ($chargingText), temperature ${String.format(Locale.US, "%.1f", info.batteryTempC)}°C aur health ${info.batteryHealth} hai."
            )
        }

        // Volume controls
        if (lower.contains("volume") || lower.contains("आवाज़") || lower.contains("awaz")) {
            return when {
                lower.contains("up") || lower.contains("badha") || lower.contains("increase") || lower.contains("high") -> {
                    val v = adjustMediaVolume(2)
                    QuickCommandResult(true, "Media volume badha diya ($v). 🔊")
                }

                lower.contains("down") || lower.contains("kam") || lower.contains("low") || lower.contains("decrease") -> {
                    val v = adjustMediaVolume(-2)
                    QuickCommandResult(true, "Media volume kam kar diya ($v). 🔉")
                }

                else -> QuickCommandResult(false)
            }
        }

        // Music controls
        if (lower.contains("pause music") || lower.contains("music pause") || lower.contains("gaana rok") || lower.contains("resume music") || lower.contains("play music")) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return QuickCommandResult(true, "Media playback toggle kar diya hai! 🎵")
        }
        if (lower.contains("next song") || lower.contains("next track") || lower.contains("agla gaana")) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            return QuickCommandResult(true, "Next track par switch kar diya hai! ⏭️")
        }
        if (lower.contains("previous song") || lower.contains("prev track") || lower.contains("pichla gaana")) {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            return QuickCommandResult(true, "Previous track play kar diya hai! ⏮️")
        }

        // Alarm parsing (e.g. "alarm 7:30", "alarm lagao 7 baje")
        if (lower.contains("alarm") || lower.contains("अलार्म")) {
            val match = Regex("(\\d{1,2})(?:[:.](\\d{2}))?").find(lower)
            if (match != null) {
                val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 7
                val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
                setAlarm(h, m, "Vavasiya AI Alarm")
                return QuickCommandResult(true, String.format(Locale.US, "%02d:%02d ka alarm open kar diya hai! ⏰", h, m))
            }
        }

        // Phone call confirmation (never auto-dials without confirmation!)
        if (lower.startsWith("call ") || lower.contains("call karo") || lower.contains("phone lagao")) {
            val digits = raw.filter { it.isDigit() || it == '+' }
            if (digits.length >= 6) {
                return QuickCommandResult(
                    handled = true,
                    replyText = "Call confirm karein: $digits",
                    pendingAction = PendingDeviceAction.CallNumber(digits, digits)
                )
            }
        }

        // Offline quick math calculator if expression starts with calc or pure arithmetic
        if (lower.matches(Regex("^\\s*[\\d.+\\-*/()\\s]+\\s*$")) && lower.any { it in "+-*/" }) {
            val result = evaluateSimpleMath(lower)
            if (result != null) {
                return QuickCommandResult(true, "Answer: $result (Offline Hybrid Calculator)")
            }
        }

        return QuickCommandResult(false)
    }

    private fun evaluateSimpleMath(expr: String): String? {
        return try {
            val tokens = expr.replace(" ", "")
            val parser = object {
                var pos = 0
                fun peek(): Char = if (pos < tokens.length) tokens[pos] else '\u0000'
                fun parseExpr(): Double {
                    var x = parseTerm()
                    while (true) {
                        x = when (peek()) {
                            '+' -> { pos++; x + parseTerm() }
                            '-' -> { pos++; x - parseTerm() }
                            else -> return x
                        }
                    }
                }
                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        x = when (peek()) {
                            '*' -> { pos++; x * parseFactor() }
                            '/' -> { pos++; x / parseFactor() }
                            else -> return x
                        }
                    }
                }
                fun parseFactor(): Double {
                    if (peek() == '+') { pos++; return parseFactor() }
                    if (peek() == '-') { pos++; return -parseFactor() }
                    if (peek() == '(') {
                        pos++
                        val x = parseExpr()
                        if (peek() == ')') pos++
                        return x
                    }
                    val start = pos
                    while (peek().isDigit() || peek() == '.') pos++
                    return tokens.substring(start, pos).toDouble()
                }
            }
            val value = parser.parseExpr()
            if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "AndroidControl"
    }
}
