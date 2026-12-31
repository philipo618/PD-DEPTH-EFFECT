package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DepthProcessingState
import com.example.data.model.DepthProject
import com.example.data.model.WallpaperItem
import com.example.ui.components.DepthSceneCanvas
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.PdCrimson
import com.example.ui.viewmodel.MainUiState
import java.io.File

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onOpenActivation: () -> Unit,
    onTestLockScreen: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenSceneEffect: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLivePreview: () -> Unit,
    onSelectWallpaper: (WallpaperItem) -> Unit,
    onOpenProject: (DepthProject) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val autoDark = when (val ds = uiState.depthState) {
        is DepthProcessingState.Ready -> ds.autoClockDark
        is DepthProcessingState.Fallback -> ds.autoClockDark
        else -> false
    }
    val statusColor = when {
        uiState.lockScreenStatus.screenWakeReady -> EmeraldStatus
        uiState.config.lockScreenEnabled -> Color(0xFFF59E0B)
        else -> Color.White.copy(alpha = 0.72f)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "PD",
                        fontFamily = OutfitFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.8).sp,
                        color = PdCrimson,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PD Depth Effect",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = cs.onBackground,
                    )
                }
            }
        }

        // Hero Live Custom Lock Screen Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenLivePreview)
                    .testTag("home_hero_preview"),
            ) {
                DepthSceneCanvas(
                    config = uiState.config,
                    backgroundBitmap = uiState.baseBitmap,
                    foregroundBitmap = uiState.foregroundBitmap,
                    autoClockDark = autoDark,
                    weather = uiState.weather,
                    enableAmbientMotion = true,
                    showClockOverlay = true,
                    showSafeAreaGuides = false,
                    statusBarTopFraction = uiState.targetMetrics.statusBarTopFraction,
                    bottomSafeFraction = uiState.targetMetrics.bottomSafeFraction,
                    modifier = Modifier.fillMaxSize(),
                )

                // Live Lock Screen Status Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenActivation)
                        .testTag("home_status_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = uiState.lockScreenStatus.overallStatusLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                val proc = uiState.depthState as? DepthProcessingState.Processing
                if (proc != null) {
                    LinearProgressIndicator(
                        progress = { proc.progress },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = cs.primary,
                        trackColor = Color.Black.copy(alpha = 0.25f),
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFF060E1C).copy(alpha = 0.78f),
                                    Color(0xFF060E1C).copy(alpha = 0.94f),
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Custom Depth\nLock Screen",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 25.sp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Real depth clock, notifications & secure wake handoff.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                            )
                        }

                        Button(
                            onClick = if (uiState.lockScreenStatus.screenWakeReady) onTestLockScreen else onOpenActivation,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_primary_cta"),
                        ) {
                            Text(
                                text = if (uiState.lockScreenStatus.screenWakeReady) "Test" else "Activate",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (uiState.lockScreenStatus.screenWakeReady) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 4 Quick Action Tiles
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Lock,
                    label = "Activation",
                    iconTint = if (uiState.lockScreenStatus.screenWakeReady) EmeraldStatus else Color(0xFF38BDF8),
                    iconBg = (if (uiState.lockScreenStatus.screenWakeReady) EmeraldStatus else Color(0xFF38BDF8)).copy(alpha = 0.16f),
                    onClick = onOpenActivation,
                    testTag = "home_quick_activation",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Backgrounds",
                    iconTint = Color(0xFFFACC15),
                    iconBg = Color(0xFFFACC15).copy(alpha = 0.16f),
                    onClick = onOpenLibrary,
                    testTag = "home_quick_library",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Star,
                    label = "Effects",
                    iconTint = Color(0xFFF472B6),
                    iconBg = Color(0xFFF472B6).copy(alpha = 0.16f),
                    onClick = onOpenEffects,
                    testTag = "home_scene_button",
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Palette,
                    label = "Themes",
                    iconTint = Color(0xFF94A3B8),
                    iconBg = Color(0xFF94A3B8).copy(alpha = 0.16f),
                    onClick = onOpenThemes,
                    testTag = "home_quick_themes",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Features Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Lock Screen Features",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenEffects)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PopularFeatureRow(
                    icon = Icons.Rounded.PlayArrow,
                    iconColor = EmeraldStatus,
                    title = "Interactive Lock Preview",
                    subtitle = "Check swipe unlock, live notifications & battery",
                    onClick = onTestLockScreen,
                )
                PopularFeatureRow(
                    icon = Icons.Rounded.Layers,
                    iconColor = Color(0xFF2185FF),
                    title = "Depth Effect Clock",
                    subtitle = "Position clock naturally behind isolated subject",
                    onClick = onOpenCreate,
                )
                PopularFeatureRow(
                    icon = Icons.Rounded.ViewInAr,
                    iconColor = Color(0xFF16A34A),
                    title = "3D Scene Effect",
                    subtitle = "Subtle parallax tilt inside the lock screen",
                    onClick = onOpenSceneEffect,
                )
                PopularFeatureRow(
                    icon = Icons.Rounded.FontDownload,
                    iconColor = Color(0xFF8B5CF6),
                    title = "Font Library",
                    subtitle = "13 bundled fonts for expressive lock clocks",
                    onClick = onOpenFonts,
                )
            }
        }

        // Lock Screen Backgrounds Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Lock Screen Backgrounds",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenLibrary)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(uiState.wallpapers.take(6), key = { it.id }) { wp ->
                    val selected = wp.id == uiState.config.selectedWallpaperId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) cs.primary else cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(102.dp)
                            .aspectRatio(0.62f)
                            .clickable { onSelectWallpaper(wp) },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = if (wp.isBundled) {
                                    when (wp.drawableName) {
                                        "img_portrait_woman" -> com.example.R.drawable.img_portrait_woman
                                        "img_portrait_man" -> com.example.R.drawable.img_portrait_man
                                        "img_camellia_flower" -> com.example.R.drawable.img_camellia_flower
                                        "img_sunset_bonsai" -> com.example.R.drawable.img_sunset_bonsai
                                        else -> null
                                    }
                                } else {
                                    wp.localFilePath?.let { File(it) }
                                },
                                contentDescription = wp.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.76f))))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = wp.title,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved Lock Style Presets
        if (uiState.projects.isNotEmpty()) {
            item {
                Text(
                    text = "Saved Lock Styles",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.projects.take(6), key = { it.id }) { proj ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier
                                .width(116.dp)
                                .clickable { onOpenProject(proj) },
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                        .background(cs.surfaceVariant)
                                ) {
                                    if (!proj.thumbnailPath.isNullOrBlank() && File(proj.thumbnailPath).exists()) {
                                        AsyncImage(
                                            model = File(proj.thumbnailPath),
                                            contentDescription = proj.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = cs.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                                Text(
                                    text = proj.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun PopularFeatureRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
