package com.example.core.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class FloatingAssistantService : Service() {

    private var windowManager: WindowManager? = null
    private var orbView: FloatingOrbView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            removeOverlay()
            _isRunning.value = false
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val sizeDp = intent?.getIntExtra(EXTRA_ORB_SIZE_DP, 64) ?: 64
        val showOverlay = intent?.getBooleanExtra(EXTRA_SHOW_OVERLAY, true) ?: true

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            _isRunning.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting foreground notification", e)
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        if (showOverlay && Settings.canDrawOverlays(this)) {
            attachFloatingOrb(sizeDp.coerceIn(48, 96))
        } else {
            removeOverlay()
        }

        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachFloatingOrb(sizeDp: Int) {
        try {
            if (orbView != null) {
                removeOverlay()
            }
            val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
            windowManager = wm
            val density = resources.displayMetrics.density
            val sizePx = (sizeDp * density).toInt()

            val params = WindowManager.LayoutParams(
                sizePx,
                sizePx,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (20 * density).toInt()
                y = (260 * density).toInt()
            }
            layoutParams = params

            val view = FloatingOrbView(this)
            var initialX = 0
            var initialY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            var moved = false

            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        moved = false
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchStartX).toInt()
                        val dy = (event.rawY - touchStartY).toInt()
                        if (abs(dx) > 8 || abs(dy) > 8) moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        try {
                            wm.updateViewLayout(view, params)
                        } catch (_: Exception) {
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            val launch = Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(EXTRA_OPEN_VOICE, true)
                            }
                            try {
                                startActivity(launch)
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed launching MainActivity from floating orb", e)
                            }
                        }
                        true
                    }

                    else -> false
                }
            }

            wm.addView(view, params)
            orbView = view
        } catch (e: Exception) {
            Log.e(TAG, "Could not attach floating orb overlay", e)
        }
    }

    private fun removeOverlay() {
        try {
            orbView?.stopAnimation()
            if (orbView != null) {
                windowManager?.removeView(orbView)
            }
        } catch (e: Exception) {
            Log.w(TAG, "removeOverlay warning", e)
        } finally {
            orbView = null
        }
    }

    override fun onDestroy() {
        removeOverlay()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.assistant_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.assistant_service_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingAssistantService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.assistant_service_title))
            .setContentText(getString(R.string.assistant_service_text))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.action_open), openPending)
            .addAction(0, getString(R.string.action_stop), stopPending)
            .build()
    }

    private class FloatingOrbView(context: Context) : View(context) {
        private var phase = 0f
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = Color.parseColor("#CC22D3EE")
        }
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 255, 255, 255)
        }
        private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 3200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            animator.start()
        }

        fun stopAnimation() {
            animator.cancel()
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val baseR = (minOf(width, height) * 0.34f)
            val pulse = baseR * (1f + 0.08f * sin(phase * 2f))

            glowPaint.shader = RadialGradient(
                cx, cy, baseR * 1.45f,
                intArrayOf(
                    Color.argb(150, 139, 92, 246),
                    Color.argb(70, 34, 211, 238),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, baseR * 1.45f, glowPaint)

            corePaint.shader = LinearGradient(
                cx - pulse, cy - pulse, cx + pulse, cy + pulse,
                intArrayOf(
                    Color.parseColor("#FF22D3EE"),
                    Color.parseColor("#FF8B5CF6"),
                    Color.parseColor("#FFE879F9")
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, pulse, corePaint)

            canvas.save()
            canvas.rotate(Math.toDegrees(phase.toDouble()).toFloat(), cx, cy)
            ringPaint.color = Color.argb(180, 34, 211, 238)
            canvas.drawOval(
                cx - baseR * 1.15f,
                cy - baseR * 0.42f,
                cx + baseR * 1.15f,
                cy + baseR * 0.42f,
                ringPaint
            )
            canvas.restore()

            val hx = cx - baseR * 0.32f + cos(phase) * 2f
            val hy = cy - baseR * 0.32f + sin(phase) * 2f
            canvas.drawCircle(hx, hy, baseR * 0.22f, highlightPaint)
        }
    }

    companion object {
        private const val TAG = "FloatingService"
        private const val CHANNEL_ID = "vavasiya_assistant_channel"
        private const val NOTIFICATION_ID = 7001

        const val ACTION_START = "com.example.action.START_FLOATING"
        const val ACTION_STOP = "com.example.action.STOP_FLOATING"
        const val EXTRA_ORB_SIZE_DP = "orb_size_dp"
        const val EXTRA_SHOW_OVERLAY = "show_overlay"
        const val EXTRA_OPEN_VOICE = "open_voice"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, orbSizeDp: Int = 64, showOverlay: Boolean = true) {
            try {
                val intent = Intent(context, FloatingAssistantService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_ORB_SIZE_DP, orbSizeDp)
                    putExtra(EXTRA_SHOW_OVERLAY, showOverlay)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start FloatingAssistantService", e)
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, FloatingAssistantService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to stop FloatingAssistantService", e)
            }
        }
    }
}
