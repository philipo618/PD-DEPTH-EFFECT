package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.PdCrimson

/**
 * Midnight obsidian-sapphire atmospheric backdrop with sweeping diagonal electric-blue
 * aurora ribbons across the top behind headers, matching the PD Depth Effect 3D bubble style.
 * Adapts gracefully to Light theme palettes without hardcoding dark text surfaces.
 */
@Composable
fun PdSapphireBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val primary = cs.primary
    val deepBase = if (isDark) Color(0xFF020714) else cs.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(deepBase),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (isDark) {
                // Deep midnight base gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF030D24),
                            0.30f to Color(0xFF020817),
                            1.0f to Color(0xFF01050F),
                        )
                    )
                )

                // Large top-right electric royal-blue aurora bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.42f),
                            Color(0xFF0B46B8).copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.78f, h * 0.06f),
                        radius = w * 0.85f,
                    ),
                    center = Offset(w * 0.78f, h * 0.06f),
                    radius = w * 0.85f,
                )

                // Secondary subtle top-left glow behind wordmark / back arrow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1A6DFF).copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.18f, h * 0.05f),
                        radius = w * 0.62f,
                    ),
                    center = Offset(w * 0.18f, h * 0.05f),
                    radius = w * 0.62f,
                )

                // Sweeping diagonal luminous aurora ribbon #1
                val ribbon1 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.20f)
                    cubicTo(
                        w * 0.24f, h * 0.12f,
                        w * 0.56f, h * 0.02f,
                        w * 1.1f, h * 0.07f,
                    )
                    lineTo(w * 1.1f, h * 0.13f)
                    cubicTo(
                        w * 0.56f, h * 0.07f,
                        w * 0.24f, h * 0.17f,
                        -w * 0.1f, h * 0.26f,
                    )
                    close()
                }
                drawPath(
                    path = ribbon1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF007BFF).copy(alpha = 0.28f),
                            Color(0xFF38BDF8).copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        start = Offset(0f, h * 0.22f),
                        end = Offset(w, h * 0.05f),
                    ),
                )

                // Crisp thin light-streak highlight running along the ribbon crest
                val crest = Path().apply {
                    moveTo(-w * 0.05f, h * 0.19f)
                    cubicTo(
                        w * 0.30f, h * 0.11f,
                        w * 0.60f, h * 0.03f,
                        w * 1.05f, h * 0.08f,
                    )
                }
                drawPath(
                    path = crest,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF60A5FA).copy(alpha = 0.38f),
                            Color(0xFF93C5FD).copy(alpha = 0.52f),
                            Color.Transparent,
                        )
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )

                // Soft deep ambient glow near the bottom behind the bubble dock
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.96f),
                        radius = w * 0.72f,
                    ),
                    center = Offset(w * 0.5f, h * 0.96f),
                    radius = w * 0.72f,
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to primary.copy(alpha = 0.13f),
                            0.36f to cs.background,
                            1.0f to cs.background,
                        )
                    )
                )
            }
        }
        content()
    }
}

/**
 * Glossy dual-tone "PD" wordmark (electric sky-blue "P" + vivid coral-red "D")
 * with subtle 3D inner glow shadow.
 */
@Composable
fun PdWordmarkLogo(
    fontSizeSp: Float = 32f,
    modifier: Modifier = Modifier,
) {
    val wordmark = buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = Color(0xFF1A91FF),
                fontWeight = FontWeight.Black,
                shadow = Shadow(
                    color = ElectricBlue.copy(alpha = 0.55f),
                    offset = Offset(0f, 3f),
                    blurRadius = 10f,
                ),
            )
        ) {
            append("P")
        }
        withStyle(
            SpanStyle(
                color = PdCrimson,
                fontWeight = FontWeight.Black,
                shadow = Shadow(
                    color = PdCrimson.copy(alpha = 0.48f),
                    offset = Offset(0f, 3f),
                    blurRadius = 10f,
                ),
            )
        ) {
            append("D")
        }
    }
    Text(
        text = wordmark,
        style = TextStyle(
            fontFamily = OutfitFont,
            fontSize = fontSizeSp.sp,
            letterSpacing = (-2.2).sp,
            lineHeight = (fontSizeSp * 1.02f).sp,
        ),
        modifier = modifier,
    )
}

/**
 * Puffy 3D glossy bubble/inflated-glass card container with vertical depth gradient,
 * bright top specular inner highlight rim, subtle bottom bounce edge, and luminous outer border.
 */
