package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CaptionField
import com.example.data.model.CaptionTagConfig
import com.example.data.model.CitySuggestion
import com.example.data.model.ClockAlign
import com.example.data.model.ClockColorMode
import com.example.data.model.ClockFontFamily
import com.example.data.model.ClockStylePreset
import com.example.data.model.DateFormatOption
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProcessingState
import com.example.data.model.SceneEffectMode
import com.example.data.model.SegmentationMode
import com.example.ui.components.PdGlowingCard
import com.example.ui.theme.toComposeFontFamily
import com.example.ui.viewmodel.MainUiState
import java.util.UUID
import kotlin.math.roundToInt

private val CAPTION_SWATCHES = listOf(
    0xFFFFFFFFL,
    0xFF93C5FDL,
    0xFF38BDF8L,
    0xFFFCA5A5L,
    0xFFFDE68AL,
    0xFF86EFACL,
    0xFFCBD5E1L,
    0xFF0A1426L,
)

@Composable
internal fun StudioSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    PdGlowingCard(
        cornerRadius = 18.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
            content()
        }
    }
}

@Composable
internal fun ClockTabContent(
    uiState: MainUiState,
    cityQuery: String,
    onCityQueryChange: (String) -> Unit,
    onUpdateConfig: (Boolean, (DepthConfig) -> DepthConfig) -> Unit,
    onApplyStylePreset: (ClockStylePreset) -> Unit,
    onOpenAllFonts: () -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CitySuggestion) -> Unit,
    onRefreshWeather: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val cfg = uiState.config
    val sizePercent = (((cfg.clockSizeSp - 56f) / (180f - 56f)) * 100f).roundToInt().coerceIn(0, 100)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ── Styles Gallery Shortcut & Live Presets ─────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Styles",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAllFonts)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("customize_view_all_fonts"),
                ) {
                    Text("View all styles", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Horizontal 12-style preset strip (Tall Elegant first)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                ClockStylePreset.entries.forEach { style ->
                    val selected = cfg.clockStyle == style
                    FilterChip(
                        selected = selected,
                        onClick = { onApplyStylePreset(style) },
                        label = { Text(style.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("clock_style_chip_${style.name.lowercase()}"),
                    )
                }
            }

            // Quick Aa Typeface Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                ClockFontFamily.entries.forEach { font ->
                    val selected = cfg.clockFont == font
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cs.primary.copy(alpha = 0.16f) else cs.surface,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) cs.primary else cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .size(width = 60.dp, height = 56.dp)
                            .clickable { onUpdateConfig(true) { it.copy(clockFont = font) } }
                            .testTag("font_card_${font.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Aa",
                                fontFamily = font.toComposeFontFamily(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = if (selected) cs.primary else cs.onSurface,
                            )
                        }
                    }
                }
            }

            LabeledSlider(
                label = "Clock Size",
                valueText = "$sizePercent%",
                value = cfg.clockSizeSp,
                range = 56f..180f,
                onChange = { v -> onUpdateConfig(false) { it.copy(clockSizeSp = v) } },
            )
        }

        StudioSectionCard("Alignment") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockAlign.entries.forEach { align ->
                    FilterChip(
                        selected = cfg.clockAlign == align,
                        onClick = { onUpdateConfig(true) { it.copy(clockAlign = align) } },
                        label = { Text(align.label) },
                    )
                }
            }
        }

        StudioSectionCard("Color, Split Accents & Opacity") {
            Text(
                text = if (cfg.clockUseSplitColors) "Hour Color" else "Clock Color",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
            ColorModeSwatchRow(
                selectedMode = cfg.clockColorMode,
                accentColor = cs.primary,
                onSelect = { mode -> onUpdateConfig(true) { it.copy(clockColorMode = mode) } },
            )

            ToggleRow(
                title = "Independent Hour / Minute Colors",
                subtitle = "Style hours and minutes with separate colors & weights",
                checked = cfg.clockUseSplitColors,
                onCheckedChange = { enabled -> onUpdateConfig(true) { it.copy(clockUseSplitColors = enabled) } },
            )

            if (cfg.clockUseSplitColors) {
                Text(
                    text = "Minute Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
                ColorModeSwatchRow(
                    selectedMode = cfg.clockMinuteColorMode,
                    accentColor = cs.primary,
                    onSelect = { mode -> onUpdateConfig(true) { it.copy(clockMinuteColorMode = mode) } },
                )
                LabeledSlider("Minute Weight", "${cfg.clockMinuteWeightValue}", cfg.clockMinuteWeightValue.toFloat(), 200f..900f) { v ->
                    val snapped = ((v / 100f).roundToInt() * 100).coerceIn(200, 900)
                    onUpdateConfig(false) { it.copy(clockMinuteWeightValue = snapped) }
                }
            }

            LabeledSlider(
                label = "Opacity",
                valueText = "${(cfg.clockOpacity * 100).roundToInt()}%",
                value = cfg.clockOpacity,
                range = 0.30f..1f,
                onChange = { v -> onUpdateConfig(false) { it.copy(clockOpacity = v) } },
            )
        }

        StudioSectionCard("Precision Dimensions & Position") {
            LabeledSlider("Height Stretch", "${(cfg.clockHeightScale * 100).roundToInt()}%", cfg.clockHeightScale, 0.70f..2.10f) { v ->
                onUpdateConfig(false) { it.copy(clockHeightScale = v) }
            }
            LabeledSlider("Width Scale", "${(cfg.clockWidthScale * 100).roundToInt()}%", cfg.clockWidthScale, 0.68f..1.35f) { v ->
                onUpdateConfig(false) { it.copy(clockWidthScale = v) }
            }
            LabeledSlider("Weight", "${cfg.clockWeightValue}", cfg.clockWeightValue.toFloat(), 200f..900f) { v ->
                val snapped = ((v / 100f).roundToInt() * 100).coerceIn(200, 900)
                onUpdateConfig(false) { it.copy(clockWeightValue = snapped) }
            }
            LabeledSlider("Letter Spacing", "${cfg.clockLetterSpacingSp.roundToInt()} sp", cfg.clockLetterSpacingSp, -8f..16f) { v ->
                onUpdateConfig(false) { it.copy(clockLetterSpacingSp = v) }
            }
            LabeledSlider("Horizontal Position", "${(cfg.clockOffsetX * 100).roundToInt()}%", cfg.clockOffsetX, -0.40f..0.40f) { v ->
                onUpdateConfig(false) { it.copy(clockOffsetX = v) }
            }
            LabeledSlider("Vertical Position", "${(cfg.clockOffsetY * 100).roundToInt()}%", cfg.clockOffsetY, -0.12f..0.65f) { v ->
                onUpdateConfig(false) { it.copy(clockOffsetY = v) }
            }
            if (cfg.clockStyle.isStacked) {
                LabeledSlider("Stacked Line Spacing", "${(cfg.clockLineHeightFactor * 100).roundToInt()}%", cfg.clockLineHeightFactor, 0.70f..1.25f) { v ->
                    onUpdateConfig(false) { it.copy(clockLineHeightFactor = v) }
                }
            }
            TextButton(
                onClick = {
                    val def = ClockStylePreset.TALL_ELEGANT
                    onUpdateConfig(true) {
                        it.copy(
                            clockStyle = def,
                            clockFont = def.defaultFont,
                            clockSizeSp = def.defaultSizeSp,
                            clockWeightValue = def.defaultWeight,
                            clockMinuteWeightValue = def.defaultWeight,
                            clockWidthScale = def.defaultWidthScale,
                            clockHeightScale = def.defaultHeightScale,
                            clockOffsetX = 0f,
                            clockOffsetY = 0f,
                            clockOpacity = def.defaultOpacity,
                            clockLetterSpacingSp = def.defaultLetterSpacingSp,
                            clockUseSplitColors = def.useSplitColors,
                        )
                    }
                },
            ) { Text("Reset Clock to Tall Elegant") }
        }

        StudioSectionCard("Time, Date & Weather") {
            ToggleRow("24-Hour Time", "Off uses 12-hour format", cfg.use24HourFormat) { v ->
                onUpdateConfig(true) { it.copy(use24HourFormat = v) }
            }
            ToggleRow("Show Seconds", "Live ticking seconds in preview", cfg.showSeconds) { v ->
                onUpdateConfig(true) { it.copy(showSeconds = v) }
            }
            ToggleRow("Show Date", "Display current device date above clock", cfg.showDate) { v ->
                onUpdateConfig(true) { it.copy(showDate = v) }
            }
            if (cfg.showDate) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    DateFormatOption.entries.forEach { df ->
                        FilterChip(
                            selected = cfg.dateFormat == df,
                            onClick = { onUpdateConfig(true) { it.copy(dateFormat = df) } },
                            label = { Text(df.label) },
                        )
                    }
                }
                LabeledSlider("Date Size", "${cfg.dateSizeSp.roundToInt()} sp", cfg.dateSizeSp, 12f..28f) { v ->
                    onUpdateConfig(false) { it.copy(dateSizeSp = v) }
                }
                Text("Date Color", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                ColorModeSwatchRow(
                    selectedMode = cfg.dateColorMode,
                    accentColor = cs.primary,
                    onSelect = { mode -> onUpdateConfig(true) { it.copy(dateColorMode = mode) } },
                )
            }
            ToggleRow("Show Weather", "Real Open-Meteo data via manual city search", cfg.showWeatherWidget) { v ->
                onUpdateConfig(true) { it.copy(showWeatherWidget = v) }
            }
            if (cfg.showWeatherWidget) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = onCityQueryChange,
                        singleLine = true,
                        label = { Text("Search city") },
                        modifier = Modifier.weight(1f).testTag("weather_city_input"),
                    )
                    Button(
                        onClick = { onSearchCities(cityQuery) },
                        enabled = !uiState.weatherLoading,
                        modifier = Modifier.height(52.dp),
                    ) {
                        if (uiState.weatherLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.onPrimary)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search city")
                        }
                    }
                }
                uiState.cityResults.forEach { city ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(city)
                                onCityQueryChange(city.name)
                            }
                            .padding(vertical = 2.dp),
                    ) {
                        Text(city.displayLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }
                val weather = uiState.weather
                if (weather != null && !weather.isError && !weather.temperatureC.isNaN()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val staleTag = if (weather.isStale()) " (stale)" else ""
                        Text(
                            "${weather.cityName}: ${weather.temperatureC.roundToInt()}°C · ${weather.conditionLabel}$staleTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.primary,
                        )
                        TextButton(onClick = onRefreshWeather) { Text("Refresh") }
                    }
                }
            }
        }

        // ── P4: Advanced Customizable Multi-Field Caption Tag Editor ──────────
        CaptionTagEditorCard(
            caption = cfg.captionConfig,
            onUpdateCaption = { fn ->
                onUpdateConfig(false) { cur ->
                    val nextCap = fn(cur.captionConfig)
                    cur.copy(
                        captionConfig = nextCap,
                        showCaptionTag = nextCap.enabled,
                        captionText = nextCap.fields.firstOrNull { it.visible && it.value.isNotBlank() }?.value.orEmpty(),
                    )
                }
            },
        )
    }
}

