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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * - Charging start (~2.7s): brief green electrical pulse segments sweeping into the battery body.
 * - Ongoing charging: emerald fill, crisp white lightning bolt, AND a smooth green illuminated
 *   segment traveling continuously along the exact rounded pill outline (`Path` + `PathMeasure`).
 * - Fully charged (while plugged in): full emerald fill with a calm slower rim trace.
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

    // Detect fresh charger connection to play a short ~2.7s initial charging pulse effect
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

    // Continuous normalized perimeter progress (0f..1f) strictly while charging
    val perimeterProgress = if (isCharging) {
        val transition = rememberInfiniteTransition(label = "battery_charging_perimeter")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isFull) 3800 else 2400,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "charging_perimeter_progress",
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
                val staticStrokePx = 0.9.dp.toPx()
                val activeStrokePx = 1.9.dp.toPx()
                val trackStrokePx = 1.1.dp.toPx()
                val inset = if (isCharging) activeStrokePx * 0.5f else staticStrokePx * 0.5f
                val cornerR = (size.height - inset * 2f) / 2f

                // Build exact rounded-pill perimeter path matching the container geometry
                val outlinePath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = inset,
                            top = inset,
                            right = (size.width - inset).coerceAtLeast(inset + 1f),
                            bottom = (size.height - inset).coerceAtLeast(inset + 1f),
                            cornerRadius = CornerRadius(cornerR, cornerR),
                        )
                    )
                }
                val pathMeasure = PathMeasure().apply {
                    setPath(outlinePath, forceClosed = true)
                }
                val pathLength = pathMeasure.length
                val segmentPath = Path()

                val staticBorderColor = Color.White.copy(alpha = 0.24f)
                val chargingTrackColor = Color(0xFF22C55E).copy(alpha = 0.20f)
                val trailGreen = Color(0xFF16A34A)
                val midGreen = Color(0xFF34D399)
                val headGreen = Color(0xFF86EFAC)

                val trackStroke = Stroke(width = trackStrokePx)
                val staticStroke = Stroke(width = staticStrokePx)
                val tailStroke = Stroke(width = activeStrokePx * 0.92f, cap = StrokeCap.Round)
                val bodyStroke = Stroke(width = activeStrokePx, cap = StrokeCap.Round)
                val headStroke = Stroke(width = activeStrokePx * 1.1f, cap = StrokeCap.Round)
                val softRimStroke = Stroke(width = activeStrokePx + 1.6.dp.toPx(), cap = StrokeCap.Round)

                fun extractWrappedSegment(startDist: Float, segLen: Float) {
                    segmentPath.reset()
                    if (pathLength <= 0f || segLen <= 0f) return
                    val normalizedStart = ((startDist % pathLength) + pathLength) % pathLength
                    val endDist = normalizedStart + segLen.coerceAtMost(pathLength)
                    if (endDist <= pathLength) {
                        pathMeasure.getSegment(normalizedStart, endDist, segmentPath, true)
                    } else {
                        pathMeasure.getSegment(normalizedStart, pathLength, segmentPath, true)
                        pathMeasure.getSegment(0f, endDist - pathLength, segmentPath, true)
                    }
                }

                onDrawWithContent {
                    drawContent()
                    if (isCharging && pathLength > 0f) {
                        // Subtle continuous green-tinted pill track so the rim stays grounded
                        drawPath(
                            path = outlinePath,
                            color = chargingTrackColor,
                            style = trackStroke,
                        )

                        val headDist = perimeterProgress * pathLength
                        val tailLen = pathLength * 0.30f
                        val bodyLen = pathLength * 0.16f
                        val tipLen = pathLength * 0.055f

                        // 1) Faint outer tail following the exact pill curvature
                        extractWrappedSegment(headDist - tailLen, tailLen)
                        drawPath(
                            path = segmentPath,
                            color = trailGreen.copy(alpha = 0.42f),
                            style = tailStroke,
                        )

                        // 2) Subtle restrained halo along the illuminated body only
                        extractWrappedSegment(headDist - bodyLen, bodyLen)
                        drawPath(
                            path = segmentPath,
                            color = midGreen.copy(alpha = 0.22f),
                            style = softRimStroke,
                        )
                        drawPath(
                            path = segmentPath,
                            color = midGreen.copy(alpha = 0.90f),
                            style = bodyStroke,
                        )

                        // 3) Crisp bright emerald-mint leading edge
                        extractWrappedSegment(headDist - tipLen, tipLen)
                        drawPath(
                            path = segmentPath,
                            color = headGreen,
                            style = headStroke,
                        )
                    } else {
                        drawPath(
                            path = outlinePath,
                            color = staticBorderColor,
                            style = staticStroke,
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
    Box(
        modifier = Modifier
            .size(width = 27.dp, height = 13.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val nubW = w * 0.085f
                val gap = w * 0.04f
                val bodyW = w - nubW - gap
                val strokeW = 1.2.dp.toPx()
                val bodyCorner = CornerRadius(h * 0.28f, h * 0.28f)
                val bodyStroke = Stroke(width = strokeW)
                val nubH = h * 0.42f
                val pad = strokeW + 1.1.dp.toPx()
                val maxFillW = (bodyW - pad * 2f).coerceAtLeast(1f)
                val fillH = (h - pad * 2f).coerceAtLeast(1f)
                val fillCorner = CornerRadius(h * 0.16f, h * 0.16f)
                val pulseGapPx = 5.dp.toPx()
                val pulseStrokePx = 2.dp.toPx()
                val boltOutlineStroke = Stroke(width = 1.4.dp.toPx())

                val cx = bodyW * 0.5f
                val cy = h * 0.5f
                val bh = h * 0.72f
                val bw = bh * 0.52f
                val boltPath = Path().apply {
                    moveTo(cx + bw * 0.12f, cy - bh * 0.50f)
                    lineTo(cx - bw * 0.45f, cy + bh * 0.06f)
                    lineTo(cx - bw * 0.04f, cy + bh * 0.06f)
                    lineTo(cx - bw * 0.14f, cy + bh * 0.50f)
                    lineTo(cx + bw * 0.45f, cy - bh * 0.06f)
                    lineTo(cx + bw * 0.04f, cy - bh * 0.06f)
                    close()
                }
                val boltBackingColor = Color(0xFF0A1F12).copy(alpha = 0.45f)

                onDrawBehind {
                    val shellColor = Color.White.copy(alpha = if (isCharging) 0.58f else 0.48f)
                    drawRoundRect(
                        color = shellColor,
                        topLeft = Offset(strokeW * 0.5f, strokeW * 0.5f),
                        size = Size(bodyW - strokeW, h - strokeW),
                        cornerRadius = bodyCorner,
                        style = bodyStroke,
                    )

                    drawRoundRect(
                        color = shellColor,
                        topLeft = Offset(bodyW + gap, (h - nubH) / 2f),
                        size = Size(nubW, nubH),
                        cornerRadius = CornerRadius(nubW, nubW),
                    )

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
                            cornerRadius = fillCorner,
                        )
                    }

                    if (showInitialPulse) {
                        val headX = pad + maxFillW * ((pulseProgress * 2.2f) % 1f)
                        for (seg in 0..2) {
                            val segX = headX - seg * pulseGapPx
                            if (segX in pad..(bodyW - pad)) {
                                val fade = (1f - abs(seg) * 0.3f).coerceIn(0.25f, 1f)
                                drawLine(
                                    color = Color(0xFFB9FBC0).copy(alpha = fade),
                                    start = Offset(segX, pad + 1f),
                                    end = Offset(segX, h - pad - 1f),
                                    strokeWidth = pulseStrokePx,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }

                    if (isCharging) {
                        drawPath(path = boltPath, color = boltBackingColor, style = boltOutlineStroke)
                        drawPath(path = boltPath, color = Color.White)
                    }
                }
            }
            .testTag("iphone_battery_glyph"),
    )
}
