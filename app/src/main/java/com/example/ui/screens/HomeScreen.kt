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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.system.PinterestAppHelper
import com.example.ui.components.DepthSceneCanvas
import com.example.ui.components.PdBubbleButton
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
    val context = LocalContext.current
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
        else -> Color(0xFF93C5FD)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // ── Brand Header: Glossy dual-tone PD wordmark + real status pill ──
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
                    PdWordmarkLogo(fontSizeSp = 40f)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PD Depth Effect",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = "3D Lock Screen Experience",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.90f),
                            maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Glossy real status pill (Active / Setup) — zero fake PRO badge
                    val pillShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .shadow(
                                elevation = 8.dp,
                                shape = pillShape,
                                ambientColor = statusColor.copy(alpha = 0.35f),
                                spotColor = statusColor.copy(alpha = 0.45f),
                            )
                            .clip(pillShape)
                            .background(
                                Brush.verticalGradient(
                                    if (isDark) {
                                        listOf(Color(0xFF13294F), Color(0xFF0A1934))
                                    } else {
                                        listOf(Color.White, cs.surfaceVariant)
                                    }
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = statusColor.copy(alpha = 0.65f),
                                shape = pillShape,
                            )
                            .clickable(onClick = onOpenActivation)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                            .testTag("home_status_pill"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.lockScreenStatus.screenWakeReady) "Active" else "Setup",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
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

        // ── Luminous 3D Bubble Mountain Hero Banner with Angled Phone Mockup ──
        item {
            val heroShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = heroShape,
                        ambientColor = ElectricBlue.copy(alpha = 0.45f),
                        spotColor = Color(0xFF38BDF8).copy(alpha = 0.55f),
                    )
                    .clip(heroShape)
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
                                    0.0f to Color(0xFF030B1D).copy(alpha = 0.90f),
                                    0.55f to Color(0xFF061636).copy(alpha = 0.68f),
                                    1.0f to Color(0xFF040E22).copy(alpha = 0.22f),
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

                // Angled crisp dark-bezel phone mockup on the right displaying the real depth scene
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .offset(y = 10.dp)
                        .width(122.dp)
                        .height(232.dp)
                        .graphicsLayer {
                            rotationZ = 4.5f
                            shadowElevation = 24f
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color.Black,
                            spotColor = ElectricBlue.copy(alpha = 0.55f),
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF050A14))
                        .border(
                            width = 2.4.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0xFFB3DAFF).copy(alpha = 0.90f),
                                    Color(0xFF3B82F6).copy(alpha = 0.65f),
                                    Color(0xFF1E3A8A).copy(alpha = 0.55f),
                                )
                            ),
                            shape = RoundedCornerShape(22.dp),
                        )
                        .padding(3.5.dp),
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
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    // Subtle speaker pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(width = 28.dp, height = 5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.80f)),
                    )
                }

                // Headline copy & 3D glossy bubble button on the left
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.66f)
                        .fillMaxHeight()
                        .padding(start = 18.dp, top = 22.dp, bottom = 20.dp, end = 6.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val headline = buildAnnotatedString {
                            append("Create Stunning\n")
                            withStyle(SpanStyle(color = Color(0xFFFF3A4C), fontWeight = FontWeight.Black)) {
                                append("3D")
                            }
                            append(" Lock Screens")
                        }
                        Text(
                            text = headline,
                            color = Color.White,
                            fontSize = 21.5.sp,
                            lineHeight = 25.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Depth · Parallax · Personalization",
                            color = Color(0xFFDCEBFF),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    PdBubbleButton(
                        text = if (uiState.lockScreenStatus.screenWakeReady) "Test Lock Screen" else "Explore Features",
                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        height = 42.dp,
                        horizontalPadding = 16.dp,
                        fontSizeSp = 12.5f,
                        onClick = if (uiState.lockScreenStatus.screenWakeReady) onTestLockScreen else onOpenCreate,
                        modifier = Modifier.testTag("home_primary_cta"),
                    )
                }

                // Top specular glass highlight & luminous outer frame border
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.White.copy(alpha = 0.24f),
                                        0.20f to Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.35f,
                                ),
                                cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                            )
                        }
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color(0xFF8CD0FF).copy(alpha = 0.85f),
                                    ElectricBlue.copy(alpha = 0.45f),
                                    Color(0xFF60A5FA).copy(alpha = 0.78f),
                                )
                            ),
                            shape = heroShape,
                        ),
                )
            }
        }

        // ── Quick Features: 4 Puffy 3D Tinted Bubble Tiles ────────────────────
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
                    BubbleFeatureTile(
                        icon = Icons.Rounded.Layers,
                        label = "3D Effect",
                        accent = Color(0xFF2B8DFF),
                        onClick = onOpenEffects,
                        testTag = "home_scene_button",
                        modifier = Modifier.weight(1f),
                    )
                    BubbleFeatureTile(
                        icon = Icons.Rounded.ViewInAr,
                        label = "Parallax",
                        accent = Color(0xFFB15CFF),
                        onClick = onOpenSceneEffect,
                        testTag = "home_quick_parallax",
                        modifier = Modifier.weight(1f),
                    )
                    BubbleFeatureTile(
                        icon = Icons.Rounded.Schedule,
                        label = "Clock Styles",
                        accent = Color(0xFF14E0B5),
                        onClick = onOpenFonts,
                        testTag = "home_quick_styles",
                        modifier = Modifier.weight(1f),
                    )
                    BubbleFeatureTile(
                        icon = Icons.Rounded.Bolt,
                        label = "Activation",
                        accent = Color(0xFFFF4D62),
                        onClick = onOpenActivation,
                        testTag = "home_quick_activation",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // ── Popular Backgrounds inside one Glossy Bubble Card ─────────────────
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
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val showcase = uiState.wallpapers.take(4)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            showcase.forEach { wp ->
                                val selected = wp.id == uiState.config.selectedWallpaperId
                                val thumbShape = RoundedCornerShape(15.dp)
                                Surface(
                                    shape = thumbShape,
                                    border = BorderStroke(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) Color(0xFF56B4FF) else Color.White.copy(alpha = 0.28f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.68f)
                                        .then(
                                            if (selected) {
                                                Modifier.shadow(
                                                    elevation = 8.dp,
                                                    shape = thumbShape,
                                                    ambientColor = ElectricBlue,
                                                    spotColor = ElectricBlue,
                                                )
                                            } else Modifier
                                        )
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
                        PdBubbleButton(
                            text = "Get More on Pinterest App",
                            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            startColor = Color(0xFFD60023),
                            endColor = Color(0xFFFF3855),
                            rimColor = Color(0xFFFFB2BE),
                            height = 40.dp,
                            fontSizeSp = 12f,
                            onClick = {
                                PinterestAppHelper.openWallpaperSearch(
                                    context,
                                    "3d depth effect lock screen wallpaper",
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("home_pinterest_cta"),
                        )
                    }
                }
            }
        }

        // ── Latest Features Compact Bubble Card with Tilted Preview + NEW Badge ──
        item {
            PdGlowingCard(
                cornerRadius = 22.dp,
                borderColor = Color(0xFF4F98FF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clickable(onClick = onOpenFonts)
                    .testTag("home_latest_feature_card"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Tilted mini mountain preview peeking on the right side
                    Image(
                        painter = painterResource(id = R.drawable.pd_hero_mountain_bg_1798819818210),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 44.dp)
                            .offset(y = 14.dp)
                            .width(82.dp)
                            .height(126.dp)
                            .graphicsLayer { rotationZ = 18f }
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.8.dp, Color(0xFF93C5FD).copy(alpha = 0.72f), RoundedCornerShape(14.dp)),
                    )

                    // Soft left-to-right navy gradient fade for crisp text contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xFF0A1B3A).copy(alpha = 0.96f),
                                        0.62f to Color(0xFF0B1D40).copy(alpha = 0.88f),
                                        1.0f to Color(0xFF07142E).copy(alpha = 0.35f),
                                    )
                                )
                            )
                    )

                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.72f)
                            .fillMaxHeight()
                            .padding(start = 14.dp, top = 13.dp, bottom = 13.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = Color(0xFFC084FC),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Latest Features",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = RoundedCornerShape(50),
                                        ambientColor = PdCrimson,
                                        spotColor = PdCrimson,
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFFFF4B5C), Color(0xFFD91C32))
                                        )
                                    )
                                    .border(0.8.dp, Color(0xFFFFA5B0), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "NEW",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "12 Tall Elegant Clock Styles",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Taller default clock, split colors & custom captions",
                                color = Color(0xFFC7DAF7),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    PdBubbleButton(
                        text = "Try Now",
                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        height = 36.dp,
                        horizontalPadding = 12.dp,
                        fontSizeSp = 11.5f,
                        onClick = onOpenFonts,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                    )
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
                            size = 40.dp,
                            cornerRadius = 12.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Customize", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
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
                            tint = Color(0xFF9F6CFF),
                            size = 40.dp,
                            cornerRadius = 12.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Themes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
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
                                cornerRadius = 18.dp,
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

/**
 * Puffy 3D tinted glass bubble tile used in the Home "Quick Features" row.
 */
@Composable
private fun BubbleFeatureTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.35f
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(102.dp)
            .then(
                if (isDark) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = accent.copy(alpha = 0.42f),
                        spotColor = accent.copy(alpha = 0.52f),
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to accent.copy(alpha = 0.30f),
                            0.45f to Color(0xFF0A1731).copy(alpha = 0.94f),
                            1.0f to Color(0xFF061024).copy(alpha = 0.98f),
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.16f), cs.surface)
                    )
                }
            )
            .drawWithContent {
                drawContent()
                if (isDark) {
                    val r = 20.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.22f),
                                0.42f to Color.Transparent,
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f,
                        ),
                        topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.width - 4.dp.toPx(), size.height * 0.42f),
                        cornerRadius = CornerRadius(r, r),
                    )
                }
            }
            .border(
                width = 1.1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (isDark) 0.72f else 0.42f),
                        accent.copy(alpha = if (isDark) 0.28f else 0.20f),
                    )
                ),
                shape = shape,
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
            PdGlowingIconTile(
                icon = icon,
                tint = accent,
                size = 42.dp,
                cornerRadius = 14.dp,
                iconSize = 22.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) Color.White else cs.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp,
                maxLines = 2,
            )
        }
    }
}
