package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryFolderGroup
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibraryQualityFilter
import com.example.data.LibraryRepository
import com.example.data.LibraryScanProgress
import com.example.data.LibrarySortOrder
import com.example.data.LibraryTab
import com.example.data.LibraryViewMode
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.playback.MediaKind
import com.example.playback.VesperMediaShare
import com.example.playback.formatTimecode
import com.example.ui.components.LibraryDeleteDialog
import com.example.ui.components.LibraryItemActionSheet
import com.example.ui.components.LibraryMediaDetailsSheet
import com.example.ui.components.LibrarySortSheet
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.components.VesperBackdropBlurBackground
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperBottomSheetSectionLabel
import com.example.ui.components.VesperEmptyStateCard
import com.example.ui.components.VesperFloatingBackButton
import com.example.ui.components.VesperFloatingCapsuleBar
import com.example.ui.components.VesperFloatingCapsuleIconButton
import com.example.ui.components.VesperFloatingReveal
import com.example.ui.components.VesperIllustrationKind
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.components.vesperMediaCardShape
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.VesperTheme

/**
 * Redesigned Folder Drill-Down View:
 * - Truly floating translucent second header (content scrolls cleanly BEHIND the header via contentPadding)
 * - Stable search bar that never auto-closes on scroll or data updates
 * - Hierarchical Subfolders section (e.g., WhatsApp Business -> nested subfolders inside it)
 * - 3 Inner View Layouts: GRID, LIST, and TILES (cinematic full-width showcase cards)
 * - Transparent clean card aesthetics, MiniVinylDiscThumb for audio, Heart favorites, and synchronous thumbnails
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFolderDetailView(
    selectedFolderUri: String,
    folderDisplayName: String,
    folders: List<LibraryFolderEntity>,
    mediaItems: List<LibraryMediaEntity>,
    viewMode: LibraryViewMode,
    searchQuery: String,
    qualityFilter: LibraryQualityFilter,
    sortOrder: LibrarySortOrder,
    isScanning: Boolean,
    scanProgress: LibraryScanProgress?,
    statusMessage: String?,
    onBack: () -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectViewMode: ((LibraryViewMode) -> Unit)? = null,
    onSearchQueryChange: (String) -> Unit,
    onQualityFilterChange: (LibraryQualityFilter) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onRescanClick: () -> Unit,
    onPlayLibraryItem: (items: List<LibraryMediaEntity>, index: Int) -> Unit,
    onAddToPlaylist: (LibraryMediaEntity) -> Unit,
    onDeleteMediaItem: (LibraryMediaEntity, Boolean) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
    hasLeftSidebar: Boolean = false,
    hasMiniPlayer: Boolean = false,
    isActivePage: Boolean = true,
    onOpenSubfolder: (String) -> Unit = {},
    onPlayNextItem: (LibraryMediaEntity) -> Unit = {},
    homeMediaFilter: LibraryMediaFilter = LibraryMediaFilter.ALL,
    favoriteUris: Set<String> = emptySet(),
    onToggleFavoriteItem: (LibraryMediaEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    var showSortSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    // Keyed to selectedFolderUri so search never auto-closes during scroll or library refreshes
    var isSearchExpanded by rememberSaveable(selectedFolderUri) { mutableStateOf(false) }
    var contextItem by remember { mutableStateOf<LibraryMediaEntity?>(null) }
    var detailsItem by remember { mutableStateOf<LibraryMediaEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<LibraryMediaEntity?>(null) }

    val searchFocusRequester = remember { FocusRequester() }
    val searchVisible = isSearchExpanded || searchQuery.isNotEmpty()

    val mediaGridState = rememberLazyGridState()
    val mediaListState = rememberLazyListState()
    val gridChromeVisible by rememberFloatingChromeVisible(mediaGridState)
    val listChromeVisible by rememberFloatingChromeVisible(mediaListState)
    val chromeVisible = searchVisible || (if (viewMode == LibraryViewMode.GRID) gridChromeVisible else listChromeVisible)

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = isActivePage && searchVisible) {
        if (searchQuery.isNotEmpty()) onSearchQueryChange("")
        isSearchExpanded = false
    }
    BackHandler(enabled = isActivePage && !searchVisible) {
        onBack()
    }

    val isFavoritesSmartFolder = selectedFolderUri == LibraryLogic.FAVORITES_BUCKET_KEY
    val isTreeFolder = selectedFolderUri.startsWith(LibraryLogic.TREE_NODE_PREFIX)

    val treeContents = remember(folders, mediaItems, selectedFolderUri, homeMediaFilter, isTreeFolder) {
        if (isTreeFolder) {
            LibraryLogic.buildFolderTreeLevel(
                folders = folders,
                mediaItems = mediaItems,
                parentBucketKey = selectedFolderUri,
                mediaFilter = homeMediaFilter
            )
        } else {
            null
        }
    }

    val childSubfolders = remember(treeContents, searchQuery) {
        val subs = treeContents?.subfolders.orEmpty()
        val q = searchQuery.trim()
        if (q.isEmpty()) subs else subs.filter { it.displayName.contains(q, ignoreCase = true) }
    }

    val displayedItems = remember(
        mediaItems,
        selectedFolderUri,
        searchQuery,
        qualityFilter,
        sortOrder,
        homeMediaFilter,
        favoriteUris,
        treeContents,
        isFavoritesSmartFolder,
        isTreeFolder
    ) {
        when {
            isFavoritesSmartFolder -> {
                val favItems = mediaItems.filter { it.uriString in favoriteUris }
                LibraryLogic.filterAndSortForTab(
                    items = favItems,
                    tab = LibraryTab.VIDEOS,
                    selectedFolderUri = null,
                    query = searchQuery,
                    qualityFilter = qualityFilter,
                    sortOrder = sortOrder
                ).let { filtered ->
                    // Preserve audio + video favorites together
                    val q = searchQuery.trim()
                    val base = favItems.filter { item ->
                        (q.isEmpty() || item.title.contains(q, ignoreCase = true)) &&
                            when (qualityFilter) {
                                LibraryQualityFilter.ALL -> true
                                LibraryQualityFilter.ULTRA_HD -> item.height >= 2160 || item.width >= 3840
                                LibraryQualityFilter.HD -> item.height >= 720 || item.width >= 1280
                                LibraryQualityFilter.LONG -> item.durationMs >= 20L * 60_000L
                            }
                    }
                    when (sortOrder) {
                        LibrarySortOrder.NAME_ASC -> base.sortedBy { it.title.lowercase() }
                        LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.title.lowercase() }
                        LibrarySortOrder.DATE_NEWEST -> base.sortedByDescending { it.dateModifiedMs }
                        LibrarySortOrder.DURATION_DESC -> base.sortedByDescending { it.durationMs }
                        LibrarySortOrder.SIZE_DESC -> base.sortedByDescending { it.sizeBytes }
                        LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.playCount }
                    }
                }
            }
            isTreeFolder -> {
                // Show direct files at this level; if no subfolders exist, show all matched files cleanly
                val source = treeContents?.directItems.orEmpty()
                val q = searchQuery.trim()
                val base = source.filter { item ->
                    (q.isEmpty() || item.title.contains(q, ignoreCase = true)) &&
                        when (qualityFilter) {
                            LibraryQualityFilter.ALL -> true
                            LibraryQualityFilter.ULTRA_HD -> item.height >= 2160 || item.width >= 3840
                            LibraryQualityFilter.HD -> item.height >= 720 || item.width >= 1280
                            LibraryQualityFilter.LONG -> item.durationMs >= 20L * 60_000L
                        }
                }
                when (sortOrder) {
                    LibrarySortOrder.NAME_ASC -> base.sortedBy { it.title.lowercase() }
                    LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.title.lowercase() }
                    LibrarySortOrder.DATE_NEWEST -> base.sortedByDescending { it.dateModifiedMs }
                    LibrarySortOrder.DURATION_DESC -> base.sortedByDescending { it.durationMs }
                    LibrarySortOrder.SIZE_DESC -> base.sortedByDescending { it.sizeBytes }
                    LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.playCount }
                }
            }
            else -> {
                val filteredByMedia = mediaItems.filter { item ->
                    when (homeMediaFilter) {
                        LibraryMediaFilter.ALL -> true
                        LibraryMediaFilter.VIDEO -> item.mediaKind == MediaKind.VIDEO.name
                        LibraryMediaFilter.AUDIO -> item.mediaKind == MediaKind.AUDIO.name
                    }
                }
                LibraryLogic.filterAndSortForTab(
                    items = filteredByMedia,
                    tab = LibraryTab.FOLDERS,
                    selectedFolderUri = selectedFolderUri,
                    query = searchQuery,
                    qualityFilter = qualityFilter,
                    sortOrder = sortOrder
                )
            }
        }
    }

    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = imeBottom > navBarsBottom + 24.dp
    val shellOffset = vesperShellBottomOffset(
        hasLeftSidebar = hasLeftSidebar,
        hasMiniPlayer = hasMiniPlayer
    )
    val floatingBarBottom = if (isImeVisible) imeBottom + 10.dp else navBarsBottom + 12.dp + shellOffset
    val bottomContentPadding = floatingBarBottom + (if (searchVisible) 140.dp else 82.dp)

    val listContentPadding = PaddingValues(
        top = 0.dp,
        bottom = bottomContentPadding,
        start = spacing.screenMargin,
        end = spacing.screenMargin
    )

    val backdropState = rememberVesperBackdropState()

    val filterChips = listOf(
        LibraryQualityFilter.ALL to stringResource(R.string.library_filter_all),
        LibraryQualityFilter.ULTRA_HD to stringResource(R.string.library_filter_uhd),
        LibraryQualityFilter.HD to stringResource(R.string.library_filter_hd),
        LibraryQualityFilter.LONG to stringResource(R.string.library_filter_long)
    )

    val viewModeIcon = when (viewMode) {
        LibraryViewMode.GRID -> Icons.AutoMirrored.Rounded.ViewList
        LibraryViewMode.LIST -> Icons.Rounded.ViewAgenda
        LibraryViewMode.TILES -> Icons.Rounded.GridView
    }
    val viewModeTooltip = when (viewMode) {
        LibraryViewMode.GRID -> stringResource(R.string.tooltip_list_view)
        LibraryViewMode.LIST -> stringResource(R.string.tooltip_tiles_view)
        LibraryViewMode.TILES -> stringResource(R.string.tooltip_grid_view)
    }

    val totalCountSubtitle = buildString {
        if (childSubfolders.isNotEmpty()) {
            append(stringResource(R.string.home_subfolder_count_format, childSubfolders.size))
            if (displayedItems.isNotEmpty()) append(" • ")
        }
        if (displayedItems.isNotEmpty() || childSubfolders.isEmpty()) {
            append(stringResource(R.string.home_folder_item_count_format, displayedItems.size))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = 1f))
            .testTag("home_folder_detail_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Absorb stray empty-space taps without merging child semantics so Home behind never leaks events
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { } }
        )

        val subfolderColumns = when {
            maxWidth >= 960.dp -> 4
            maxWidth >= 640.dp -> 3
            else -> 2
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .vesperBackdropSource(backdropState)
        ) {
            when {
                displayedItems.isEmpty() && childSubfolders.isEmpty() -> {
                    LazyColumn(
                        state = mediaListState,
                        contentPadding = listContentPadding,
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "folder_top_title") {
                            VesperTopTitleHeader(
                                title = folderDisplayName,
                                subtitle = totalCountSubtitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "folder_detail_header"
                            )
                        }
                        item(key = "header_controls") {
                            FolderStatusBannersBlock(
                                isScanning = isScanning,
                                scanProgress = scanProgress,
                                statusMessage = statusMessage,
                                onDismissStatus = onDismissStatus
                            )
                        }
                        item(key = "empty_card") {
                            val emptyTitle = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.library_no_search_results)
                            } else {
                                stringResource(R.string.library_folder_no_media)
                            }
                            VesperEmptyStateCard(
                                illustration = VesperIllustrationKind.EMPTY_LIBRARY,
                                title = emptyTitle,
                                body = emptyTitle,
                                actionLabel = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.action_clear_all)
                                } else {
                                    stringResource(R.string.tooltip_rescan)
                                },
                                actionIcon = if (searchQuery.isNotBlank()) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                actionTestTag = "folder_empty_action_cta",
                                onActionClick = {
                                    if (searchQuery.isNotBlank()) {
                                        onSearchQueryChange("")
                                        isSearchExpanded = false
                                    } else {
                                        onRescanClick()
                                    }
                                },
                                fillFullHeight = false,
                                modifier = Modifier.padding(top = spacing.lg)
                            )
                        }
                    }
                }

                viewMode == LibraryViewMode.GRID -> {
                    LazyVerticalGrid(
                        state = mediaGridState,
                        columns = GridCells.Adaptive(minSize = 164.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("folder_media_grid"),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                        contentPadding = listContentPadding
                    ) {
                        item(key = "folder_top_title", span = { GridItemSpan(maxLineSpan) }) {
                            VesperTopTitleHeader(
                                title = folderDisplayName,
                                subtitle = totalCountSubtitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "folder_detail_header"
                            )
                        }
                        item(key = "top_controls", span = { GridItemSpan(maxLineSpan) }) {
                            FolderStatusBannersBlock(
                                isScanning = isScanning,
                                scanProgress = scanProgress,
                                statusMessage = statusMessage,
                                onDismissStatus = onDismissStatus
                            )
                        }

                        if (childSubfolders.isNotEmpty()) {
                            item(key = "subfolders_grid", span = { GridItemSpan(maxLineSpan) }) {
                                SubfoldersVerticalGridBlock(
                                    subfolders = childSubfolders,
                                    columns = subfolderColumns,
                                    viewMode = viewMode,
                                    onOpenSubfolder = onOpenSubfolder
                                )
                            }
                        }

                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.uriString }
                        ) { index, item ->
                            FolderMediaGridCard(
                                item = item,
                                isFavorite = item.uriString in favoriteUris,
                                onToggleFavorite = { onToggleFavoriteItem(item) },
                                onClick = { onPlayLibraryItem(displayedItems, index) },
                                onOpenContextMenu = { contextItem = item }
                            )
                        }
                    }
                }

                viewMode == LibraryViewMode.TILES -> {
                    LazyColumn(
                        state = mediaListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("folder_media_tiles"),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                        contentPadding = listContentPadding
                    ) {
                        item(key = "folder_top_title") {
                            VesperTopTitleHeader(
                                title = folderDisplayName,
                                subtitle = totalCountSubtitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "folder_detail_header"
                            )
                        }
                        item(key = "top_controls") {
                            FolderStatusBannersBlock(
                                isScanning = isScanning,
                                scanProgress = scanProgress,
                                statusMessage = statusMessage,
                                onDismissStatus = onDismissStatus
                            )
                        }

                        if (childSubfolders.isNotEmpty()) {
                            item(key = "subfolders_tiles") {
                                SubfoldersVerticalGridBlock(
                                    subfolders = childSubfolders,
                                    columns = subfolderColumns,
                                    viewMode = viewMode,
                                    onOpenSubfolder = onOpenSubfolder
                                )
                            }
                        }

                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.uriString }
                        ) { index, item ->
                            FolderMediaTileCard(
                                item = item,
                                isFavorite = item.uriString in favoriteUris,
                                onToggleFavorite = { onToggleFavoriteItem(item) },
                                onClick = { onPlayLibraryItem(displayedItems, index) },
                                onOpenContextMenu = { contextItem = item }
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = mediaListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("folder_media_list"),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        contentPadding = listContentPadding
                    ) {
                        item(key = "folder_top_title") {
                            VesperTopTitleHeader(
                                title = folderDisplayName,
                                subtitle = totalCountSubtitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "folder_detail_header"
                            )
                        }
                        item(key = "top_controls") {
                            FolderStatusBannersBlock(
                                isScanning = isScanning,
                                scanProgress = scanProgress,
                                statusMessage = statusMessage,
                                onDismissStatus = onDismissStatus
                            )
                        }

                        if (childSubfolders.isNotEmpty()) {
                            item(key = "subfolders_list") {
                                SubfoldersVerticalGridBlock(
                                    subfolders = childSubfolders,
                                    columns = subfolderColumns,
                                    viewMode = viewMode,
                                    onOpenSubfolder = onOpenSubfolder
                                )
                            }
                        }

                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.uriString }
                        ) { index, item ->
                            FolderMediaListRow(
                                item = item,
                                isFavorite = item.uriString in favoriteUris,
                                onToggleFavorite = { onToggleFavoriteItem(item) },
                                onClick = { onPlayLibraryItem(displayedItems, index) },
                                onOpenContextMenu = { contextItem = item }
                            )
                        }
                    }
                }
            }
        }

        // Bottom-anchored floating controls (Back bottom-left, Search/View/Sort/Options bottom-right)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = spacing.screenMargin,
                    end = spacing.screenMargin,
                    bottom = floatingBarBottom
                )
        ) {
            if (searchVisible) {
                val pillShape = RoundedCornerShape(28.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .shadow(8.dp, pillShape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
                        .clip(pillShape)
                        .border(0.75.dp, colors.accent.copy(alpha = 0.55f), pillShape)
                ) {
                    VesperBackdropBlurBackground(
                        backdropState = backdropState,
                        shape = pillShape,
                        tintColor = colors.panelElevated.copy(alpha = 0.92f),
                        fallbackTintColor = colors.panelElevated.copy(alpha = 0.96f),
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(start = 16.dp, end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("folder_search_input")
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (searchQuery.isNotEmpty()) {
                                        onSearchQueryChange("")
                                    } else {
                                        isSearchExpanded = false
                                    }
                                }
                                .testTag("folder_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(
                                    if (searchQuery.isNotEmpty()) R.string.cd_clear_search else R.string.cd_close_search
                                ),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            VesperFloatingReveal(visible = chromeVisible) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VesperFloatingBackButton(
                        onClick = onBack,
                        backdropState = backdropState,
                        testTag = "folder_detail_back_button"
                    )

                    VesperFloatingCapsuleBar(backdropState = backdropState) {
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_library),
                            active = searchVisible,
                            onClick = {
                                if (searchVisible) {
                                    if (searchQuery.isNotEmpty()) onSearchQueryChange("")
                                    isSearchExpanded = false
                                } else {
                                    isSearchExpanded = true
                                }
                            },
                            testTag = "folder_search_toggle_button"
                        )
                        VesperFloatingCapsuleIconButton(
                            icon = viewModeIcon,
                            contentDescription = viewModeTooltip,
                            onClick = onToggleViewMode,
                            testTag = "folder_view_toggle_button"
                        )
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.cd_sort_library),
                            active = sortOrder != LibrarySortOrder.NAME_ASC,
                            onClick = { showSortSheet = true },
                            testTag = "folder_sort_button"
                        )
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Folder options",
                            active = qualityFilter != LibraryQualityFilter.ALL,
                            onClick = { showOptionsSheet = true },
                            testTag = "folder_options_button"
                        )
                    }
                }
            }
        }
    }

    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.panel,
            contentColor = colors.textPrimary,
            modifier = Modifier.testTag("folder_options_sheet")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
            ) {
                VesperBottomSheetSectionLabel("Quality Filter")
                filterChips.forEach { (chip, label) ->
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.Tune,
                        label = label,
                        selected = qualityFilter == chip,
                        onClick = {
                            onQualityFilterChange(chip)
                            showOptionsSheet = false
                        },
                        testTag = "folder_chip_${chip.name.lowercase()}"
                    )
                }
                VesperBottomSheetSectionLabel("Folder Actions")
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.tooltip_rescan),
                    onClick = {
                        showOptionsSheet = false
                        onRescanClick()
                    },
                    testTag = "folder_rescan_button"
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showSortSheet) {
        LibrarySortSheet(
            currentSort = sortOrder,
            onSelectSort = {
                onSortOrderChange(it)
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    contextItem?.let { item ->
        LibraryItemActionSheet(
            item = item,
            onPlay = {
                val idx = displayedItems.indexOfFirst { it.uriString == item.uriString }.coerceAtLeast(0)
                contextItem = null
                onPlayLibraryItem(displayedItems, idx)
            },
            onPlayNext = {
                contextItem = null
                onPlayNextItem(item)
            },
            onAddToPlaylist = {
                contextItem = null
                onAddToPlaylist(item)
            },
            isFavorite = item.uriString in favoriteUris,
            onToggleFavorite = {
                contextItem = null
                onToggleFavoriteItem(item)
            },
            onShare = {
                contextItem = null
                val kind = runCatching { MediaKind.valueOf(item.mediaKind) }.getOrDefault(MediaKind.UNKNOWN)
                VesperMediaShare.shareMedia(
                    context = context,
                    uri = Uri.parse(item.uriString),
                    title = item.title,
                    mediaKind = kind
                )
            },
            onShowDetails = {
                contextItem = null
                detailsItem = item
            },
            onRequestDelete = {
                contextItem = null
                deleteCandidate = item
            },
            onDismiss = { contextItem = null }
        )
    }

    detailsItem?.let { item ->
        val folderName = folders.firstOrNull { it.treeUriString == item.folderTreeUri }?.displayName
            ?: folderDisplayName
        LibraryMediaDetailsSheet(
            item = item,
            folderName = folderName,
            onDismiss = { detailsItem = null }
        )
    }

    deleteCandidate?.let { item ->
        LibraryDeleteDialog(
            item = item,
            onRemoveFromIndex = {
                deleteCandidate = null
                onDeleteMediaItem(item, false)
            },
            onDeleteFile = {
                deleteCandidate = null
                onDeleteMediaItem(item, true)
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun FolderStatusBannersBlock(
    isScanning: Boolean,
    scanProgress: LibraryScanProgress?,
    statusMessage: String?,
    onDismissStatus: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    if (!isScanning && statusMessage.isNullOrBlank()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        AnimatedVisibility(visible = isScanning, enter = fadeIn(), exit = fadeOut()) {
            FolderScanProgressBanner(
                progress = scanProgress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(visible = !statusMessage.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = colors.accentContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folder_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onAccentContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onDismissStatus) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_dismiss),
                            tint = colors.onAccentContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean top-to-bottom subfolder display that adapts seamlessly across Grid, List, and Tiles
 * view modes so tapping Grid / List / Tiles updates both subfolders and media files immediately.
 */