@Composable
private fun CaptionTagEditorCard(
    caption: CaptionTagConfig,
    onUpdateCaption: ((CaptionTagConfig) -> CaptionTagConfig) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    StudioSectionCard("Caption Tag Studio") {
        ToggleRow(
            title = "Show Caption Tag",
            subtitle = "Multi-field tag — select 'Caption' above to drag & resize live",
            checked = caption.enabled,
            onCheckedChange = { enabled -> onUpdateCaption { it.copy(enabled = enabled) } },
        )

        if (caption.enabled) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateCaption { cur ->
                            val newField = CaptionField(
                                id = "field_${UUID.randomUUID().toString().take(8)}",
                                label = "FIELD ${cur.fields.size + 1}",
                                value = "",
                                visible = true,
                            )
                            cur.copy(fields = cur.fields + newField)
                        }
                    },
                    enabled = caption.fields.size < 6,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("caption_add_field_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Field")
                }
                TextButton(
                    onClick = {
                        onUpdateCaption { it.copy(fields = emptyList(), enabled = false) }
                    },
                    modifier = Modifier.height(48.dp).testTag("caption_remove_all_button"),
                ) {
                    Text("Remove All", color = cs.error)
                }
            }

            caption.fields.forEachIndexed { idx, field ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Field ${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onUpdateCaption { cur ->
                                            cur.copy(
                                                fields = cur.fields.map {
                                                    if (it.id == field.id) it.copy(visible = !it.visible) else it
                                                }
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (field.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (field.visible) "Hide field" else "Show field",
                                        tint = if (field.visible) cs.primary else cs.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateCaption { cur ->
                                            cur.copy(fields = cur.fields.filterNot { it.id == field.id })
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete field",
                                        tint = cs.error,
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = field.label,
                                onValueChange = { txt ->
                                    onUpdateCaption { cur ->
                                        cur.copy(
                                            fields = cur.fields.map {
                                                if (it.id == field.id) it.copy(label = txt.take(24)) else it
                                            }
                                        )
                                    }
                                },
                                singleLine = true,
                                label = { Text("Label") },
                                modifier = Modifier.weight(0.42f).testTag("caption_field_label_$idx"),
                            )
                            OutlinedTextField(
                                value = field.value,
                                onValueChange = { txt ->
                                    onUpdateCaption { cur ->
                                        cur.copy(
                                            fields = cur.fields.map {
                                                if (it.id == field.id) it.copy(value = txt.take(48)) else it
                                            }
                                        )
                                    }
                                },
                                singleLine = true,
                                label = { Text("Value") },
                                modifier = Modifier.weight(0.58f).testTag("caption_field_value_$idx"),
                            )
                        }

                        Text("Label Color", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        HexSwatchRow(
                            selectedHex = field.labelColorHex,
                            onSelect = { hex ->
                                onUpdateCaption { cur ->
                                    cur.copy(
                                        fields = cur.fields.map {
                                            if (it.id == field.id) it.copy(labelColorHex = hex) else it
                                        }
                                    )
                                }
                            },
                        )

                        Text("Text Color", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        HexSwatchRow(
                            selectedHex = field.textColorHex,
                            onSelect = { hex ->
                                onUpdateCaption { cur ->
                                    cur.copy(
                                        fields = cur.fields.map {
                                            if (it.id == field.id) it.copy(textColorHex = hex) else it
                                        }
                                    )
                                }
                            },
                        )
                    }
                }
            }

            if (caption.fields.isEmpty()) {
                TextButton(
                    onClick = { onUpdateCaption { it.copy(fields = CaptionTagConfig.defaultFields()) } },
                ) {
                    Text("Restore 2 Default Fields")
                }
            }

            Text("Tag Font", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                ClockFontFamily.entries.forEach { font ->
                    FilterChip(
                        selected = caption.fontFamily == font,
                        onClick = { onUpdateCaption { it.copy(fontFamily = font) } },
                        label = { Text(font.label, fontFamily = font.toComposeFontFamily(), fontSize = 12.sp) },
                    )
                }
            }

            Text("Alignment", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockAlign.entries.forEach { align ->
                    FilterChip(
                        selected = caption.alignment == align,
                        onClick = { onUpdateCaption { it.copy(alignment = align) } },
                        label = { Text(align.label) },
                    )
                }
            }

            LabeledSlider("Label Size", "${caption.labelSizeSp.roundToInt()} sp", caption.labelSizeSp, 7f..16f) { v ->
                onUpdateCaption { it.copy(labelSizeSp = v) }
            }
            LabeledSlider("Text Size", "${caption.textSizeSp.roundToInt()} sp", caption.textSizeSp, 10f..26f) { v ->
                onUpdateCaption { it.copy(textSizeSp = v) }
            }
            LabeledSlider("Letter Spacing", "${(caption.letterSpacingSp * 10).roundToInt() / 10f} sp", caption.letterSpacingSp, -1f..4f) { v ->
                onUpdateCaption { it.copy(letterSpacingSp = v) }
            }
            LabeledSlider("Tag Opacity", "${(caption.opacity * 100).roundToInt()}%", caption.opacity, 0.25f..1f) { v ->
                onUpdateCaption { it.copy(opacity = v) }
            }
            LabeledSlider("Horizontal Position", "${(caption.offsetX * 100).roundToInt()}%", caption.offsetX, 0.02f..0.75f) { v ->
                onUpdateCaption { it.copy(offsetX = v) }
            }
            LabeledSlider("Vertical Position", "${(caption.offsetY * 100).roundToInt()}%", caption.offsetY, 0.08f..0.90f) { v ->
                onUpdateCaption { it.copy(offsetY = v) }
            }

            ToggleRow(
                title = "Background Card",
                subtitle = "Show subtle pill/card backdrop behind fields",
                checked = caption.backgroundVisible,
                onCheckedChange = { v -> onUpdateCaption { it.copy(backgroundVisible = v) } },
            )
            if (caption.backgroundVisible) {
                Text("Background Color", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                HexSwatchRow(
                    selectedHex = caption.backgroundColorHex,
                    onSelect = { hex -> onUpdateCaption { it.copy(backgroundColorHex = hex) } },
                )
                LabeledSlider("Corner Radius", "${caption.cornerRadiusDp.roundToInt()} dp", caption.cornerRadiusDp, 0f..32f) { v ->
                    onUpdateCaption { it.copy(cornerRadiusDp = v) }
                }
            }
        }
    }
}

@Composable
private fun ColorModeSwatchRow(
    selectedMode: ClockColorMode,
    accentColor: Color,
    onSelect: (ClockColorMode) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        ClockColorMode.entries.forEach { mode ->
            val selected = selectedMode == mode
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (mode == ClockColorMode.ACCENT) accentColor else Color(mode.previewHex))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) cs.primary else cs.outline,
                            shape = CircleShape,
                        ),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(mode.label, fontSize = 10.sp, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HexSwatchRow(
    selectedHex: Long,
    onSelect: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        CAPTION_SWATCHES.forEach { hex ->
            val selected = selectedHex == hex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) cs.primary else cs.outline,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(hex) },
            )
        }
    }
}

