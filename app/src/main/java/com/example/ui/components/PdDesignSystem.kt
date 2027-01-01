package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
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
 * Midnight-sapphire atmospheric backdrop matching the PD Depth Effect visual direction.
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
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to primary.copy(alpha = 0.24f),
                0.24f to Color(0xFF0A1B3B).copy(alpha = 0.72f),
                0.55f to cs.background,
                1.0f to Color(0xFF030812),
            )
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to primary.copy(alpha = 0.12f),
                0.35f to cs.background,
                1.0f to cs.background,
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .background(bgBrush),
        content = content,
    )
}

/**
 * Iconic dual-tone "PD" wordmark (electric blue "P" + coral red "D").
 */
@Composable
fun PdWordmarkLogo(
    fontSizeSp: Float = 32f,
    modifier: Modifier = Modifier,
) {
    val wordmark = buildAnnotatedString {
        withStyle(SpanStyle(color = ElectricBlue, fontWeight = FontWeight.Black)) {
            append("P")
        }
        withStyle(SpanStyle(color = PdCrimson, fontWeight = FontWeight.Black)) {
            append("D")
        }
    }
    Text(
        text = wordmark,
        fontFamily = OutfitFont,
        fontSize = fontSizeSp.sp,
        letterSpacing = (-2.2).sp,
        lineHeight = (fontSizeSp * 1.02f).sp,
        modifier = modifier,
    )
}

/**
 * Rounded luminous glass/sapphire card container used across Home, Settings, and Studios.
 */
@Composable
fun PdGlowingCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val resolvedBg = containerColor ?: if (isDark) Color(0xFF0C1A33).copy(alpha = 0.88f) else cs.surface
    val resolvedBorder = borderColor ?: if (isDark) cs.primary.copy(alpha = 0.28f) else cs.outline
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder),
        tonalElevation = 0.dp,
        modifier = modifier,
        content = content,
    )
}

/**
 * Soft-glowing rounded-square icon tile for Settings rows and Quick Feature shortcuts.
 */
@Composable
fun PdGlowingIconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = 0.26f),
                        tint.copy(alpha = 0.12f),
                    )
                )
            )
            .border(1.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(cornerRadius)),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Crisp section header with icon badge, bold heading, and optional "See All →" action.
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
                modifier = Modifier.size(18.dp),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
