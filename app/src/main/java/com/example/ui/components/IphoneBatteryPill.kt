package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Native Jetpack Compose horizontal iPhone-inspired Battery indicator wrapped in
 * a dark translucent grey pill frame with optional percentage label.
 *
 * Visual states:
 * - Not charging: neutral white fill (coral-red <= 20%), no bolt, static grey pill frame, zero animation.
 * - Charging start (~2.8s): brief green electrical pulse segments sweeping into the battery body.
 * - Ongoing charging: emerald fill, crisp white lightning bolt, AND an animated rotating
 *   multi-color gradient ring sweeping smoothly around the translucent grey pill frame.
 * - Fully charged (while plugged in): full emerald fill with calm steady rotating rim highlight.
 */
@Composable
fun IphoneBatteryPill(
    percent: Int,
    isCharging: Boolean,
    isFull: Boolean,
    showPercentage: Boolean,
    modifier: Modifier = Modifier,
) {
    val clampedPercent = percent.coerceIn(0, 100)
    val fillFraction = clampedPercent / 100f

    // Detect fresh charger connection to play a short ~2.8s initial charging pulse effect
    var wasCharging by remember { mutableStateOf(isCharging) }
    var showInitialPulse by remember { mutableStateOf(false) }
    var pulseProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isCharging) {
        if (isCharging && !wasCharging) {
            showInitialPulse = true
            val steps = 36
            repeat(steps) { idx ->
                pulseProgress = idx / steps.toFloat()
                delay(75L)
            }
            showInitialPulse = false
            pulseProgress = 0f
        } else if (!isCharging) {
            showInitialPulse = false
            pulseProgress = 0f
        }
        wasCharging = isCharging
    }

    // Smooth rotating multi-color gradient border around the grey pill frame ONLY while charging
    val rotationDeg = if (isCharging) {
        val transition = rememberInfiniteTransition(label = "battery_charging_ring")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isFull) 3600 else 2200,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "charging_ring_angle",
        ).value
    } else {
        0f
    }

    // Subtle shimmer inside the charging fill
    val fillPulse = if (isCharging && !isFull) {
        val transition = rememberInfiniteTransition(label = "battery_fill_pulse")
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "fill_pulse_alpha",
        ).value
    } else {
        1.0f
    }

    val pillShape = RoundedCornerShape(50)
    val baseFill = Color(0xFF212A35).copy(alpha = 0.66f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(pillShape)
            .background(baseFill)
            .drawWithCache {
                val strokePx = if (isCharging) 2.2.dp.toPx() else 0.9.dp.toPx()
                val glowStrokePx = 4.5.dp.toPx()
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val staticBorderColor = Color.White.copy(alpha = 0.24f)
                val chargingSweep = Brush.sweepGradient(
                    0.00f to Color(0xFF22C55E),
                    0.18f to Color(0xFF86EFAC),
                    0.32f to Color(0xFF22D3EE),
                    0.50f to Color(0xFF10B981).copy(alpha = 0.35f),
                    0.72f to Color(0xFF34D399),
                    0.88f to Color(0xFFA3E635),
                    1.00f to Color(0xFF22C55E),
                )
                onDrawWithContent {
                    drawContent()
                    if (isCharging) {
                        val inset = strokePx * 0.5f
                        val rectTopLeft = Offset(inset, inset)
                        val rectSize = Size(size.width - strokePx, size.height - strokePx)
                        rotate(degrees = rotationDeg, pivot = Offset(size.width / 2f, size.height / 2f)) {
                            // Soft restrained outer emerald aura inside the pill edge
                            drawRoundRect(
                                brush = chargingSweep,
                                topLeft = rectTopLeft,
                                size = rectSize,
                                cornerRadius = radius,
                                alpha = 0.32f,
                                style = Stroke(width = glowStrokePx),
                            )
                            // Crisp traveling multi-color charging rim
                            drawRoundRect(
                                brush = chargingSweep,
                                topLeft = rectTopLeft,
                                size = rectSize,
                                cornerRadius = radius,
                                alpha = 0.96f,
                                style = Stroke(width = strokePx),
                            )
                        }
                    } else {
                        val inset = strokePx * 0.5f
                        drawRoundRect(
                            color = staticBorderColor,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = radius,
                            style = Stroke(width = strokePx),
                        )
                    }
                }
            }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("iphone_battery_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showPercentage) {
                Text(
                    text = "$clampedPercent%",
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                )
            }
            HorizontalBatteryGlyph(
                fillFraction = if (isFull && isCharging) 1f else fillFraction,
                isCharging = isCharging,
                isLow = !isCharging && clampedPercent <= 20,
                fillPulse = fillPulse,
                showInitialPulse = showInitialPulse,
                pulseProgress = pulseProgress,
            )
        }
    }
}