@Composable
internal fun ImageTabContent(
    cfg: DepthConfig,
    onUpdateConfig: (Boolean, (DepthConfig) -> DepthConfig) -> Unit,
    onPickGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onReCropActive: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioSectionCard("Target Screen Aspect Ratio") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                AspectRatioPreset.entries.forEach { ratio ->
                    FilterChip(
                        selected = cfg.targetAspectRatio == ratio,
                        onClick = { onUpdateConfig(true) { it.copy(targetAspectRatio = ratio) } },
                        label = { Text(ratio.label) },
                        modifier = Modifier.testTag("aspect_ratio_${ratio.name.lowercase()}"),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onPickGallery, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Gallery")
                }
                OutlinedButton(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Camera")
                }
                OutlinedButton(onClick = onReCropActive, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Crop")
                }
            }
        }

        StudioSectionCard("Background Layer Transform") {
            LabeledSlider("Zoom", "${(cfg.bgScale * 100).roundToInt()}%", cfg.bgScale, 0.8f..2.5f) { v ->
                onUpdateConfig(false) { it.copy(bgScale = v) }
            }
            LabeledSlider("Horizontal Offset", "${(cfg.bgOffsetX * 100).roundToInt()}%", cfg.bgOffsetX, -0.50f..0.50f) { v ->
                onUpdateConfig(false) { it.copy(bgOffsetX = v) }
            }
            LabeledSlider("Vertical Offset", "${(cfg.bgOffsetY * 100).roundToInt()}%", cfg.bgOffsetY, -0.50f..0.50f) { v ->
                onUpdateConfig(false) { it.copy(bgOffsetY = v) }
            }
            LabeledSlider("Rotation", "${cfg.bgRotationDeg.roundToInt()}°", cfg.bgRotationDeg, -45f..45f) { v ->
                onUpdateConfig(false) { it.copy(bgRotationDeg = v) }
            }
            TextButton(onClick = { onUpdateConfig(true) { it.copy(bgScale = 1f, bgOffsetX = 0f, bgOffsetY = 0f, bgRotationDeg = 0f) } }) {
                Text("Reset Background")
            }
        }

        StudioSectionCard("Foreground Subject Transform") {
            LabeledSlider("Zoom", "${(cfg.subjectScale * 100).roundToInt()}%", cfg.subjectScale, 0.6f..2.0f) { v ->
                onUpdateConfig(false) { it.copy(subjectScale = v) }
            }
            LabeledSlider("Horizontal Offset", "${(cfg.subjectOffsetX * 100).roundToInt()}%", cfg.subjectOffsetX, -0.45f..0.45f) { v ->
                onUpdateConfig(false) { it.copy(subjectOffsetX = v) }
            }
            LabeledSlider("Vertical Offset", "${(cfg.subjectOffsetY * 100).roundToInt()}%", cfg.subjectOffsetY, -0.45f..0.45f) { v ->
                onUpdateConfig(false) { it.copy(subjectOffsetY = v) }
            }
            LabeledSlider("Rotation", "${cfg.subjectRotationDeg.roundToInt()}°", cfg.subjectRotationDeg, -45f..45f) { v ->
                onUpdateConfig(false) { it.copy(subjectRotationDeg = v) }
            }
            TextButton(onClick = { onUpdateConfig(true) { it.copy(subjectScale = 1f, subjectOffsetX = 0f, subjectOffsetY = 0f, subjectRotationDeg = 0f) } }) {
                Text("Reset Foreground")
            }
        }

        StudioSectionCard("Color Grading & Blur") {
            LabeledSlider("Brightness", "${(cfg.bgBrightness * 100).roundToInt()}%", cfg.bgBrightness, -0.35f..0.35f) { v ->
                onUpdateConfig(false) { it.copy(bgBrightness = v) }
            }
            LabeledSlider("Contrast", "${(cfg.bgContrast * 100).roundToInt()}%", cfg.bgContrast, 0.7f..1.5f) { v ->
                onUpdateConfig(false) { it.copy(bgContrast = v) }
            }
            LabeledSlider("Saturation", "${(cfg.bgSaturation * 100).roundToInt()}%", cfg.bgSaturation, 0f..1.6f) { v ->
                onUpdateConfig(false) { it.copy(bgSaturation = v) }
            }
            LabeledSlider("Temperature", "${(cfg.bgTemperature * 100).roundToInt()}", cfg.bgTemperature, -0.8f..0.8f) { v ->
                onUpdateConfig(false) { it.copy(bgTemperature = v) }
            }
            LabeledSlider("Background Blur", "${cfg.backgroundBlurRadius.roundToInt()} px", cfg.backgroundBlurRadius, 0f..22f) { v ->
                onUpdateConfig(false) { it.copy(backgroundBlurRadius = v) }
            }
            LabeledSlider("Dim Scrim", "${(cfg.backgroundDimAlpha * 100).roundToInt()}%", cfg.backgroundDimAlpha, 0f..0.55f) { v ->
                onUpdateConfig(false) { it.copy(backgroundDimAlpha = v) }
            }
            TextButton(
                onClick = {
                    onUpdateConfig(true) {
                        it.copy(
                            bgBrightness = 0f,
                            bgContrast = 1f,
                            bgSaturation = 1f,
                            bgTemperature = 0f,
                            backgroundBlurRadius = 0f,
                            backgroundDimAlpha = 0f,
                        )
                    }
                },
            ) { Text("Reset Color Adjustments") }
        }
    }
}

