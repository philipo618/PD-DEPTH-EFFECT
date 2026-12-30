package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProcessingState
import com.example.data.model.SceneEffectMode
import com.example.system.rememberParallaxOffset
import com.example.ui.components.DepthSceneCanvas
import com.example.ui.viewmodel.MainUiState
import kotlin.math.roundToInt

@Composable
fun SceneEffectScreen(
    uiState: MainUiState,
    onNavigateBack: () -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val cs = MaterialTheme.colorScheme
    val cfg = uiState.config
    val tiltEnabled = cfg.sceneTiltEnabled && cfg.sceneEffectMode != SceneEffectMode.STATIC
    val parallaxOffset by rememberParallaxOffset(
        enabled = tiltEnabled,
        respectReducedMotion = cfg.respectReducedMotion,
    )
    val autoDark = (uiState.depthState as? DepthProcessingState.Ready)?.autoClockDark
        ?: (uiState.depthState as? DepthProcessingState.Fallback)?.autoClockDark
        ?: false

    Column(modifier = modifier.fillMaxSize()) {
        // Header matching Reference Panel 7
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("scene_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Scene Effect",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // Live interactive 3D preview box with "3D" pill badge
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    DepthSceneCanvas(
                        config = cfg,
                        backgroundBitmap = uiState.baseBitmap,
                        foregroundBitmap = uiState.foregroundBitmap,
                        autoClockDark = autoDark,
                        weather = uiState.weather,
                        parallaxNormalized = parallaxOffset,
                        enableAmbientMotion = true,
                        showClockOverlay = true,
                        showSafeAreaGuides = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    ) {
                        Text(
                            text = if (cfg.sceneEffectMode == SceneEffectMode.DYNAMIC_3D) "3D" else "2D",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Add life to your lock screen with\nreal 3D scene effect.",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                )
            }

            // 3 Mode Radio Cards
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        SceneEffectMode.entries.forEachIndexed { idx, mode ->
                            val selected = cfg.sceneEffectMode == mode
                            val (icon, iconColor, titleOverride, subOverride) = when (mode) {
                                SceneEffectMode.STATIC -> SceneRowStyle(
                                    Icons.Rounded.Image, Color(0xFF38BDF8), "Static Image", "No movement"
                                )
                                SceneEffectMode.SUBTLE_PARALLAX -> SceneRowStyle(
                                    Icons.Rounded.Landscape, Color(0xFF64748B), "Subtle Parallax", "Gentle movement"
                                )
                                SceneEffectMode.DYNAMIC_3D -> SceneRowStyle(
                                    Icons.Rounded.ViewInAr, Color(0xFF2185FF), "Dynamic 3D Scene", "Smooth 3D animation"
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateConfig { it.copy(sceneEffectMode = mode) } }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("scene_mode_${mode.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(iconColor.copy(alpha = 0.16f)),
                                ) {
                                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(titleOverride, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                    Text(subOverride, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                RadioButton(
                                    selected = selected,
                                    onClick = { onUpdateConfig { it.copy(sceneEffectMode = mode) } },
                                )
                            }
                            if (idx < SceneEffectMode.entries.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .height(0.75.dp)
                                        .background(cs.outlineVariant)
                                )
                            }
                        }
                    }
                }
            }

            // Intensity Slider & Motion Preferences
            item {
                LabeledSlider(
                    label = "Effect Intensity",
                    valueText = "${(cfg.sceneIntensity * 100).roundToInt()}%",
                    value = cfg.sceneIntensity,
                    range = 0f..1f,
                    onChange = { v -> onUpdateConfig { it.copy(sceneIntensity = v) } },
                )
                Spacer(modifier = Modifier.height(6.dp))
                StudioSectionCard("Motion Preferences") {
                    ToggleRow(
                        title = "Device Tilt Sensor",
                        subtitle = "Active only while previewing scenes to save battery",
                        checked = cfg.sceneTiltEnabled,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(sceneTiltEnabled = c) } },
                    )
                    ToggleRow(
                        title = "Respect Reduced Motion",
                        subtitle = "Honors Android accessibility animation settings",
                        checked = cfg.respectReducedMotion,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(respectReducedMotion = c) } },
                    )
                }
            }
        }
    }
}

private data class SceneRowStyle(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val title: String,
    val subtitle: String,
)
