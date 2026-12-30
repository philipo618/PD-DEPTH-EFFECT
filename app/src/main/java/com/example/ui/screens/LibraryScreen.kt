package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DepthProject
import com.example.data.model.WallpaperItem
import com.example.ui.theme.PdCrimson
import java.io.File

private enum class GalleryFilter(val label: String) {
    ALL("All"),
    DEPTH("Depth"),
    SCENE("Scene"),
    FAVORITES("Favorites"),
}

@Composable
fun LibraryScreen(
    wallpapers: List<WallpaperItem>,
    projects: List<DepthProject>,
    selectedWallpaperId: String,
    favoriteWallpaperIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onSelectWallpaper: (WallpaperItem) -> Unit,
    onImportPhotoUri: (Uri) -> Unit,
    onCreateCameraUri: () -> Uri,
    onCameraCaptured: (Boolean) -> Unit,
    onReCropActive: () -> Unit,
    onDeleteCustomWallpaper: (WallpaperItem) -> Unit,
    onOpenProject: (DepthProject) -> Unit,
    onDuplicateProject: (DepthProject) -> Unit,
    onDeleteProject: (DepthProject) -> Unit,
    onPreviewAndApplyProject: (DepthProject) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var activeFilter by remember { mutableStateOf(GalleryFilter.ALL) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCreateChooser by remember { mutableStateOf(false) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) onImportPhotoUri(uri) },
    )
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success -> onCameraCaptured(success) },
    )

    val filteredWallpapers = remember(wallpapers, activeFilter, searchQuery, favoriteWallpaperIds) {
        wallpapers.filter { wp ->
            val matchesQuery = searchQuery.isBlank() ||
                wp.title.contains(searchQuery, ignoreCase = true) ||
                wp.subtitle.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                GalleryFilter.ALL -> true
                GalleryFilter.DEPTH -> wp.recommendedMode == "PORTRAIT_ML" || wp.recommendedMode == "AUTO"
                GalleryFilter.SCENE -> wp.recommendedMode == "OBJECT_SALIENCY" || wp.recommendedMode == "AUTO"
                GalleryFilter.FAVORITES -> wp.id in favoriteWallpaperIds
            }
            matchesQuery && matchesFilter
        }
    }

    val filteredProjects = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    if (showCreateChooser) {
        AlertDialog(
            onDismissRequest = { showCreateChooser = false },
            title = { Text("Add Lock Screen Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a portrait photo from your gallery or capture a new shot for the lock screen depth effect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            showCreateChooser = false
                            openDocLauncher.launch(arrayOf("image/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import from Gallery")
                    }
                    OutlinedButton(
                        onClick = {
                            showCreateChooser = false
                            cameraLauncher.launch(onCreateCameraUri())
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Photo with Camera")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreateChooser = false }) { Text("Cancel") }
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // ── Header Bar matching Reference Panel 2 ──────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search backgrounds…") },
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchOpen = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).testTag("library_search_input"),
                )
            } else {
                Text(
                    text = "Backgrounds",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("library_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search backgrounds")
                }
            }
            Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Import from Gallery") },
                        leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            openDocLauncher.launch(arrayOf("image/*"))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Take Photo") },
                        leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            cameraLauncher.launch(onCreateCameraUri())
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Crop Active Photo") },
                        leadingIcon = { Icon(Icons.Rounded.Crop, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onReCropActive()
                        },
                    )
                }
            }
        }

        // ── Pill Filter Chips: All / Depth / Scene / Favorites ─────────────────
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            GalleryFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { activeFilter = filter },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primary,
                        selectedLabelColor = cs.onPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = cs.outlineVariant,
                    ),
                    label = { Text(filter.label, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("gallery_filter_${filter.name.lowercase()}"),
                )
            }
        }

        // ── Main Content Grid ──────────────────────────────────────────────────
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (filteredWallpapers.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp),
                        ) {
                            Icon(
                                imageVector = if (activeFilter == GalleryFilter.FAVORITES) Icons.Rounded.FavoriteBorder else Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (activeFilter == GalleryFilter.FAVORITES) "No favorites yet" else "No matching backgrounds",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Text(
                                text = if (activeFilter == GalleryFilter.FAVORITES) "Tap the heart icon on any background to save it here."
                                else "Try a different filter or add your own photo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredWallpapers.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { wp ->
                            WallpaperTile(
                                item = wp,
                                selected = wp.id == selectedWallpaperId,
                                isFavorite = wp.id in favoriteWallpaperIds,
                                onToggleFavorite = { onToggleFavorite(wp.id) },
                                onSelect = { onSelectWallpaper(wp) },
                                onDelete = { onDeleteCustomWallpaper(wp) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (activeFilter == GalleryFilter.ALL && filteredProjects.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Saved Lock Styles (${filteredProjects.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredProjects, key = { it.id }) { proj ->
                            SavedProjectCard(
                                project = proj,
                                onPreview = { onPreviewAndApplyProject(proj) },
                                onEdit = { onOpenProject(proj) },
                                onDuplicate = { onDuplicateProject(proj) },
                                onDelete = { onDeleteProject(proj) },
                            )
                        }
                    }
                }
            }
        }

        // ── Prominent Pill "+ Create New" Action Button ────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Button(
                onClick = { showCreateChooser = true },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("library_import_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Photo", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun WallpaperTile(
    item: WallpaperItem,
    selected: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = modifier
            .aspectRatio(0.68f)
            .clickable(onClick = onSelect)
            .testTag("wallpaper_card_${item.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = if (item.isBundled) {
                    when (item.drawableName) {
                        "img_portrait_woman" -> R.drawable.img_portrait_woman
                        "img_portrait_man" -> R.drawable.img_portrait_man
                        "img_camellia_flower" -> R.drawable.img_camellia_flower
                        "img_sunset_bonsai" -> R.drawable.img_sunset_bonsai
                        else -> null
                    }
                } else {
                    item.localFilePath?.let { File(it) }
                },
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Selected checkmark top-left
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = cs.primary,
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp).size(24.dp),
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = cs.onPrimary,
                        modifier = Modifier.padding(2.dp),
                    )
                }
            }

            // Heart favorite button top-right (48dp touch target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite)
                    .testTag("favorite_toggle_${item.id}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) PdCrimson else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (!item.isBundled) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove imported photo",
                            tint = Color.White,
                            modifier = Modifier.padding(6.dp).size(16.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.76f))))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SavedProjectCard(
    project: DepthProject,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.width(164.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(cs.surfaceVariant)
                    .clickable(onClick = onPreview)
            ) {
                if (!project.thumbnailPath.isNullOrBlank() && File(project.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(project.thumbnailPath),
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        Icons.Rounded.Wallpaper,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(project.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${project.config.clockFont.label} · ${project.config.sceneEffectMode.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit project", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate project", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project", tint = cs.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
