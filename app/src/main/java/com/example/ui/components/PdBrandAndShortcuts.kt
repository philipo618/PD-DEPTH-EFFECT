package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.PdCrimson

/**
 * Clean handcrafted PD monogram badge matching the brand showcase reference.
 */
@Composable
fun PdBrandBadge(
    containerColor: Color = Color(0xFF0A101C),
    accentColor: Color = PdCrimson,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    borderColor: Color = Color.White.copy(alpha = 0.14f),
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "PD",
                fontFamily = OutfitFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.42f).sp,
                letterSpacing = (-0.5).sp,
                color = accentColor,
            )
        }
    }
}

/**
 * Authentic iPhone-style translucent circular Lock Screen bottom shortcuts:
 * Flashlight (bottom-left) and Camera (bottom-right).
 *
 * These are strictly interactive live preview controls and are NEVER drawn into
 * exported wallpaper images.
 */
@Composable
fun LockScreenQuickShortcutsRow(
    isTorchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val visualSize = if (compact) 34.dp else 50.dp
    val iconSize = if (compact) 16.dp else 22.dp
    val hPad = if (compact) 14.dp else 28.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = hPad),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LockScreenShortcutPill(
            icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            contentDescription = if (isTorchOn) "Turn off flashlight" else "Turn on flashlight",
            isActive = isTorchOn,
            visualSize = visualSize,
            iconSize = iconSize,
            testTag = "lock_shortcut_torch",
            onClick = onToggleTorch,
        )
        LockScreenShortcutPill(
            icon = Icons.Rounded.PhotoCamera,
            contentDescription = "Open camera",
            isActive = false,
            visualSize = visualSize,
            iconSize = iconSize,
            testTag = "lock_shortcut_camera",
            onClick = onOpenCamera,
        )
    }
}

@Composable
private fun LockScreenShortcutPill(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    visualSize: Dp,
    iconSize: Dp,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor = if (isActive) Color.White.copy(alpha = 0.92f) else Color(0xFF0A0F18).copy(alpha = 0.56f)
    val iconTint = if (isActive) Color(0xFF0B1220) else Color.White
    val borderColor = if (isActive) Color.White else Color.White.copy(alpha = 0.24f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(bgColor)
                .border(0.85.dp, borderColor, CircleShape),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