@Composable
private fun HorizontalBatteryGlyph(
    fillFraction: Float,
    isCharging: Boolean,
    isLow: Boolean,
    fillPulse: Float,
    showInitialPulse: Boolean,
    pulseProgress: Float,
) {
    Canvas(
        modifier = Modifier
            .size(width = 27.dp, height = 13.dp)
            .testTag("iphone_battery_glyph"),
    ) {
        val w = size.width
        val h = size.height
        val nubW = w * 0.085f
        val gap = w * 0.04f
        val bodyW = w - nubW - gap
        val strokeW = 1.2.dp.toPx()
        val bodyCorner = CornerRadius(h * 0.28f, h * 0.28f)

        // Outer translucent body border
        drawRoundRect(
            color = Color.White.copy(alpha = if (isCharging) 0.58f else 0.48f),
            topLeft = Offset(strokeW * 0.5f, strokeW * 0.5f),
            size = Size(bodyW - strokeW, h - strokeW),
            cornerRadius = bodyCorner,
            style = Stroke(width = strokeW),
        )

        // Small right terminal nub
        val nubH = h * 0.42f
        drawRoundRect(
            color = Color.White.copy(alpha = if (isCharging) 0.58f else 0.48f),
            topLeft = Offset(bodyW + gap, (h - nubH) / 2f),
            size = Size(nubW, nubH),
            cornerRadius = CornerRadius(nubW, nubW),
        )

        // Inner fill area
        val pad = strokeW + 1.1.dp.toPx()
        val maxFillW = (bodyW - pad * 2f).coerceAtLeast(1f)
        val fillH = (h - pad * 2f).coerceAtLeast(1f)
        val actualFillW = (maxFillW * fillFraction.coerceIn(0f, 1f)).coerceAtLeast(if (fillFraction > 0f) 2f else 0f)
        val fillColor = when {
            isCharging -> Color(0xFF34C759).copy(alpha = fillPulse)
            isLow -> Color(0xFFFF453A)
            else -> Color.White.copy(alpha = 0.92f)
        }

        if (actualFillW > 0f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(pad, pad),
                size = Size(actualFillW, fillH),
                cornerRadius = CornerRadius(h * 0.16f, h * 0.16f),
            )
        }

        // Brief charging-start electrical pulse segments traveling into the battery body
        if (showInitialPulse) {
            val headX = pad + maxFillW * ((pulseProgress * 2.2f) % 1f)
            for (seg in 0..2) {
                val segX = headX - seg * 5.dp.toPx()
                if (segX in pad..(bodyW - pad)) {
                    val fade = (1f - abs(seg) * 0.3f).coerceIn(0.25f, 1f)
                    drawLine(
                        color = Color(0xFFB9FBC0).copy(alpha = fade),
                        start = Offset(segX, pad + 1f),
                        end = Offset(segX, h - pad - 1f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Crisp white lightning bolt inside the battery while charging
        if (isCharging) {
            val cx = bodyW * 0.5f
            val cy = h * 0.5f
            val bh = h * 0.72f
            val bw = bh * 0.52f
            val bolt = Path().apply {
                moveTo(cx + bw * 0.12f, cy - bh * 0.50f)
                lineTo(cx - bw * 0.45f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.04f, cy + bh * 0.06f)
                lineTo(cx - bw * 0.14f, cy + bh * 0.50f)
                lineTo(cx + bw * 0.45f, cy - bh * 0.06f)
                lineTo(cx + bw * 0.04f, cy - bh * 0.06f)
                close()
            }
            // Subtle dark backing for high legibility even over green/empty seam
            drawPath(path = bolt, color = Color(0xFF0A1F12).copy(alpha = 0.45f), style = Stroke(width = 1.4.dp.toPx()))
            drawPath(path = bolt, color = Color.White)
        }
    }
}
