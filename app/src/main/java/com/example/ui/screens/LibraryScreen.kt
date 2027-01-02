package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.DepthProject
import com.example.data.model.WallpaperItem
import com.example.data.wallpaper.OnlineWallpaperCategory
import com.example.data.wallpaper.OnlineWallpaperItem
import com.example.data.wallpaper.OnlineWallpaperRepository
import com.example.system.PinterestAppHelper
import com.example.system.PinterestLaunchResult
import com.example.ui.components.PdBubbleButton
import com.example.ui.components.PdGlowingCard
import com.example.ui.components.PdGlowingIconTile
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.PdCrimson
import com.example.ui.viewmodel.OnlineDiscoveryState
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
    onlineState: OnlineDiscoveryState,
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
    onSelectOnlineCategory: (OnlineWallpaperCategory) -> Unit,
    onSearchOnline: (String) -> Unit,
    onLoadOnline: (Boolean) -> Unit,
    onDownloadOnline: (OnlineWallpaperItem, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    var pinterestInstalled by remember { mutableStateOf(PinterestAppHelper.isPinterestInstalled(context)) }
    var sectionTab by remember { mutableIntStateOf(0) } // 0 = Local & Saved, 1 = Online Discover
    var activeFilter by remember { mutableStateOf(GalleryFilter.ALL) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var onlineSearchInput by remember { mutableStateOf(onlineState.query) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCreateChooser by remember { mutableStateOf(false) }
    var previewOnlineItem by remember { mutableStateOf<OnlineWallpaperItem?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                pinterestInstalled = PinterestAppHelper.isPinterestInstalled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launchPinterestSearch: (String) -> Unit = { query ->
        when (PinterestAppHelper.openWallpaperSearch(context, query)) {
            PinterestLaunchResult.OPENED_IN_APP ->
                onShowMessage("Opened in Pinterest App — share or download any image to import.")
            PinterestLaunchResult.OPENED_IN_BROWSER ->
                onShowMessage("Pinterest app not found — opened in browser.")
            PinterestLaunchResult.FAILED ->
                onShowMessage("Unable to open Pinterest on this device.")
        }
    }

    LaunchedEffect(sectionTab) {
        if (sectionTab == 1 && onlineState.items.isEmpty() && !onlineState.isLoading) {
            onLoadOnline(true)
        }
    }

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

    previewOnlineItem?.let { item ->
        val progress = onlineState.downloadingIds[item.id]
        AlertDialog(
            onDismissRequest = { previewOnlineItem = null },
            title = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val dialogRequest = remember(item.thumbUrl) {
                        ImageRequest.Builder(context)
                            .data(item.thumbUrl)
                            .addHeader("User-Agent", OnlineWallpaperRepository.APP_USER_AGENT)
                            .addHeader("Accept", "image/*")
                            .crossfade(true)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = dialogRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                CircularProgressIndicator(color = ElectricBlue, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                            }
                        },
                        error = {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceVariant),
                    )
                    Text(
                        text = "${item.widthPx} × ${item.heightPx} px",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ElectricBlue,
                    )
                    Text(
                        text = item.attributionLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = progress == null,
                    onClick = {
                        onDownloadOnline(item, true)
                        previewOnlineItem = null
                    },
                    modifier = Modifier.testTag("online_dialog_apply"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download & Apply")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        enabled = progress == null,
                        onClick = {
                            onDownloadOnline(item, false)
                            previewOnlineItem = null
                        },
                    ) { Text("Save") }
                    TextButton(onClick = { previewOnlineItem = null }) { Text("Close") }
                }
            },
        )
    }

    if (showCreateChooser) {
        AlertDialog(
            onDismissRequest = { showCreateChooser = false },
            title = { Text("Add Lock Screen Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a portrait photo from your gallery or capture a new shot. Original image quality is preserved for cropping and depth extraction.",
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
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (searchOpen && sectionTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search local backgrounds…") },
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
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                if (sectionTab == 0) {
                    IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("library_search_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search backgrounds")
                    }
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

        PrimaryTabRow(
            selectedTabIndex = sectionTab,
            containerColor = Color.Transparent,
        ) {
            Tab(
                selected = sectionTab == 0,
                onClick = { sectionTab = 0 },
                text = { Text("Local & Saved", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("library_tab_local"),
            )
            Tab(
                selected = sectionTab == 1,
                onClick = { sectionTab = 1 },
                text = { Text("Online Discover", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("library_tab_online"),
            )
        }

        if (sectionTab == 0) {
            // Local Filter Chips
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

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (filteredWallpapers.isEmpty()) {
                    item {
                        PdGlowingCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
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
                                    textAlign = TextAlign.Center,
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
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                PdBubbleButton(
                    text = "Add Photo",
                    leadingIcon = Icons.Rounded.Add,
                    height = 48.dp,
                    onClick = { showCreateChooser = true },
                    modifier = Modifier.weight(1.25f).testTag("library_import_button"),
                )
                PdBubbleButton(
                    text = "Pinterest",
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    startColor = Color(0xFFD60023),
                    endColor = Color(0xFFFF3855),
                    rimColor = Color(0xFFFFB2BE),
                    height = 48.dp,
                    horizontalPadding = 14.dp,
                    onClick = { launchPinterestSearch("3d depth effect lock screen wallpaper") },
                    modifier = Modifier.weight(0.95f).testTag("library_local_pinterest_button"),
                )
            }
        } else {
            // ── Online Discover Tab (Wikimedia Commons API + Pinterest Deep Link) ──
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    OutlinedTextField(
                        value = onlineSearchInput,
                        onValueChange = { onlineSearchInput = it },
                        singleLine = true,
                        placeholder = { Text("Search online wallpapers…") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchOnline(onlineSearchInput) }),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).testTag("online_search_input"),
                    )
                    Button(
                        onClick = { onSearchOnline(onlineSearchInput) },
                        enabled = !onlineState.isLoading,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(50.dp).testTag("online_search_button"),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search online")
                    }
                    IconButton(
                        onClick = { onLoadOnline(true) },
                        enabled = !onlineState.isLoading,
                        modifier = Modifier.testTag("online_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh online wallpapers")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    OnlineWallpaperCategory.entries.forEach { cat ->
                        val active = onlineState.selectedCategory == cat && onlineState.query.isBlank()
                        FilterChip(
                            selected = active,
                            onClick = {
                                onlineSearchInput = ""
                                onSelectOnlineCategory(cat)
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = cs.onPrimary,
                            ),
                            label = { Text(cat.label, fontSize = 12.sp) },
                            modifier = Modifier.testTag("online_cat_${cat.name.lowercase()}"),
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Native Pinterest App Connect Banner Card scrolls smoothly with the grid
                    item(key = "pinterest_banner") {
                        PdGlowingCard(
                            cornerRadius = 20.dp,
                            borderColor = PdCrimson.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth().testTag("online_pinterest_card"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        PdGlowingIconTile(
                                            icon = Icons.Rounded.Wallpaper,
                                            tint = Color(0xFFFF3855),
                                            size = 40.dp,
                                            cornerRadius = 12.dp,
                                            iconSize = 20.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Pinterest App Wallpapers",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = cs.onSurface,
                                            )
                                            Text(
                                                text = if (pinterestInstalled) "Opens straight in Pinterest app" else "Install Pinterest app for best stability",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = (if (pinterestInstalled) EmeraldStatus else Color(0xFFF59E0B)).copy(alpha = 0.18f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            (if (pinterestInstalled) EmeraldStatus else Color(0xFFF59E0B)).copy(alpha = 0.6f),
                                        ),
                                    ) {
                                        Text(
                                            text = if (pinterestInstalled) "App Ready" else "Web",
                                            color = if (pinterestInstalled) EmeraldStatus else Color(0xFFF59E0B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                ) {
                                    PinterestAppHelper.WALLPAPER_SEARCH_TOPICS.forEach { (label, query) ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { launchPinterestSearch(query) },
                                            shape = RoundedCornerShape(50),
                                            label = { Text(label, fontSize = 11.sp) },
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    PdBubbleButton(
                                        text = if (pinterestInstalled) "Open Pinterest App" else "Browse Pinterest",
                                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        startColor = Color(0xFFD60023),
                                        endColor = Color(0xFFFF3855),
                                        rimColor = Color(0xFFFFB2BE),
                                        height = 42.dp,
                                        fontSizeSp = 12f,
                                        onClick = {
                                            val q = onlineSearchInput.ifBlank { onlineState.selectedCategory.label }
                                            launchPinterestSearch(q)
                                        },
                                        modifier = Modifier.weight(1.35f).testTag("online_pinterest_button"),
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (pinterestInstalled) {
                                                val res = PinterestAppHelper.openPinterestHome(context)
                                                if (res == PinterestLaunchResult.FAILED) {
                                                    onShowMessage("Unable to open Pinterest.")
                                                }
                                            } else {
                                                if (!PinterestAppHelper.openPinterestInPlayStore(context)) {
                                                    onShowMessage("Unable to open Google Play Store.")
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(0.9f).height(42.dp).testTag("online_pinterest_secondary_button"),
                                    ) {
                                        Text(if (pinterestInstalled) "My Pins" else "Get App", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Text(
                                    text = "Tip: Inside Pinterest, tap Share → PD Depth Effect (or Download image & Add Photo).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item(key = "wikimedia_header") {
                        Text(
                            text = "Wikimedia Commons (Free CC Photos)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    when {
                        onlineState.isLoading -> {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                ) {
                                    CircularProgressIndicator(color = ElectricBlue)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Loading online wallpapers…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                        onlineState.isOffline -> {
                            item {
                                PdGlowingCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(24.dp),
                                    ) {
                                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(34.dp))
                                        Text("No Internet Connection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Connect to Wi-Fi or mobile data to browse online wallpapers, or use your local library anytime.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Button(onClick = { onLoadOnline(true) }, shape = RoundedCornerShape(50)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }
                        onlineState.errorMessage != null -> {
                            item {
                                PdGlowingCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(24.dp),
                                    ) {
                                        Text("Could not load wallpapers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            onlineState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Button(onClick = { onLoadOnline(true) }, shape = RoundedCornerShape(50)) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }
                        onlineState.items.isEmpty() -> {
                            item {
                                PdGlowingCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(28.dp),
                                    ) {
                                        Text("No online wallpapers found", style = MaterialTheme.typography.titleSmall)
                                        Text("Try a broader search term or another category.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        else -> {
                            items(onlineState.items.chunked(2)) { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { item ->
                                        OnlineWallpaperTile(
                                            item = item,
                                            downloadProgress = onlineState.downloadingIds[item.id],
                                            onClick = { previewOnlineItem = item },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }

                            if (onlineState.hasMore) {
                                item {
                                    OutlinedButton(
                                        onClick = { onLoadOnline(false) },
                                        enabled = !onlineState.isLoadingMore,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("online_load_more"),
                                    ) {
                                        if (onlineState.isLoadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text("Load More")
                                        }
                                    }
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
private fun OnlineWallpaperTile(
    item: OnlineWallpaperItem,
    downloadProgress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .aspectRatio(0.68f)
            .clickable(onClick = onClick)
            .testTag("online_card_${item.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val context = LocalContext.current
            val tileRequest = remember(item.thumbUrl) {
                ImageRequest.Builder(context)
                    .data(item.thumbUrl)
                    .addHeader("User-Agent", OnlineWallpaperRepository.APP_USER_AGENT)
                    .addHeader("Accept", "image/*")
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = tileRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize().background(cs.surfaceVariant),
                    ) {
                        CircularProgressIndicator(
                            color = ElectricBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                error = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize().background(cs.surfaceVariant),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "Tap to preview",
                                fontSize = 10.sp,
                                color = cs.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize().background(cs.surfaceVariant),
            )
            if (downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(4.dp),
                )
            }
            if (item.license.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                ) {
                    Text(
                        text = item.license.take(16),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.82f))))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Column {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.widthPx}×${item.heightPx}",
                        color = Color(0xFFB3C7E8),
                        fontSize = 9.5.sp,
                    )
                }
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
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
    PdGlowingCard(
        cornerRadius = 18.dp,
        modifier = Modifier.width(164.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(cs.surfaceVariant)
                    .clickable(onClick = onPreview),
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
                    "${project.config.clockStyle.label} · ${project.config.sceneEffectMode.label}",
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
