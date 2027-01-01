package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ClockColorMode
import com.example.data.model.ClockFontFamily
import com.example.data.model.ClockStylePreset
import com.example.data.model.DepthConfig
import com.example.data.model.FontCategory
import com.example.ui.components.PdGlowingCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PdCrimson
import com.example.ui.theme.toComposeFontFamily
import kotlin.math.roundToInt

@Composable
fun FontsScreen(
    config: DepthConfig,
    onSelectStyle: (ClockStylePreset) -> Unit,
    onSelectFont: (ClockFontFamily) -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val cs = MaterialTheme.colorScheme
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(FontCategory.ALL) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val visibleFonts = remember(selectedCategory, searchQuery) {
        ClockFontFamily.entries.filter { font ->
            val matchCat = selectedCategory == FontCategory.ALL || font.category == selectedCategory
            val matchQuery = searchQuery.isBlank() ||
                font.label.contains(searchQuery, ignoreCase = true) ||
                font.styleNote.contains(searchQuery, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    val visibleStyles = remember(searchQuery) {
        ClockStylePreset.entries.filter { style ->
            searchQuery.isBlank() ||
                style.label.contains(searchQuery, ignoreCase = true) ||
                style.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("fonts_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.primary)
            }
            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search styles or fonts…") },
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchOpen = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("fonts_search_input"),
                )
            } else {
                Text(
                    text = stringResource(R.string.styles_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("fonts_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search styles", tint = cs.onBackground)
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Clock Styles (${ClockStylePreset.entries.size})", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("styles_tab_presets"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Typefaces (${ClockFontFamily.entries.size})", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("styles_tab_fonts"),
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(visibleStyles.chunked(2)) { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        pair.forEach { preset ->
                            ClockStylePreviewCard(
                                preset = preset,
                                selected = config.clockStyle == preset,
                                onClick = { onSelectStyle(preset) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }

                // Quick Fine-Tuning Card right inside Styles
                item {
                    PdGlowingCard(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Quick Style Tuning",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            ToggleRow(
                                title = "Split Hour / Minute Colors",
                                subtitle = "Give hour and minute numerals distinct colors",
                                checked = config.clockUseSplitColors,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(clockUseSplitColors = enabled) }
                                },
                            )
                            LabeledSlider(
                                label = "Clock Opacity",
                                valueText = "${(config.clockOpacity * 100).roundToInt()}%",
                                value = config.clockOpacity,
                                range = 0.30f..1f,
                                onChange = { v -> onUpdateConfig { it.copy(clockOpacity = v) } },
                            )
                            Text(
                                text = "Date Color",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                ClockColorMode.entries.take(7).forEach { mode ->
                                    val selected = config.dateColorMode == mode
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(mode.previewHex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) cs.primary else cs.outline,
                                                shape = CircleShape,
                                            )
                                            .clickable { onUpdateConfig { it.copy(dateColorMode = mode) } },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                FontCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    FilterChip(
                        selected = active,
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = cs.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = cs.outlineVariant,
                        ),
                        label = { Text(cat.label, fontWeight = FontWeight.Medium) },
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(visibleFonts, key = { it.name }) { font ->
                    val isSelected = font == config.clockFont
                    PdGlowingCard(
                        cornerRadius = 16.dp,
                        borderColor = if (isSelected) cs.primary else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFont(font) }
                            .testTag("font_list_row_${font.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = font.label,
                                    fontFamily = font.toComposeFontFamily(),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = font.styleNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectFont(font) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockStylePreviewCard(
    preset: ClockStylePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val family = preset.defaultFont.toComposeFontFamily()
    val weight = FontWeight(preset.defaultWeight.coerceIn(200, 900))
    val previewBg = Brush.verticalGradient(
        if (selected) {
            listOf(Color(0xFF132D5E), Color(0xFF0A1936))
        } else {
            listOf(Color(0xFF0F2040), Color(0xFF081326))
        }
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ElectricBlue else cs.primary.copy(alpha = 0.28f),
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("style_preset_card_${preset.name.lowercase()}"),
    ) {
        Column(modifier = Modifier.background(previewBg).padding(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = ElectricBlue,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp),
                    )
                }
                if (preset == ClockStylePreset.TALL_ELEGANT) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PdCrimson,
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Text(
                            text = "DEFAULT",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                when {
                    preset.isStacked -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "09",
                                fontFamily = family,
                                fontWeight = weight,
                                fontSize = 30.sp,
                                lineHeight = 28.sp,
                                color = Color.White.copy(alpha = preset.defaultOpacity),
                            )
                            Text(
                                text = "41",
                                fontFamily = family,
                                fontWeight = weight,
                                fontSize = 30.sp,
                                lineHeight = 28.sp,
                                color = Color.White.copy(alpha = preset.defaultOpacity),
                            )
                        }
                    }
                    preset.useSplitColors -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "9:",
                                fontFamily = family,
                                fontWeight = weight,
                                fontSize = 38.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "41",
                                fontFamily = family,
                                fontWeight = FontWeight.Medium,
                                fontSize = 38.sp,
                                color = Color(0xFF60A5FA),
                            )
                        }
                    }
                    preset.useGradient -> {
                        Text(
                            text = "9:41",
                            style = TextStyle(
                                fontFamily = family,
                                fontWeight = weight,
                                fontSize = 38.sp,
                                brush = Brush.verticalGradient(
                                    listOf(Color.White, Color(0xFF60A5FA))
                                ),
                            ),
                        )
                    }
                    else -> {
                        Text(
                            text = "9:41",
                            fontFamily = family,
                            fontWeight = weight,
                            fontSize = if (preset == ClockStylePreset.DIGITAL_INSPIRED) 28.sp else 38.sp,
                            letterSpacing = preset.defaultLetterSpacingSp.coerceIn(-2f, 2f).sp,
                            color = Color.White.copy(alpha = preset.defaultOpacity),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.graphicsLayer(
                                scaleY = preset.defaultHeightScale.coerceIn(0.95f, 1.48f),
                                scaleX = preset.defaultWidthScale.coerceIn(0.86f, 1.06f),
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = preset.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB3C7E8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp,
            )
        }
    }
}
