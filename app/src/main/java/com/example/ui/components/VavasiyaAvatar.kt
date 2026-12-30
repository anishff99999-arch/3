package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.model.AvatarEmotion
import com.example.data.model.AvatarPalette
import com.example.data.model.AvatarStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware-accelerated 60fps real-time AI visual engine.
 * Supports BOTH:
 *  - 3D Luminous Energy Orb (volumetric sphere, rotating plasma rings, particles, audio halo)
 *  - Holographic AI Face (translucent sci-fi glass silhouette, eye blinking, gaze tracking,
 *    head tilt, eyebrows, and real-time lip-sync waveform mouth)
 */
@Composable
fun VavasiyaAvatar(
    style: AvatarStyle,
    palette: AvatarPalette,
    emotion: AvatarEmotion,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "avatar_motion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )
    val fastPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_phase"
    )

    // Natural random eye blinking & gaze shifts
    var blinkAmount by remember { mutableFloatStateOf(0f) }
    var gazeX by remember { mutableFloatStateOf(0f) }
    var gazeY by remember { mutableFloatStateOf(0f) }
    var tappedPulse by remember { mutableStateOf(false) }

    LaunchedEffect(style) {
        if (style == AvatarStyle.HOLO_FACE) {
            while (true) {
                delay(Random.nextLong(2200L, 4800L))
                blinkAmount = 1f
                delay(120L)
                blinkAmount = 0f
                if (Random.nextFloat() < 0.35f) {
                    delay(140L)
                    blinkAmount = 1f
                    delay(110L)
                    blinkAmount = 0f
                }
            }
        }
    }

    LaunchedEffect(emotion) {
        while (true) {
            when (emotion) {
                AvatarEmotion.THINKING -> {
                    gazeX = 0.25f
                    gazeY = -0.35f
                    delay(1400L)
                    gazeX = -0.2f
                    gazeY = -0.3f
                    delay(1400L)
                }

                AvatarEmotion.CURIOUS -> {
                    gazeX = 0.32f
                    gazeY = -0.05f
                    delay(1600L)
                    gazeX = -0.1f
                    gazeY = 0f
                    delay(1500L)
                }

                else -> {
                    gazeX = Random.nextFloat() * 0.28f - 0.14f
                    gazeY = Random.nextFloat() * 0.16f - 0.08f
                    delay(2400L)
                }
            }
        }
    }

    LaunchedEffect(tappedPulse) {
        if (tappedPulse) {
            delay(300L)
            tappedPulse = false
        }
    }

    val primary = Color(palette.primaryHex)
    val secondary = Color(palette.secondaryHex)
    val accent = Color(palette.accentHex)

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Vavasiya AI ${style.label}, state ${emotion.label}"
            }
            .then(
                if (onTap != null) {
                    Modifier.pointerInput(onTap) {
                        detectTapGestures { offset ->
                            tappedPulse = true
                            val nx = ((offset.x / size.width.coerceAtLeast(1)) - 0.5f).coerceIn(-0.4f, 0.4f)
                            val ny = ((offset.y / size.height.coerceAtLeast(1)) - 0.5f).coerceIn(-0.4f, 0.4f)
                            gazeX = nx
                            gazeY = ny
                            onTap()
                        }
                    }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val effectiveLevel = when (emotion) {
                AvatarEmotion.SPEAKING -> (audioLevel.coerceAtLeast(0.32f) + 0.28f * kotlin.math.abs(sin(fastPhase * 2.2f))).coerceIn(0f, 1f)
                AvatarEmotion.LISTENING -> (audioLevel.coerceAtLeast(0.22f) + 0.18f * kotlin.math.abs(sin(fastPhase * 1.4f))).coerceIn(0f, 1f)
                AvatarEmotion.THINKING -> 0.35f + 0.2f * sin(fastPhase)
                AvatarEmotion.HAPPY, AvatarEmotion.GREETING -> 0.3f
                else -> audioLevel.coerceIn(0f, 1f)
            } + if (tappedPulse) 0.25f else 0f

            if (style == AvatarStyle.ORB_3D) {
                drawLuminousOrb(
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    phase = phase,
                    fastPhase = fastPhase,
                    emotion = emotion,
                    energy = effectiveLevel.coerceIn(0f, 1.2f)
                )
            } else {
                drawHolographicFace(
                    primary = primary,
                    secondary = secondary,
                    accent = accent,
                    phase = phase,
                    fastPhase = fastPhase,
                    emotion = emotion,
                    energy = effectiveLevel.coerceIn(0f, 1.2f),
                    blink = blinkAmount,
                    gazeX = gazeX,
                    gazeY = gazeY
                )
            }
        }
    }
}

