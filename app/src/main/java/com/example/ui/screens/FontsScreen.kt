package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockFontFamily
import com.example.data.model.FontCategory
import com.example.ui.theme.toComposeFontFamily

@Composable
fun FontsScreen(
    selectedFont: ClockFontFamily,
    onSelectFont: (ClockFontFamily) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val cs = MaterialTheme.colorScheme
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

    Column(modifier = modifier.fillMaxSize()) {
        // Header matching Reference Panel 6
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("fonts_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search fonts…") },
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
                    text = "Fonts",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("fonts_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search fonts")
                }
            }
        }

        // Category Filter Pills: All / Modern / Classic / Elegant
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                val isSelected = font == selectedFont
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) cs.primary else cs.outlineVariant,
                    ),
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