@Composable
internal fun DepthTabContent(
    uiState: MainUiState,
    onUpdateConfig: (Boolean, (DepthConfig) -> DepthConfig) -> Unit,
    onReprocessDepth: () -> Unit,
    onOpenMaskEditor: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val cfg = uiState.config
    StudioSectionCard("Subject Segmentation & Mask") {
        ToggleRow(
            title = "Enable Depth Effect",
            subtitle = "Render isolated foreground subject in front of clock",
            checked = cfg.depthEffectEnabled,
            onCheckedChange = { v -> onUpdateConfig(true) { it.copy(depthEffectEnabled = v) } },
        )
        val statusText = when (val ds = uiState.depthState) {
            is DepthProcessingState.Ready -> "${ds.engineUsed} · ${ds.coveragePercent}% subject mask"
            is DepthProcessingState.Processing -> ds.stageLabel
            is DepthProcessingState.Fallback -> "No mask: ${ds.reason}"
            is DepthProcessingState.Error -> ds.message
            DepthProcessingState.Idle -> "Ready"
        }
        Text(statusText, style = MaterialTheme.typography.bodySmall, color = cs.primary)

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            SegmentationMode.entries.forEach { mode ->
                FilterChip(
                    selected = cfg.segmentationMode == mode,
                    onClick = { onUpdateConfig(true) { it.copy(segmentationMode = mode) } },
                    label = { Text(mode.label) },
                )
            }
        }
        ToggleRow(
            title = "Edge De-Halo",
            subtitle = "Suppresses bright sky fringes around hair & shoulders",
            checked = cfg.edgeDecontamination,
            onCheckedChange = { v -> onUpdateConfig(true) { it.copy(edgeDecontamination = v) } },
        )
        LabeledSlider("Mask Threshold", "${(cfg.maskThreshold * 100).roundToInt()}%", cfg.maskThreshold, 0.20f..0.80f) { v ->
            onUpdateConfig(false) { it.copy(maskThreshold = v) }
        }
        LabeledSlider("Edge Feather", "${cfg.edgeFeatherPx.roundToInt()} px", cfg.edgeFeatherPx, 0f..9f) { v ->
            onUpdateConfig(false) { it.copy(edgeFeatherPx = v) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onReprocessDepth, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Re-segment")
            }
            Button(
                onClick = onOpenMaskEditor,
                modifier = Modifier.weight(1f).testTag("open_mask_editor_button"),
            ) {
                Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refine Mask")
            }
        }
    }
}

