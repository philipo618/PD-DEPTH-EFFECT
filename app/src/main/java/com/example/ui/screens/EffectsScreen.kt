package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DepthConfig
import com.example.data.model.SceneEffectMode
import com.example.ui.viewmodel.MainUiState
import java.io.File
import kotlin.math.roundToInt

private data class ColorGradePreset(
    val name: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val temperature: Float,
    val blur: Float,
)

private val gradePresets = listOf(
    ColorGradePreset("Natural", 0f, 1.0f, 1.0f, 0f, 0f),
    ColorGradePreset("Cinematic Warm", 0.02f, 1.14f, 1.12f, 0.35f, 2f),
    ColorGradePreset("Arctic Cool", 0.0f, 1.08f, 0.92f, -0.45f, 1f),
    ColorGradePreset("Studio Mono", 0.02f, 1.24f, 0.0f, 0f, 3f),
    ColorGradePreset("Dreamy Bokeh", 0.04f, 0.98f, 1.08f, 0.12f, 10f),
)

@Composable
fun EffectsScreen(
    uiState: MainUiState,
    onNavigateBack: () -> Unit,
    onOpenSceneEffect: () -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val cs = MaterialTheme.colorScheme
    val cfg = uiState.config
    var showColorFilters by remember { mutableStateOf(false) }

    val thumbModel: Any? = uiState.activeWallpaper?.let { wp ->
        if (wp.isBundled) {
            when (wp.drawableName) {
                "img_portrait_woman" -> R.drawable.img_portrait_woman
                "img_portrait_man" -> R.drawable.img_portrait_man
                "img_camellia_flower" -> R.drawable.img_camellia_flower
                "img_sunset_bonsai" -> R.drawable.img_sunset_bonsai
                else -> null
            }
        } else {
            wp.localFilePath?.let { File(it) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header matching Reference Panel 5
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("effects_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Effects",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // Depth Effect Thumbnail Row
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdateConfig { it.copy(depthEffectEnabled = !it.depthEffectEnabled) } }
                        .testTag("effects_depth_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = thumbModel,
                                contentDescription = "Depth Effect preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Depth Effect", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            Text(
                                "Bring the subject forward with depth.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (cfg.depthEffectEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (cfg.depthEffectEnabled) "Enabled" else "Disabled",
                            tint = if (cfg.depthEffectEnabled) cs.primary else cs.outline,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            // Scene Effect Thumbnail Row
            item {
                val sceneOn = cfg.sceneEffectMode != SceneEffectMode.STATIC
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSceneEffect)
                        .testTag("effects_scene_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_sunset_bonsai,
                                contentDescription = "Scene Effect preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scene Effect", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            Text(
                                "Add 3D scene and parallax motion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = sceneOn,
                            onCheckedChange = { enabled ->
                                onUpdateConfig {
                                    it.copy(
                                        sceneEffectMode = if (enabled) SceneEffectMode.SUBTLE_PARALLAX else SceneEffectMode.STATIC
                                    )
                                }
                            },
                        )
                    }
                }
            }

            // Other Effects Section Header
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Other Effects",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
            }

            // Background Blur Row
            item {
                val blurOn = cfg.backgroundBlurRadius >= 1f
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2185FF).copy(alpha = 0.16f)),
                            ) {
                                Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = Color(0xFF2185FF), modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Background Blur", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text("Blur background smoothly.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Switch(
                                checked = blurOn,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig {
                                        it.copy(backgroundBlurRadius = if (enabled) 10f else 0f)
                                    }
                                },
                            )
                        }
                        AnimatedVisibility(visible = blurOn) {
                            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                                LabeledSlider(
                                    label = "Blur Strength",
                                    valueText = "${cfg.backgroundBlurRadius.roundToInt()} px",
                                    value = cfg.backgroundBlurRadius,
                                    range = 1f..22f,
                                    onChange = { v -> onUpdateConfig { it.copy(backgroundBlurRadius = v) } },
                                )
                            }
                        }
                    }
                }
            }

            // Colour Filter Row
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showColorFilters = !showColorFilters },
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val isAdjusted = cfg.bgBrightness != 0f || cfg.bgContrast != 1f || cfg.bgSaturation != 1f || cfg.bgTemperature != 0f
                                Text("Colour Filter", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(
                                    if (isAdjusted) "Custom tone active · tap to refine." else "Natural tone · adjust brightness & warmth.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (showColorFilters) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (showColorFilters) "Collapse filters" else "Expand filters",
                                tint = cs.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = showColorFilters) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                ) {
                                    gradePresets.forEach { p ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                onUpdateConfig {
                                                    it.copy(
                                                        bgBrightness = p.brightness,
                                                        bgContrast = p.contrast,
                                                        bgSaturation = p.saturation,
                                                        bgTemperature = p.temperature,
                                                        backgroundBlurRadius = p.blur,
                                                    )
                                                }
                                            },
                                            label = { Text(p.name) },
                                        )
                                    }
                                }
                                LabeledSlider("Brightness", "${(cfg.bgBrightness * 100).roundToInt()}%", cfg.bgBrightness, -0.35f..0.35f) { v ->
                                    onUpdateConfig { it.copy(bgBrightness = v) }
                                }
                                LabeledSlider("Contrast", "${(cfg.bgContrast * 100).roundToInt()}%", cfg.bgContrast, 0.7f..1.5f) { v ->
                                    onUpdateConfig { it.copy(bgContrast = v) }
                                }
                                LabeledSlider("Saturation", "${(cfg.bgSaturation * 100).roundToInt()}%", cfg.bgSaturation, 0f..1.6f) { v ->
                                    onUpdateConfig { it.copy(bgSaturation = v) }
                                }
                                LabeledSlider("Temperature", "${(cfg.bgTemperature * 100).roundToInt()}", cfg.bgTemperature, -0.8f..0.8f) { v ->
                                    onUpdateConfig { it.copy(bgTemperature = v) }
                                }
                                LabeledSlider("Dim Scrim", "${(cfg.backgroundDimAlpha * 100).roundToInt()}%", cfg.backgroundDimAlpha, 0f..0.55f) { v ->
                                    onUpdateConfig { it.copy(backgroundDimAlpha = v) }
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
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