private fun DrawScope.drawLuminousOrb(
    primary: Color,
    secondary: Color,
    accent: Color,
    phase: Float,
    fastPhase: Float,
    emotion: AvatarEmotion,
    energy: Float
) {
    val minDim = size.minDimension
    val cx = size.width / 2f
    val bobY = sin(phase) * (minDim * 0.025f)
    val cy = size.height / 2f + bobY
    val baseRadius = minDim * 0.27f
    val orbRadius = baseRadius * (1f + energy * 0.09f + sin(fastPhase) * 0.015f)

    val auraColor = when (emotion) {
        AvatarEmotion.LISTENING -> secondary
        AvatarEmotion.THINKING -> Color(0xFFFBBF24)
        AvatarEmotion.HAPPY, AvatarEmotion.GREETING -> accent
        else -> primary
    }

    // Outer ambient nebula bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                auraColor.copy(alpha = 0.42f + energy * 0.16f),
                secondary.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = baseRadius * (1.85f + energy * 0.25f)
        ),
        radius = baseRadius * (1.85f + energy * 0.25f),
        center = Offset(cx, cy)
    )

    // Reactive acoustic ripple rings
    val ringCount = if (emotion == AvatarEmotion.SPEAKING || emotion == AvatarEmotion.LISTENING) 3 else 2
    for (i in 1..ringCount) {
        val wave = ((fastPhase / (2f * PI.toFloat())) + i / ringCount.toFloat()) % 1f
        val r = orbRadius * (1.06f + wave * (0.48f + energy * 0.2f))
        drawCircle(
            color = (if (i % 2 == 0) secondary else primary).copy(alpha = (1f - wave) * (0.35f + energy * 0.2f)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2f)
        )
    }

    // Back orbital plasma ring
    val deg1 = Math.toDegrees(phase.toDouble()).toFloat()
    rotate(degrees = deg1 * 0.6f + 28f, pivot = Offset(cx, cy)) {
        drawOval(
            brush = Brush.linearGradient(listOf(secondary.copy(alpha = 0.85f), primary.copy(alpha = 0.2f), accent.copy(alpha = 0.85f))),
            topLeft = Offset(cx - orbRadius * 1.38f, cy - orbRadius * 0.44f),
            size = Size(orbRadius * 2.76f, orbRadius * 0.88f),
            style = Stroke(width = minDim * 0.012f)
        )
    }

    // Core 3D volumetric glass sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                secondary.copy(alpha = 0.92f),
                primary.copy(alpha = 0.95f),
                Color(0xFF0E1128)
            ),
            center = Offset(cx - orbRadius * 0.28f, cy - orbRadius * 0.30f),
            radius = orbRadius * 1.45f
        ),
        radius = orbRadius,
        center = Offset(cx, cy)
    )

    // Internal swirling energy filaments
    val filamentPath = Path()
    for (k in 0..2) {
        filamentPath.reset()
        val angleOffset = phase * (1.2f + k * 0.5f) + k * 2.1f
        for (step in 0..28) {
            val t = step / 28f
            val a = angleOffset + t * PI.toFloat() * 1.9f
            val rad = orbRadius * (0.18f + 0.58f * sin(t * PI.toFloat() + fastPhase * 0.5f))
            val x = cx + cos(a) * rad * 0.92f
            val y = cy + sin(a * 1.25f) * rad * 0.82f
            if (step == 0) filamentPath.moveTo(x, y) else filamentPath.lineTo(x, y)
        }
        drawPath(
            path = filamentPath,
            color = (if (k == 0) Color.White else if (k == 1) secondary else accent).copy(alpha = 0.42f + energy * 0.2f),
            style = Stroke(width = minDim * 0.012f, cap = StrokeCap.Round)
        )
    }

    // Front tilted ring
    rotate(degrees = -deg1 * 0.85f - 36f, pivot = Offset(cx, cy)) {
        drawOval(
            brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), secondary.copy(alpha = 0.7f))),
            topLeft = Offset(cx - orbRadius * 1.28f, cy - orbRadius * 0.36f),
            size = Size(orbRadius * 2.56f, orbRadius * 0.72f),
            style = Stroke(width = minDim * 0.009f)
        )
    }

    // Glossy specular glass highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
            center = Offset(cx - orbRadius * 0.34f, cy - orbRadius * 0.34f),
            radius = orbRadius * 0.42f
        ),
        radius = orbRadius * 0.42f,
        center = Offset(cx - orbRadius * 0.34f, cy - orbRadius * 0.34f)
    )

    // Orbiting light particles
    for (p in 0..7) {
        val a = phase * (if (p % 2 == 0) 1f else -1.2f) + p * (PI.toFloat() * 2f / 8f)
        val dist = orbRadius * (1.22f + 0.24f * sin(fastPhase + p))
        val px = cx + cos(a) * dist
        val py = cy + sin(a) * dist * 0.72f
        drawCircle(
            color = (if (p % 3 == 0) Color.White else if (p % 3 == 1) secondary else accent).copy(alpha = 0.85f),
            radius = minDim * (0.009f + (p % 2) * 0.004f),
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawHolographicFace(
    primary: Color,
    secondary: Color,
    accent: Color,
    phase: Float,
    fastPhase: Float,
    emotion: AvatarEmotion,
    energy: Float,
    blink: Float,
    gazeX: Float,
    gazeY: Float
) {
    val minDim = size.minDimension
    val cx = size.width / 2f
    val bobY = sin(phase) * (minDim * 0.018f)
    val tiltDeg = when (emotion) {
        AvatarEmotion.CURIOUS -> 6.5f + sin(phase) * 1.5f
        AvatarEmotion.HAPPY, AvatarEmotion.GREETING -> sin(fastPhase) * 2.5f
        AvatarEmotion.THINKING -> -4.5f + sin(phase) * 1.5f
        else -> sin(phase * 0.7f) * 2f
    }
    val cy = size.height / 2f + bobY
    val headW = minDim * 0.50f
    val headH = minDim * 0.62f

    // Holographic halo backdrop
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.42f + energy * 0.14f), secondary.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(cx, cy),
            radius = minDim * 0.48f
        ),
        radius = minDim * 0.48f,
        center = Offset(cx, cy)
    )

    rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
        // Outer translucent glass visor-head silhouette
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF191D3E), Color(0xFF0E1228), Color(0xFF1B1440)),
                start = Offset(cx - headW / 2f, cy - headH / 2f),
                end = Offset(cx + headW / 2f, cy + headH / 2f)
            ),
            topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(headW * 0.46f, headW * 0.46f)
        )

        // Glowing neon rim around holographic head
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(secondary.copy(alpha = 0.9f), primary.copy(alpha = 0.85f), accent.copy(alpha = 0.85f))
            ),
            topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(headW * 0.46f, headW * 0.46f),
            style = Stroke(width = minDim * 0.012f)
        )

        // Inner subtle face mesh curve
        drawArc(
            color = secondary.copy(alpha = 0.16f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - headW * 0.36f, cy - headH * 0.38f),
            size = Size(headW * 0.72f, headH * 0.36f),
            style = Stroke(width = 2f)
        )

        // Soft cheek aura glow when happy/speaking
        val cheekAlpha = if (emotion == AvatarEmotion.HAPPY || emotion == AvatarEmotion.GREETING) 0.38f else 0.18f
        drawCircle(accent.copy(alpha = cheekAlpha), headW * 0.11f, Offset(cx - headW * 0.28f, cy + headH * 0.08f))
        drawCircle(accent.copy(alpha = cheekAlpha), headW * 0.11f, Offset(cx + headW * 0.28f, cy + headH * 0.08f))

        // Eyes with natural blinking & gaze tracking
        val eyeY = cy - headH * 0.07f
        val eyeOffsetX = headW * 0.20f
        val eyeW = headW * 0.18f
        val baseEyeH = if (emotion == AvatarEmotion.HAPPY) headH * 0.07f else headH * 0.11f
        val eyeH = (baseEyeH * (1f - blink * 0.9f)).coerceAtLeast(3f)

        val eyeColor = if (emotion == AvatarEmotion.THINKING) Color(0xFFFBBF24) else secondary

        for (dir in listOf(-1f, 1f)) {
            val ex = cx + dir * eyeOffsetX
            val gx = gazeX * eyeW * 0.32f
            val gy = gazeY * baseEyeH * 0.3f

            if (emotion == AvatarEmotion.HAPPY && blink < 0.5f) {
                // Happy crescent arc eyes
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH * 0.4f),
                    size = Size(eyeW, eyeH * 1.4f),
                    style = Stroke(width = minDim * 0.018f, cap = StrokeCap.Round)
                )
            } else {
                // Luminous holographic eye capsule
                drawRoundRect(
                    color = eyeColor.copy(alpha = 0.24f),
                    topLeft = Offset(ex - eyeW * 0.62f, eyeY - eyeH * 0.72f),
                    size = Size(eyeW * 1.24f, eyeH * 1.44f),
                    cornerRadius = CornerRadius(eyeH, eyeH)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, eyeColor)),
                    topLeft = Offset(ex - eyeW / 2f + gx * 0.3f, eyeY - eyeH / 2f + gy * 0.3f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(eyeH, eyeH)
                )
                if (blink < 0.5f) {
                    drawCircle(
                        color = Color.White,
                        radius = (eyeH * 0.22f).coerceAtLeast(2f),
                        center = Offset(ex - eyeW * 0.16f + gx, eyeY - eyeH * 0.16f + gy)
                    )
                }
            }

            // Expressive eyebrows
            val browLift = when (emotion) {
                AvatarEmotion.CURIOUS -> if (dir > 0) -headH * 0.045f else headH * 0.01f
                AvatarEmotion.LISTENING -> -headH * 0.025f
                AvatarEmotion.THINKING -> headH * 0.015f
                else -> 0f
            }
            val browY = eyeY - baseEyeH * 0.92f + browLift
            val browPath = Path().apply {
                moveTo(ex - eyeW * 0.55f, browY + (if (emotion == AvatarEmotion.THINKING && dir < 0) -4f else 2f))
                quadraticTo(ex, browY - 7f, ex + eyeW * 0.55f, browY + (if (emotion == AvatarEmotion.THINKING && dir > 0) -4f else 2f))
            }
            drawPath(
                browPath,
                color = primary.copy(alpha = 0.8f),
                style = Stroke(width = minDim * 0.01f, cap = StrokeCap.Round)
            )
        }

        // Lip-sync animated mouth & waveform
        val mouthY = cy + headH * 0.18f
        val mouthW = headW * 0.34f
        if (emotion == AvatarEmotion.SPEAKING || (emotion == AvatarEmotion.LISTENING && energy > 0.35f)) {
            val barCount = 7
            val step = mouthW / (barCount - 1)
            for (b in 0 until barCount) {
                val centerWeight = 1f - kotlin.math.abs(b - (barCount - 1) / 2f) / 3.5f
                val h = (minDim * 0.016f) + (energy * minDim * 0.068f * centerWeight * (0.45f + 0.55f * kotlin.math.abs(sin(fastPhase * 2.5f + b))))
                val bx = cx - mouthW / 2f + b * step
                drawLine(
                    brush = Brush.verticalGradient(listOf(secondary, Color.White, accent)),
                    start = Offset(bx, mouthY - h / 2f),
                    end = Offset(bx, mouthY + h / 2f),
                    strokeWidth = minDim * 0.014f,
                    cap = StrokeCap.Round
                )
            }
        } else {
            val curveDrop = when (emotion) {
                AvatarEmotion.HAPPY, AvatarEmotion.GREETING -> headH * 0.09f
                AvatarEmotion.CURIOUS -> headH * 0.03f
                AvatarEmotion.THINKING -> headH * 0.005f
                else -> headH * 0.055f
            }
            val smilePath = Path().apply {
                moveTo(cx - mouthW * 0.45f, mouthY)
                quadraticTo(cx, mouthY + curveDrop, cx + mouthW * 0.45f, mouthY)
            }
            drawPath(
                smilePath,
                brush = Brush.horizontalGradient(listOf(secondary, Color.White, accent)),
                style = Stroke(width = minDim * 0.015f, cap = StrokeCap.Round)
            )
        }

        // Side holographic ear-nodes
        for (dir in listOf(-1f, 1f)) {
            val nx = cx + dir * (headW / 2f + minDim * 0.025f)
            drawRoundRect(
                color = (if (emotion == AvatarEmotion.LISTENING) secondary else primary).copy(alpha = 0.78f),
                topLeft = Offset(nx - minDim * 0.012f, cy - headH * 0.14f),
                size = Size(minDim * 0.024f, headH * 0.28f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
    }
}