@Composable
fun PdGlowingCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val shape = RoundedCornerShape(cornerRadius)
    val outerGlowColor = borderColor ?: if (isDark) cs.primary else cs.outline
    val resolvedBorderBrush = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to (borderColor ?: Color(0xFF60A5FA)).copy(alpha = 0.62f),
                0.35f to outerGlowColor.copy(alpha = 0.34f),
                1.0f to outerGlowColor.copy(alpha = 0.22f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                outerGlowColor.copy(alpha = 0.55f),
                outerGlowColor.copy(alpha = 0.28f),
            )
        )
    }
    val resolvedBgBrush = if (containerColor != null) {
        Brush.verticalGradient(
            listOf(
                containerColor,
                containerColor.copy(alpha = (containerColor.alpha * 0.90f).coerceAtLeast(0.75f)),
            )
        )
    } else if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF132A52).copy(alpha = 0.92f),
                0.45f to Color(0xFF0A1935).copy(alpha = 0.90f),
                1.0f to Color(0xFF061024).copy(alpha = 0.94f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White, cs.surfaceVariant.copy(alpha = 0.55f))
        )
    }

    Box(
        modifier = modifier
            .then(
                if (isDark) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = outerGlowColor.copy(alpha = 0.38f),
                        spotColor = outerGlowColor.copy(alpha = 0.48f),
                        clip = false,
                    )
                } else {
                    Modifier.shadow(
                        elevation = 3.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.12f),
                        clip = false,
                    )
                }
            )
            .clip(shape)
            .background(resolvedBgBrush)
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx()
                if (isDark) {
                    // Upper glossy dome sheen
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.14f),
                                0.22f to Color(0xFF93C5FD).copy(alpha = 0.05f),
                                0.50f to Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.55f,
                        ),
                        cornerRadius = CornerRadius(r, r),
                    )
                    // Subtle inner bottom bounce rim
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                outerGlowColor.copy(alpha = 0.28f),
                                Color.Transparent,
                            )
                        ),
                        start = Offset(r * 0.8f, size.height - 1.dp.toPx()),
                        end = Offset(size.width - r * 0.8f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                } else {
                    // Crisp inner white top sheen on light theme
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.90f),
                                Color.Transparent,
                            )
                        ),
                        start = Offset(r * 0.8f, 1.dp.toPx()),
                        end = Offset(size.width - r * 0.8f, 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            .border(width = 1.dp, brush = resolvedBorderBrush, shape = shape),
    ) {
        content()
    }
}

/**
 * Inflated glossy pill-row container designed to sit inside grouped Settings bubble cards,
 * reproducing the puffy layered capsule look of the reference design.
 */
@Composable
fun PdBubbleInsetRow(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    accentGlow: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val shape = RoundedCornerShape(cornerRadius)
    val rim = accentGlow ?: if (isDark) Color(0xFF4F8DFF) else cs.outline
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF152B52).copy(alpha = 0.72f),
                0.5f to Color(0xFF0B1934).copy(alpha = 0.68f),
                1.0f to Color(0xFF08142B).copy(alpha = 0.78f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.95f), cs.surfaceVariant.copy(alpha = 0.40f))
        )
    }
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        rim.copy(alpha = if (isDark) 0.42f else 0.32f),
                        rim.copy(alpha = if (isDark) 0.16f else 0.18f),
                    )
                ),
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                if (isDark) {
                    val r = cornerRadius.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent,
                            )
                        ),
                        start = Offset(r * 0.7f, 1.dp.toPx()),
                        end = Offset(size.width - r * 0.7f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            .then(clickMod),
        content = content,
    )
}

/**
 * Custom 3D puffy bubble toggle switch with glowing cobalt-to-sky capsule track,
 * upper specular dome reflection, and spring-animated spherical white thumb.
 * Guarantees at least a 48.dp touch target for accessibility.
 */
