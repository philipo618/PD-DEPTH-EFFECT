package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePalette
import com.example.data.model.AppearanceMode
import com.example.data.model.DepthConfig
import com.example.ui.components.PdBrandBadge

private val referencePalettes = listOf(
    AppThemePalette.BLUE,
    AppThemePalette.DARK_BLUE,
    AppThemePalette.PURPLE,
    AppThemePalette.RED,
    AppThemePalette.GREEN,
    AppThemePalette.TEAL,
    AppThemePalette.BLACK,
    AppThemePalette.LIGHT,
)

@Composable
fun ThemeScreen(
    config: DepthConfig,
    onNavigateBack: () -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val cs = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxSize()) {
        // Header matching Reference Panel 8
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("theme_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Theme",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // 3 interactive PD Brand Icon Previews at top
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val iconVariants = listOf(
                        Triple(Color(0xFF0A1931), AppThemePalette.DARK_BLUE, "Navy"),
                        Triple(Color(0xFF090A0D), AppThemePalette.RED, "Crimson"),
                        Triple(Color(0xFF232C3B), AppThemePalette.TEAL, "Slate"),
                    )
                    iconVariants.forEachIndexed { idx, (bg, targetPalette, label) ->
                        val active = (idx == 0 && config.themePalette in listOf(AppThemePalette.BLUE, AppThemePalette.DARK_BLUE)) ||
                            (idx == 1 && config.themePalette in listOf(AppThemePalette.RED, AppThemePalette.BLACK, AppThemePalette.PURE_BLACK)) ||
                            (idx == 2 && config.themePalette in listOf(AppThemePalette.LIGHT, AppThemePalette.TEAL, AppThemePalette.GREEN, AppThemePalette.PURPLE))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cs.surface,
                                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) cs.primary else cs.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        onUpdateConfig { it.copy(themePalette = targetPalette) }
                                    }
                                    .padding(2.dp)
                                    .testTag("theme_preview_${label.lowercase()}"),
                            ) {
                                Box(modifier = Modifier.padding(8.dp)) {
                                    PdBrandBadge(
                                        containerColor = bg,
                                        size = 64.dp,
                                        cornerRadius = 16.dp,
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) cs.primary else cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Appearance Mode (Light / Dark / System)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppearanceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.appearanceMode == mode,
                            onClick = { onUpdateConfig { it.copy(appearanceMode = mode) } },
                            shape = RoundedCornerShape(50),
                            label = { Text(mode.label, fontWeight = FontWeight.Medium) },
                            modifier = Modifier.testTag("appearance_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            // Color Dot Radio List matching Reference Panel 8
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        referencePalettes.forEachIndexed { idx, pal ->
                            val selected = config.themePalette == pal
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateConfig {
                                            val nextAppearance = when (pal) {
                                                AppThemePalette.LIGHT -> AppearanceMode.LIGHT
                                                else -> it.appearanceMode
                                            }
                                            it.copy(themePalette = pal, appearanceMode = nextAppearance)
                                        }
                                    }
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("theme_${pal.name.lowercase()}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.accentHex))
                                        .border(1.dp, cs.outline, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = pal.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig {
                                            val nextAppearance = if (pal == AppThemePalette.LIGHT) AppearanceMode.LIGHT else it.appearanceMode
                                            it.copy(themePalette = pal, appearanceMode = nextAppearance)
                                        }
                                    },
                                )
                            }
                            if (idx < referencePalettes.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(0.75.dp)
                                        .background(cs.outlineVariant)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