@Composable
private fun SubfoldersVerticalGridBlock(
    subfolders: List<LibraryFolderGroup>,
    columns: Int,
    viewMode: LibraryViewMode,
    onOpenSubfolder: (String) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp)
            .testTag("folder_subfolders_section"),
        verticalArrangement = Arrangement.spacedBy(if (viewMode == LibraryViewMode.LIST) spacing.xs else spacing.md)
    ) {
        Text(
            text = stringResource(R.string.subfolders_section_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary
        )
        when (viewMode) {
            LibraryViewMode.LIST -> {
                subfolders.forEach { sub ->
                    CleanSubfolderListRow(
                        group = sub,
                        onClick = { onOpenSubfolder(sub.bucketKey) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            LibraryViewMode.TILES -> {
                subfolders.forEach { sub ->
                    CleanSubfolderGridCard(
                        group = sub,
                        onClick = { onOpenSubfolder(sub.bucketKey) },
                        aspectRatio = 16f / 9f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            LibraryViewMode.GRID -> {
                val rows = remember(subfolders, columns) {
                    subfolders.chunked(columns.coerceAtLeast(1))
                }
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        rowItems.forEach { sub ->
                            CleanSubfolderGridCard(
                                group = sub,
                                onClick = { onOpenSubfolder(sub.bucketKey) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanSubfolderListRow(
    group: LibraryFolderGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val thumbShape = RoundedCornerShape(10.dp)
    val isAudioOnlyFolder = group.audioCount > 0 && group.videoCount == 0
    val initialThumb = remember(group.coverThumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(group.coverThumbnailPath)
    }
    val previewBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = group.coverThumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(group.coverThumbnailPath)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(6.dp)
            .testTag("folder_subfolder_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 48.dp)
                .clip(thumbShape)
                .background(colors.panel.copy(alpha = 0.56f))
                .border(0.6.dp, colors.divider.copy(alpha = 0.28f), thumbShape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isAudioOnlyFolder) {
                MiniVinylDiscThumb(
                    isPlaying = false,
                    accentColor = colors.accent,
                    modifier = Modifier.size(34.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                if (group.subfolderCount > 0) {
                    append(stringResource(R.string.home_subfolder_count_format, group.subfolderCount))
                    append(" • ")
                }
                append(stringResource(R.string.home_folder_item_count_format, group.itemCount))
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CleanSubfolderGridCard(
    group: LibraryFolderGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 10f
) {
    val colors = VesperTheme.colors
    val thumbShape = RoundedCornerShape(16.dp)
    val isAudioOnlyFolder = group.audioCount > 0 && group.videoCount == 0

    val initialThumb = remember(group.coverThumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(group.coverThumbnailPath)
    }
    val coverBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = group.coverThumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(group.coverThumbnailPath)
    }

    // Main card: only bottom corners sharp (0.dp); inner artwork keeps 16.dp radius & border untouched.
    Column(
        modifier = modifier
            .clip(vesperMediaCardShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("folder_subfolder_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(thumbShape)
                .background(colors.panel.copy(alpha = 0.55f))
                .border(0.6.dp, colors.divider.copy(alpha = 0.28f), thumbShape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = coverBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.45f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.58f)
                                )
                            )
                        )
                )
            } else if (isAudioOnlyFolder) {
                MiniVinylDiscThumb(
                    isPlaying = false,
                    accentColor = colors.accent,
                    modifier = Modifier.size(54.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(34.dp)
                )
            }

            if (group.subfolderCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xB80A0A0E), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_subfolder_count_format, group.subfolderCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(Color(0xBD0A0A0E), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_folder_item_count_format, group.itemCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF6F5F2)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 7.dp)
        ) {
            Text(
                text = group.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            val subtitleText = buildString {
                if (group.videoCount > 0 && group.audioCount > 0) {
                    append("${group.videoCount} video • ${group.audioCount} audio")
                } else if (group.videoCount > 0) {
                    append(stringResource(R.string.library_filter_videos_only))
                } else if (group.audioCount > 0) {
                    append(stringResource(R.string.library_filter_audio_only))
                }
            }
            if (subtitleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FolderScanProgressBanner(
    progress: LibraryScanProgress?,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Surface(
        color = colors.panel.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(0.5.dp, colors.divider.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .testTag("folder_scan_progress_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (progress != null && progress.totalCount > 0) {
                        stringResource(
                            R.string.library_scanning_format,
                            progress.scannedCount.coerceAtMost(progress.totalCount),
                            progress.totalCount
                        )
                    } else {
                        stringResource(R.string.library_scanning_preparing)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                if (!progress?.currentFileName.isNullOrBlank()) {
                    Text(
                        text = progress.currentFileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .weight(1f, fill = false)
                    )
                }
            }

            if (progress != null && progress.totalCount > 0) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    color = colors.accent,
                    trackColor = colors.panelElevated,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = colors.accent,
                    trackColor = colors.panelElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

/**
 * Layout 1: Clean Transparent Grid Card with edge-to-edge rounded thumbnail,
 * MiniVinylDiscThumb for audio without cover art, heart button, and crisp typography.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderMediaGridCard(
    item: LibraryMediaEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onOpenContextMenu: () -> Unit
) {
    val colors = VesperTheme.colors
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val thumbShape = RoundedCornerShape(16.dp)
    val resolutionBadge = remember(item.width, item.height) {
        LibraryLogic.classifyVideoResolution(item.width, item.height)
    }
    val sizeLabel = remember(item.sizeBytes) {
        LibraryLogic.formatFileSize(item.sizeBytes)
    }

    val initialThumb = remember(item.thumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(item.thumbnailPath)
    }
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = item.thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
    }

    // Main card: only bottom corners sharp (0.dp); inner artwork keeps 16.dp radius & border untouched.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(vesperMediaCardShape(16.dp))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onOpenContextMenu
            )
            .testTag("folder_media_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(thumbShape)
                .background(colors.panel.copy(alpha = 0.52f))
                .border(0.6.dp, colors.divider.copy(alpha = 0.28f), thumbShape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumbnailBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.50f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.52f)
                                )
                            )
                        )
                )
            } else if (isAudio) {
                MiniVinylDiscThumb(
                    isPlaying = false,
                    accentColor = colors.accent,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(32.dp)
                )
            }

            if (!resolutionBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xB80A0A0D), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = resolutionBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
            }

            IconButton(
                onClick = onOpenContextMenu,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("folder_item_more_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x880A0A0D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_item_options),
                        tint = Color(0xFFF5F4F0),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFE5486A),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .size(16.dp)
                )
            }

            if (item.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color(0xC40A0A0D), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = formatTimecode(item.durationMs),
                        style = VesperTheme.timecodeStyle,
                        color = Color(0xFFF5F4F0)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitleParts = listOfNotNull(
                if (isAudio) stringResource(R.string.library_filter_audio) else stringResource(R.string.library_filter_video),
                sizeLabel.takeIf { it.isNotBlank() }
            )
            Text(
                text = subtitleParts.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Layout 2: Clean Transparent Horizontal List Row with hairline divider, mini vinyl / thumbnail,
 * inline Heart toggle, and More button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderMediaListRow(
    item: LibraryMediaEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onOpenContextMenu: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val resolutionBadge = remember(item.width, item.height) {
        LibraryLogic.classifyVideoResolution(item.width, item.height)
    }
    val sizeLabel = remember(item.sizeBytes) {
        LibraryLogic.formatFileSize(item.sizeBytes)
    }

    val initialThumb = remember(item.thumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(item.thumbnailPath)
    }
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = item.thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
    }

    val rowShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .border(0.5.dp, colors.divider.copy(alpha = 0.18f), rowShape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onOpenContextMenu
            )
            .padding(start = 8.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
            .testTag("folder_media_row"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val thumbShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .width(if (isAudio) 52.dp else 96.dp)
                .aspectRatio(if (isAudio) 1f else 16f / 9f)
                .clip(thumbShape)
                .background(colors.panel.copy(alpha = 0.55f))
                .border(0.5.dp, colors.divider.copy(alpha = 0.25f), thumbShape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumbnailBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isAudio) {
                MiniVinylDiscThumb(
                    isPlaying = false,
                    accentColor = colors.accent,
                    modifier = Modifier.size(44.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (!isAudio && item.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color(0xC40A0A0D), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = formatTimecode(item.durationMs),
                        style = VesperTheme.timecodeStyle,
                        color = Color(0xFFF5F4F0)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            val metaParts = listOfNotNull(
                if (isAudio && item.durationMs > 0L) formatTimecode(item.durationMs) else null,
                resolutionBadge,
                sizeLabel.takeIf { it.isNotBlank() },
                if (isAudio) stringResource(R.string.library_filter_audio) else null
            )
            Text(
                text = metaParts.joinToString(" • ").ifBlank {
                    stringResource(if (isAudio) R.string.library_filter_audio else R.string.library_filter_video)
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("folder_item_favorite_button")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite_toggle),
                tint = if (isFavorite) Color(0xFFE5486A) else colors.textMuted,
                modifier = Modifier.size(19.dp)
            )
        }

        IconButton(
            onClick = onOpenContextMenu,
            modifier = Modifier.testTag("folder_item_more_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_item_options),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Layout 3: Cinematic Full-Width Showcase Tiles (TILES mode):
 * Large edge-to-edge 16:9 card with translucent bottom scrim, inline title/metadata,
 * favorite button, and centered play emblem.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderMediaTileCard(
    item: LibraryMediaEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onOpenContextMenu: () -> Unit
) {
    val colors = VesperTheme.colors
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val tileShape = RoundedCornerShape(20.dp)
    val resolutionBadge = remember(item.width, item.height) {
        LibraryLogic.classifyVideoResolution(item.width, item.height)
    }
    val sizeLabel = remember(item.sizeBytes) {
        LibraryLogic.formatFileSize(item.sizeBytes)
    }
    val initialThumb = remember(item.thumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(item.thumbnailPath)
    }
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = item.thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(tileShape)
            .background(colors.panel.copy(alpha = 0.62f))
            .border(0.75.dp, colors.divider.copy(alpha = 0.28f), tileShape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onOpenContextMenu
            )
            .testTag("folder_media_tile"),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumbnailBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isAudio) {
            MiniVinylDiscThumb(
                isPlaying = false,
                accentColor = colors.accent,
                modifier = Modifier.size(88.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(44.dp)
            )
        }

        // Smooth bottom overlay gradient for crisp readable metadata
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.16f),
                            0.42f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        // Top badges & actions
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!resolutionBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xB80A0A0D), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                }
                if (item.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xB80A0A0D), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = formatTimecode(item.durationMs),
                            style = VesperTheme.timecodeStyle,
                            color = Color(0xFFF5F4F0)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                        tint = if (isFavorite) Color(0xFFE5486A) else Color(0xFFF5F4F0),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onOpenContextMenu,
                    modifier = Modifier.testTag("folder_item_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_item_options),
                        tint = Color(0xFFF5F4F0),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom title & play badge
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFF7F7FA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = listOfNotNull(
                    if (isAudio) stringResource(R.string.library_filter_audio) else stringResource(R.string.library_filter_video),
                    sizeLabel.takeIf { it.isNotBlank() }
                )
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xCCF7F7FA),
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