@Composable
internal fun SceneTabContent(
    cfg: DepthConfig,
    onUpdateConfig: (Boolean, (DepthConfig) -> DepthConfig) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioSectionCard("3D Scene Mode") {
            SceneEffectMode.entries.forEach { mode ->
                val selected = cfg.sceneEffectMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig(true) { it.copy(sceneEffectMode = mode) } },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        RadioButton(selected = selected, onClick = { onUpdateConfig(true) { it.copy(sceneEffectMode = mode) } })
                    }
                }
            }
            LabeledSlider("Effect Intensity", "${(cfg.sceneIntensity * 100).roundToInt()}%", cfg.sceneIntensity, 0f..1f) { v ->
                onUpdateConfig(false) { it.copy(sceneIntensity = v) }
            }
            ToggleRow("Device Tilt Sensor", "Active during preview only to conserve battery", cfg.sceneTiltEnabled) { c ->
                onUpdateConfig(true) { it.copy(sceneTiltEnabled = c) }
            }
            ToggleRow("Respect Reduced Motion", "Honors Android accessibility animation preferences", cfg.respectReducedMotion) { c ->
                onUpdateConfig(true) { it.copy(respectReducedMotion = c) }
            }
        }

        StudioSectionCard("Lock Screen Controls") {
            ToggleRow(
                title = "Show Torch & Camera",
                subtitle = "Translucent circular quick buttons on the custom lock screen",
                checked = cfg.showLockScreenShortcuts,
                onCheckedChange = { c -> onUpdateConfig(true) { it.copy(showLockScreenShortcuts = c) } },
            )
        }
    }
}
