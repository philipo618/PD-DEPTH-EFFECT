package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DepthProcessingState
import com.example.data.model.DepthProject
import com.example.data.model.WallpaperItem
import com.example.ui.components.DepthSceneCanvas
import com.example.ui.components.PdGlowingCard
import com.example.ui.components.PdGlowingIconTile
import com.example.ui.components.PdSectionHeader
import com.example.ui.components.PdWordmarkLogo
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldStatus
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
    val isDark = cs.background.luminance() < 0.35f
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // ── Brand Header: Dual-tone PD wordmark + Subtitle + Status/Settings ──
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    PdWordmarkLogo(fontSizeSp = 36f)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PD Depth Effect",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = "3D Lock Screen Experience",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDark) Color(0xFF0C1E3C) else cs.surface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenActivation)
                            .testTag("home_status_pill"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.lockScreenStatus.screenWakeReady) "Active" else "Setup",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color.White else cs.onSurface,
                            )
                        }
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
        }

        // ── Luminous Mountain Hero Banner with Phone Mockup ─────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                ElectricBlue.copy(alpha = 0.78f),
                                Color(0xFF60A5FA).copy(alpha = 0.35f),
                                ElectricBlue.copy(alpha = 0.65f),
                            )
                        ),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .clickable(onClick = onOpenLivePreview)
                    .testTag("home_hero_preview"),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pd_hero_mountain_bg_1798819818210),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFF040D21).copy(alpha = 0.88f),
                                    0.54f to Color(0xFF061634).copy(alpha = 0.68f),
                                    1.0f to Color(0xFF040D21).copy(alpha = 0.25f),
                                )
                            )
                        )
                )

                val proc = uiState.depthState as? DepthProcessingState.Processing
                if (proc != null) {
                    LinearProgressIndicator(
                        progress = { proc.progress },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ElectricBlue,
                        trackColor = Color.Black.copy(alpha = 0.25f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1.32f)
                            .fillMaxHeight()
                            .padding(end = 8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val headline = buildAnnotatedString {
                                append("Create Stunning\n")
                                withStyle(SpanStyle(color = PdCrimson, fontWeight = FontWeight.ExtraBold)) {
                                    append("3D")
                                }
                                append(" Lock Screens")
                            }
                            Text(
                                text = headline,
                                color = Color.White,
                                fontSize = 21.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Depth · Parallax · Personalization",
                                color = Color(0xFFD6E6FF),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        // Glowing electric-blue pill CTA
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF1D6DFF), Color(0xFF3B93FF))
                                    )
                                )
                                .border(1.dp, Color(0xFF93C5FD).copy(alpha = 0.72f), RoundedCornerShape(50))
                                .clickable(
                                    onClick = if (uiState.lockScreenStatus.screenWakeReady) onTestLockScreen else onOpenCreate,
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("home_primary_cta"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (uiState.lockScreenStatus.screenWakeReady) "Test Lock Screen" else "Explore Features",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Crisp live phone mockup on the right showing the user's real configured depth lock screen
                    Box(
                        modifier = Modifier
                            .weight(0.68f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF060B14))
                            .border(2.2.dp, Color(0xFF93C5FD).copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                            .padding(3.dp),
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
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(17.dp)),
                        )
                        // Subtle top speaker pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 5.dp)
                                .size(width = 24.dp, height = 5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.78f)),
                        )
                    }
                }
            }
        }

        // ── Quick Features: 4 Color-Tinted Glowing Rounded-Square Tiles ───────
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PdSectionHeader(
                    title = "Quick Features",
                    icon = Icons.Rounded.Star,
                    iconTint = Color(0xFFFBBF24),
                    actionLabel = "See All",
                    onAction = onOpenEffects,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    GlowingFeatureTile(
                        icon = Icons.Rounded.Layers,
                        label = "3D Effect",
                        accent = Color(0xFF3B82F6),
                        onClick = onOpenEffects,
                        testTag = "home_scene_button",
                        modifier = Modifier.weight(1f),
                    )
                    GlowingFeatureTile(
                        icon = Icons.Rounded.ViewInAr,
                        label = "Parallax",
                        accent = Color(0xFFA855F7),
                        onClick = onOpenSceneEffect,
                        testTag = "home_quick_parallax",
                        modifier = Modifier.weight(1f),
                    )
                    GlowingFeatureTile(
                        icon = Icons.Rounded.Schedule,
                        label = "Clock Styles",
                        accent = Color(0xFF14B8A6),
                        onClick = onOpenFonts,
                        testTag = "home_quick_styles",
                        modifier = Modifier.weight(1f),
                    )
                    GlowingFeatureTile(
                        icon = Icons.Rounded.Bolt,
                        label = "Activation",
                        accent = Color(0xFFF43F5E),
                        onClick = onOpenActivation,
                        testTag = "home_quick_activation",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // ── Popular Backgrounds inside a Luminous Sapphire Card ───────────────
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PdSectionHeader(
                    title = "Popular Backgrounds",
                    icon = Icons.Rounded.Palette,
                    iconTint = Color(0xFFF59E0B),
                    actionLabel = "See All",
                    onAction = onOpenLibrary,
                )
                PdGlowingCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val showcase = uiState.wallpapers.take(4)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                    ) {
                        showcase.forEach { wp ->
                            val selected = wp.id == uiState.config.selectedWallpaperId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ElectricBlue else Color.White.copy(alpha = 0.22f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.68f)
                                    .clickable { onSelectWallpaper(wp) }
                                    .testTag("home_popular_${wp.id}"),
                            ) {
                                AsyncImage(
                                    model = if (wp.isBundled) {
                                        when (wp.drawableName) {
                                            "img_portrait_woman" -> R.drawable.img_portrait_woman
                                            "img_portrait_man" -> R.drawable.img_portrait_man
                                            "img_camellia_flower" -> R.drawable.img_camellia_flower
                                            "img_sunset_bonsai" -> R.drawable.img_sunset_bonsai
                                            else -> null
                                        }
                                    } else {
                                        wp.localFilePath?.let { File(it) }
                                    },
                                    contentDescription = wp.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Latest Features Compact Highlight Card ────────────────────────────
        item {
            PdGlowingCard(
                cornerRadius = 20.dp,
                borderColor = ElectricBlue.copy(alpha = 0.42f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFonts)
                    .testTag("home_latest_feature_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    PdGlowingIconTile(
                        icon = Icons.Rounded.RocketLaunch,
                        tint = Color(0xFF38BDF8),
                        size = 44.dp,
                        cornerRadius = 14.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "12 Clock Styles",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PdCrimson,
                            ) {
                                Text(
                                    text = "NEW",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tall Elegant default, split colors & custom caption tags",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(ElectricBlue)
                            .clickable(onClick = onOpenFonts)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Try Now",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        // ── Quick Customize / Theme Shortcuts Row ─────────────────────────────
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PdGlowingCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenCreate)
                        .testTag("home_customize_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        PdGlowingIconTile(
                            icon = Icons.Rounded.Lock,
                            tint = EmeraldStatus,
                            size = 38.dp,
                            cornerRadius = 11.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Customize", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                            Text("Clocks & captions", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                PdGlowingCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenThemes)
                        .testTag("home_quick_themes"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        PdGlowingIconTile(
                            icon = Icons.Rounded.Palette,
                            tint = Color(0xFF8B5CF6),
                            size = 38.dp,
                            cornerRadius = 11.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Themes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                            Text(uiState.config.themePalette.label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }

        // ── Saved Lock Style Presets (Only when user saved styles) ────────────
        if (uiState.projects.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saved Lock Styles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.projects.take(6), key = { it.id }) { proj ->
                            PdGlowingCard(
                                cornerRadius = 16.dp,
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
}

@Composable
private fun GlowingFeatureTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.24f),
                            Color(0xFF0A1730).copy(alpha = 0.92f),
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            cs.surface,
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (isDark) 0.48f else 0.34f),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 6.dp, vertical = 10.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp,
                maxLines = 2,
            )
        }
    }
}