@Composable
fun PdBubbleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bubbleSwitchProgress",
    )
    val trackStart by animateColorAsState(
        targetValue = when {
            checked -> Color(0xFF0A4BFF)
            isDark -> Color(0xFF0E1D38)
            else -> Color(0xFFCBD5E1)
        },
        animationSpec = tween(180),
        label = "bubbleSwitchStart",
    )
    val trackEnd by animateColorAsState(
        targetValue = when {
            checked -> Color(0xFF33B5FF)
            isDark -> Color(0xFF1A2D4F)
            else -> Color(0xFF94A3B8)
        },
        animationSpec = tween(180),
        label = "bubbleSwitchEnd",
    )
    val rimColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF93D5FF).copy(alpha = 0.85f)
        else if (isDark) Color(0xFF476494).copy(alpha = 0.55f)
        else Color.White.copy(alpha = 0.65f),
        animationSpec = tween(180),
        label = "bubbleSwitchRim",
    )

    val trackShape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .then(
                    if (checked && enabled) {
                        Modifier.shadow(
                            elevation = 9.dp,
                            shape = trackShape,
                            ambientColor = ElectricBlue.copy(alpha = 0.60f),
                            spotColor = Color(0xFF38BDF8).copy(alpha = 0.72f),
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (enabled) 1f else 0.5f },
            ) {
                val w = size.width
                val h = size.height
                val r = h / 2f

                // Outer capsule gradient fill
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(trackStart, trackEnd),
                    ),
                    cornerRadius = CornerRadius(r, r),
                )

                // Top bubble dome highlight sheen along track
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = if (checked) 0.42f else 0.16f),
                            0.46f to Color.Transparent,
                        ),
                        startY = 0f,
                        endY = h * 0.55f,
                    ),
                    topLeft = Offset(2.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(w - 4.dp.toPx(), h * 0.50f),
                    cornerRadius = CornerRadius(r, r),
                )

                // Crisp rim border
                drawRoundRect(
                    color = rimColor,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.15.dp.toPx()),
                )

                // Thumb math
                val thumbRadius = (h / 2f) - 3.dp.toPx()
                val minX = 3.dp.toPx() + thumbRadius
                val maxX = w - 3.dp.toPx() - thumbRadius
                val cx = minX + (maxX - minX) * progress
                val cy = h / 2f

                // Soft drop shadow beneath spherical thumb
                drawCircle(
                    color = Color(0xFF00143A).copy(alpha = 0.42f),
                    radius = thumbRadius + 1.dp.toPx(),
                    center = Offset(cx, cy + 1.5.dp.toPx()),
                )

                // Puffy 3D white sphere thumb with subtle blue underside bounce
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White,
                            0.68f to Color(0xFFF1F7FF),
                            1.0f to Color(0xFFC6DEFF),
                        ),
                        center = Offset(cx - thumbRadius * 0.28f, cy - thumbRadius * 0.28f),
                        radius = thumbRadius * 1.45f,
                    ),
                    radius = thumbRadius,
                    center = Offset(cx, cy),
                )

                // Glossy top-left specular bubble dot on thumb
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = thumbRadius * 0.28f,
                    center = Offset(cx - thumbRadius * 0.28f, cy - thumbRadius * 0.28f),
                )
            }
        }
    }
}

/**
 * Tactile 3D glossy bubble pill button with cobalt-to-sky gradient, bright ice-blue rim,
 * curved dome gloss reflection, outer aura glow, and spring press bounce.
 */
@Composable
fun PdBubbleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    startColor: Color = Color(0xFF1A6DFF),
    endColor: Color = Color(0xFF39A9FF),
    rimColor: Color = Color(0xFFB3DCFF),
    height: Dp = 44.dp,
    horizontalPadding: Dp = 18.dp,
    fontSizeSp: Float = 13f,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "bubbleButtonScale",
    )
    val shape = RoundedCornerShape(50)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = if (pressed) 4.dp else 12.dp,
                shape = shape,
                ambientColor = startColor.copy(alpha = 0.55f),
                spotColor = endColor.copy(alpha = 0.72f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to endColor,
                        0.52f to startColor,
                        1.0f to startColor.copy(alpha = 0.92f),
                    )
                )
            )
            .drawWithContent {
                drawContent()
                val h = size.height
                val w = size.width
                // Upper curved glossy bubble dome highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.44f),
                            0.55f to Color.White.copy(alpha = 0.08f),
                            1.0f to Color.Transparent,
                        ),
                        startY = 0f,
                        endY = h * 0.54f,
                    ),
                    topLeft = Offset(3.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(w - 6.dp.toPx(), h * 0.48f),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            }
            .border(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        rimColor.copy(alpha = 0.92f),
                        rimColor.copy(alpha = 0.42f),
                    )
                ),
                shape = shape,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .height(height)
            .padding(horizontal = horizontalPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Puffy 3D rounded-square glowing icon cube with inner radial color bloom,
 * upper specular glass sheen, and crisp luminous tinted rim border.
 */
@Composable
fun PdGlowingIconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = 42.dp,
    cornerRadius: Dp = 13.dp,
    iconSize: Dp = 21.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = tint.copy(alpha = 0.45f),
                spotColor = tint.copy(alpha = 0.55f),
            )
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.42f),
                        tint.copy(alpha = 0.20f),
                        Color(0xFF06152F).copy(alpha = 0.85f),
                    ),
                    radius = 120f,
                )
            )
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx()
                // Upper curved glass reflection arc
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.34f),
                            0.55f to Color.Transparent,
                        ),
                        startY = 0f,
                        endY = this.size.height * 0.48f,
                    ),
                    topLeft = Offset(1.5.dp.toPx(), 1.dp.toPx()),
                    size = Size(this.size.width - 3.dp.toPx(), this.size.height * 0.44f),
                    cornerRadius = CornerRadius(r, r),
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = 0.78f),
                        tint.copy(alpha = 0.32f),
                    )
                ),
                shape = shape,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.94f),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    // Subtle tint blend vibe via backing glow
                },
        )
        // Bright colored core icon overlay for vibrant neon-bubble pop
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.88f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Crisp section header with glowing icon badge, bold heading, and optional "See All →" action.
 */
@Composable
fun PdSectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
            )
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(0.dp, Color.Transparent),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
