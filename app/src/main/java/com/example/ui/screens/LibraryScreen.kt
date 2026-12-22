package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryQualityFilter
import com.example.data.LibraryRepository
import com.example.data.LibraryScanProgress
import com.example.data.LibrarySortOrder
import com.example.data.LibraryTab
import com.example.data.LibraryViewMode
import com.example.playback.MediaKind
import com.example.playback.formatTimecode
import com.example.ui.components.LibraryDeleteDialog
import com.example.ui.components.LibraryFoldersSheet
import com.example.ui.components.LibraryItemActionSheet
import com.example.ui.components.LibraryMediaDetailsSheet
import com.example.ui.components.LibrarySortSheet
import com.example.ui.components.VesperEmptyStateCard
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.components.VesperIllustrationKind
import com.example.ui.components.VesperStaggeredReveal
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.theme.VesperTheme

/**
 * Screen 3 — Library:
 * - Tabs for Videos, Audio, and Folders (with folder drill-down + BackHandler)
 * - Grid / List view toggle
 * - Cached 16:9 thumbnails with duration & resolution badges
 * - Live search, Sort sheet, and quality/duration filter chips
 * - Long-press (and item options menu) for Play, Add to playlist, Details, and Delete
 * - Non-blocking background scan progress bar + bespoke Empty & Error illustrations
 */
@Composable
fun LibraryScreen(
    folders: List<LibraryFolderEntity>,
    mediaItems: List<LibraryMediaEntity>,
    activeTab: LibraryTab,
    viewMode: LibraryViewMode,
    selectedFolderUri: String?,
    searchQuery: String,
    qualityFilter: LibraryQualityFilter,
    sortOrder: LibrarySortOrder,
    isScanning: Boolean,
    scanProgress: LibraryScanProgress?,
    errorMessage: String?,
    statusMessage: String?,
    onTabChange: (LibraryTab) -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onQualityFilterChange: (LibraryQualityFilter) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onAddFolderClick: () -> Unit,
    onAutoScanStorageClick: () -> Unit = {},
    onRemoveFolderClick: (String) -> Unit,
    onRescanClick: () -> Unit,
    onPlayLibraryItem: (items: List<LibraryMediaEntity>, index: Int) -> Unit,
    onAddToPlaylist: (LibraryMediaEntity) -> Unit,
    onDeleteMediaItem: (LibraryMediaEntity, Boolean) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
    hasLeftSidebar: Boolean = false,
    hasMiniPlayer: Boolean = false,
    isActivePage: Boolean = true
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    var showSortSheet by remember { mutableStateOf(false) }
    var showFoldersSheet by remember { mutableStateOf(false) }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var contextItem by remember { mutableStateOf<LibraryMediaEntity?>(null) }
    var detailsItem by remember { mutableStateOf<LibraryMediaEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<LibraryMediaEntity?>(null) }

    val searchFocusRequester = remember { FocusRequester() }
    val searchVisible = isSearchExpanded || searchQuery.isNotEmpty()

    val mediaGridState = rememberLazyGridState()
    val mediaListState = rememberLazyListState()
    val foldersGridState = rememberLazyGridState()
    val foldersListState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()

    val isHeaderScrolled by remember(activeTab, viewMode, selectedFolderUri, folders.size) {
        derivedStateOf {
            when {
                folders.isEmpty() -> emptyScrollState.value > 12
                activeTab == LibraryTab.FOLDERS && selectedFolderUri == null -> {
                    if (viewMode == LibraryViewMode.GRID) {
                        foldersGridState.firstVisibleItemIndex > 0 || foldersGridState.firstVisibleItemScrollOffset > 12
                    } else {
                        foldersListState.firstVisibleItemIndex > 0 || foldersListState.firstVisibleItemScrollOffset > 12
                    }
                }
                viewMode == LibraryViewMode.GRID -> {
                    mediaGridState.firstVisibleItemIndex > 0 || mediaGridState.firstVisibleItemScrollOffset > 12
                }
                else -> {
                    mediaListState.firstVisibleItemIndex > 0 || mediaListState.firstVisibleItemScrollOffset > 12
                }
            }
        }
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val folderGroups = remember(folders, mediaItems) {
        LibraryLogic.buildFolderGroups(folders, mediaItems)
    }

    val selectedFolderDisplayName = remember(folders, folderGroups, selectedFolderUri) {
        if (selectedFolderUri == null) null
        else {
            folderGroups.firstOrNull { it.bucketKey == selectedFolderUri }?.displayName
                ?: folders.firstOrNull { it.treeUriString == selectedFolderUri }?.displayName
                ?: selectedFolderUri.removePrefix(LibraryLogic.SUBFOLDER_PREFIX)
                    .substringAfterLast('/')
                    .substringAfterLast(':')
                    .takeIf { it.isNotBlank() }
        }
    }

    // Back closes revealed search first, then exits folder drill-down
    BackHandler(enabled = isActivePage && searchVisible) {
        if (searchQuery.isNotEmpty()) onSearchQueryChange("")
        isSearchExpanded = false
    }
    BackHandler(enabled = isActivePage && !searchVisible && activeTab == LibraryTab.FOLDERS && selectedFolderDisplayName != null) {
        onSelectFolder(null)
    }

    val displayedItems = remember(mediaItems, activeTab, selectedFolderUri, searchQuery, qualityFilter, sortOrder) {
        LibraryLogic.filterAndSortForTab(
            items = mediaItems,
            tab = activeTab,
            selectedFolderUri = selectedFolderUri,
            query = searchQuery,
            qualityFilter = qualityFilter,
            sortOrder = sortOrder
        )
    }

    val filteredFolders = remember(folders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) folders
        else folders.filter { it.displayName.contains(q, ignoreCase = true) }
    }

    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomContentPadding = when {
        hasLeftSidebar && hasMiniPlayer -> 112.dp + navBarsBottom
        hasLeftSidebar -> 24.dp + navBarsBottom
        hasMiniPlayer -> 184.dp + navBarsBottom
        else -> 104.dp + navBarsBottom
    }

    val headerTopClearance by animateDpAsState(
        targetValue = if (searchVisible) 136.dp else 80.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "library_header_clearance"
    )

    val backdropState = rememberVesperBackdropState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("library_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .vesperBackdropSource(backdropState)
                .statusBarsPadding()
                .padding(top = headerTopClearance)
                .padding(horizontal = spacing.screenMargin)
        ) {
            // Background Activity #4: Non-blocking scan progress banner
            AnimatedVisibility(visible = isScanning, enter = fadeIn(), exit = fadeOut()) {
                LibraryScanProgressBanner(
                    progress = scanProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.sm)
                )
            }

            // Transient feedback banner (Add to playlist / Delete)
            AnimatedVisibility(visible = !statusMessage.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = colors.accentContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = spacing.sm)
                        .testTag("library_status_banner")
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

            // Segmented tabs: Videos | Audio | Folders
            LibraryTabBar(
                activeTab = activeTab,
                onSelectTab = onTabChange,
                modifier = Modifier.fillMaxWidth()
            )

            // Folder drill-down breadcrumb when browsing inside a folder
            if (activeTab == LibraryTab.FOLDERS && selectedFolderDisplayName != null) {
                Spacer(modifier = Modifier.height(spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSelectFolder(null) },
                        modifier = Modifier.testTag("library_folder_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.accent
                        )
                    }
                    Text(
                        text = selectedFolderDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quality / Duration filter chips on media views
            val showFilterChips = activeTab != LibraryTab.FOLDERS || selectedFolderDisplayName != null
            if (showFilterChips) {
                Spacer(modifier = Modifier.height(spacing.xs))
                val filterChips = if (activeTab == LibraryTab.AUDIO) {
                    listOf(
                        LibraryQualityFilter.ALL to stringResource(R.string.library_filter_all),
                        LibraryQualityFilter.LONG to stringResource(R.string.library_filter_long)
                    )
                } else {
                    listOf(
                        LibraryQualityFilter.ALL to stringResource(R.string.library_filter_all),
                        LibraryQualityFilter.ULTRA_HD to stringResource(R.string.library_filter_uhd),
                        LibraryQualityFilter.HD to stringResource(R.string.library_filter_hd),
                        LibraryQualityFilter.LONG to stringResource(R.string.library_filter_long)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("library_filter_chips_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    filterChips.forEach { (chip, label) ->
                        val selected = qualityFilter == chip
                        Surface(
                            onClick = { onQualityFilterChange(chip) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) colors.accent else colors.panel,
                            contentColor = if (selected) colors.onAccent else colors.textPrimary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { semanticsSelected = selected }
                                .testTag("library_chip_${chip.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))

            // Main content: Error / Empty Folders / Folders Browser / Media Grid or List
            when {
                !errorMessage.isNullOrBlank() -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val minCardHeight = (maxHeight - bottomContentPadding).coerceAtLeast(280.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = bottomContentPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            VesperEmptyStateCard(
                                illustration = VesperIllustrationKind.ERROR_PLAYBACK,
                                title = stringResource(R.string.error_title_unplayable),
                                body = errorMessage,
                                actionLabel = stringResource(R.string.action_try_again),
                                actionIcon = Icons.Rounded.Refresh,
                                actionTestTag = "library_error_retry_button",
                                onActionClick = onRescanClick,
                                fillFullHeight = true,
                                modifier = Modifier.heightIn(min = minCardHeight)
                            )
                        }
                    }
                }

                folders.isEmpty() -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val minCardHeight = (maxHeight - bottomContentPadding).coerceAtLeast(300.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(emptyScrollState)
                                .padding(bottom = bottomContentPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            VesperEmptyStateCard(
                                illustration = VesperIllustrationKind.EMPTY_LIBRARY,
                                title = stringResource(R.string.library_empty_title),
                                body = stringResource(R.string.library_empty_body),
                                actionLabel = stringResource(R.string.action_auto_scan_storage),
                                actionIcon = Icons.Rounded.Folder,
                                actionTestTag = "library_auto_scan_cta",
                                onActionClick = onAutoScanStorageClick,
                                secondaryActionLabel = stringResource(R.string.action_choose_folder),
                                secondaryActionIcon = Icons.Rounded.CreateNewFolder,
                                secondaryActionTestTag = "library_add_folder_cta",
                                onSecondaryActionClick = onAddFolderClick,
                                fillFullHeight = true,
                                modifier = Modifier.heightIn(min = minCardHeight)
                            )
                        }
                    }
                }

                activeTab == LibraryTab.FOLDERS && selectedFolderDisplayName == null -> {
                    LibraryFoldersBrowser(
                        folders = filteredFolders,
                        viewMode = viewMode,
                        gridState = foldersGridState,
                        listState = foldersListState,
                        bottomPadding = bottomContentPadding,
                        onOpenFolder = { onSelectFolder(it.treeUriString) },
                        onRemoveFolder = onRemoveFolderClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                displayedItems.isEmpty() -> {
                    val emptyTitle = when {
                        searchQuery.isNotBlank() -> stringResource(R.string.library_no_search_results)
                        activeTab == LibraryTab.AUDIO -> stringResource(R.string.library_empty_audio_title)
                        activeTab == LibraryTab.VIDEOS -> stringResource(R.string.library_empty_videos_title)
                        else -> stringResource(R.string.library_folder_no_media)
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val minCardHeight = (maxHeight - bottomContentPadding).coerceAtLeast(280.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = bottomContentPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            VesperEmptyStateCard(
                                illustration = VesperIllustrationKind.EMPTY_LIBRARY,
                                title = emptyTitle,
                                body = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.library_no_search_results)
                                } else {
                                    stringResource(R.string.library_folder_no_media)
                                },
                                actionLabel = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.action_clear_all)
                                } else {
                                    stringResource(R.string.library_add_folder)
                                },
                                actionIcon = if (searchQuery.isNotBlank()) Icons.Rounded.Close else Icons.Rounded.CreateNewFolder,
                                actionTestTag = "library_empty_secondary_cta",
                                onActionClick = {
                                    if (searchQuery.isNotBlank()) {
                                        onSearchQueryChange("")
                                        isSearchExpanded = false
                                    } else {
                                        onAddFolderClick()
                                    }
                                },
                                fillFullHeight = true,
                                modifier = Modifier.heightIn(min = minCardHeight)
                            )
                        }
                    }
                }

                viewMode == LibraryViewMode.GRID -> {
                    LazyVerticalGrid(
                        state = mediaGridState,
                        columns = GridCells.Adaptive(minSize = 168.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("library_media_grid"),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        contentPadding = PaddingValues(bottom = bottomContentPadding)
                    ) {
                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.uriString }
                        ) { index, item ->
                            VesperStaggeredReveal(
                                index = index,
                                modifier = Modifier.animateItem()
                            ) {
                                LibraryMediaGridCard(
                                    item = item,
                                    onClick = { onPlayLibraryItem(displayedItems, index) },
                                    onOpenContextMenu = { contextItem = item }
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = mediaListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("library_media_list"),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        contentPadding = PaddingValues(bottom = bottomContentPadding)
                    ) {
                        itemsIndexed(
                            items = displayedItems,
                            key = { _, item -> item.uriString }
                        ) { index, item ->
                            VesperStaggeredReveal(
                                index = index,
                                modifier = Modifier.animateItem()
                            ) {
                                LibraryMediaListRow(
                                    item = item,
                                    onClick = { onPlayLibraryItem(displayedItems, index) },
                                    onOpenContextMenu = { contextItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact top header (clean with sub-heading at top, floating blur pill when scrolled or searching)
        VesperFloatingGlassHeader(
            title = stringResource(R.string.library_title),
            subtitle = if (folders.isEmpty()) {
                stringResource(R.string.library_subtitle_empty)
            } else {
                stringResource(R.string.library_summary_format, mediaItems.size, folders.size)
            },
            isScrolled = isHeaderScrolled,
            backdropState = backdropState,
            isExpanded = searchVisible,
            headerTestTag = "library_floating_header",
            actions = {
                // Search icon-only trigger (reveals animated search field on click)
                VesperIconButtonWithTooltip(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_library),
                    tooltipText = stringResource(R.string.tooltip_search),
                    tint = if (searchVisible) colors.accent else colors.textPrimary,
                    onClick = {
                        if (searchVisible) {
                            if (searchQuery.isNotEmpty()) onSearchQueryChange("")
                            isSearchExpanded = false
                        } else {
                            isSearchExpanded = true
                        }
                    },
                    testTag = "library_search_toggle_button"
                )

                // Refresh / Rescan icon always positioned cleanly on the right of Library heading
                if (isScanning) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            trackColor = colors.panelElevated,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier
                                .size(20.dp)
                                .testTag("library_scanning_indicator")
                        )
                    }
                } else {
                    VesperIconButtonWithTooltip(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_rescan_library),
                        tooltipText = stringResource(R.string.tooltip_rescan),
                        onClick = {
                            if (folders.isNotEmpty()) onRescanClick() else onAutoScanStorageClick()
                        },
                        testTag = "library_rescan_button"
                    )
                }

                if (folders.isNotEmpty()) {
                    VesperIconButtonWithTooltip(
                        icon = if (viewMode == LibraryViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = stringResource(R.string.cd_toggle_view_mode),
                        tooltipText = stringResource(
                            if (viewMode == LibraryViewMode.GRID) R.string.tooltip_list_view
                            else R.string.tooltip_grid_view
                        ),
                        onClick = onToggleViewMode,
                        testTag = "library_view_toggle_button"
                    )

                    VesperIconButtonWithTooltip(
                        icon = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.cd_sort_library),
                        tooltipText = stringResource(R.string.tooltip_sort),
                        tint = if (sortOrder != LibrarySortOrder.NAME_ASC) colors.accent else colors.textPrimary,
                        onClick = { showSortSheet = true },
                        testTag = "library_sort_button"
                    )

                    VesperIconButtonWithTooltip(
                        icon = Icons.Rounded.FolderCopy,
                        contentDescription = stringResource(R.string.cd_manage_folders),
                        tooltipText = stringResource(R.string.tooltip_folders),
                        onClick = { showFoldersSheet = true },
                        testTag = "library_folders_button"
                    )
                }
            },
            expandedContent = {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.library_search_placeholder),
                            color = colors.textMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (searchQuery.isNotEmpty()) {
                                    onSearchQueryChange("")
                                } else {
                                    isSearchExpanded = false
                                }
                            },
                            modifier = Modifier.testTag("library_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(
                                    if (searchQuery.isNotEmpty()) R.string.cd_clear_search else R.string.cd_close_search
                                ),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.panelElevated,
                        unfocusedContainerColor = colors.panelElevated,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .testTag("library_search_input")
                )
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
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

    if (showFoldersSheet) {
        LibraryFoldersSheet(
            folders = folders,
            onAddFolder = {
                showFoldersSheet = false
                onAddFolderClick()
            },
            onRemoveFolder = onRemoveFolderClick,
            onDismiss = { showFoldersSheet = false }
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
            onAddToPlaylist = {
                contextItem = null
                onAddToPlaylist(item)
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
private fun LibraryTabBar(
    activeTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val tabs = listOf(
        LibraryTab.VIDEOS to stringResource(R.string.library_tab_videos),
        LibraryTab.AUDIO to stringResource(R.string.library_tab_audio),
        LibraryTab.FOLDERS to stringResource(R.string.library_tab_folders)
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.panel)
            .padding(4.dp)
            .testTag("library_tab_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (tab, label) ->
            val selected = activeTab == tab
            Surface(
                onClick = { onSelectTab(tab) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) colors.accent else Color.Transparent,
                contentColor = if (selected) colors.onAccent else colors.textSecondary,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { semanticsSelected = selected }
                    .testTag("library_tab_${tab.name.lowercase()}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryScanProgressBanner(
    progress: LibraryScanProgress?,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.testTag("library_scan_progress_banner")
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = colors.accent,
                    trackColor = colors.panelElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

@Composable
private fun LibraryFoldersBrowser(
    folders: List<LibraryFolderEntity>,
    viewMode: LibraryViewMode,
    gridState: LazyGridState,
    listState: LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenFolder: (LibraryFolderEntity) -> Unit,
    onRemoveFolder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    if (viewMode == LibraryViewMode.GRID) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 180.dp),
            modifier = modifier.testTag("library_folders_grid"),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            itemsIndexed(folders, key = { _, f -> f.treeUriString }) { _, folder ->
                Surface(
                    onClick = { onOpenFolder(folder) },
                    color = colors.panel,
                    shape = RoundedCornerShape(spacing.cardRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_folder_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(spacing.itemRadius))
                                    .background(colors.accentContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            IconButton(onClick = { onRemoveFolder(folder.treeUriString) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_remove_item),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = folder.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.playlist_count_format, folder.itemCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.testTag("library_folders_list"),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            items(folders, key = { it.treeUriString }) { folder ->
                Surface(
                    onClick = { onOpenFolder(folder) },
                    color = colors.panel,
                    shape = RoundedCornerShape(spacing.itemRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_folder_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = spacing.md, end = spacing.xs, top = spacing.sm, bottom = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.playlist_count_format, folder.itemCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onRemoveFolder(folder.treeUriString) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_remove_item),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryMediaGridCard(
    item: LibraryMediaEntity,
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

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
    }

    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(spacing.cardRadius),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.cardRadius))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onOpenContextMenu
            )
            .testTag("library_media_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.panelElevated),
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
                } else {
                    Icon(
                        imageVector = if (isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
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
                            .background(Color(0xB80A0A0D), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                }

                // Accessible 48.dp touch target for context actions (desktop / quick tap)
                IconButton(
                    onClick = onOpenContextMenu,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("library_item_more_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x990A0A0D)),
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

                if (item.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .background(Color(0xC40A0A0D), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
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
                    .padding(horizontal = spacing.sm, vertical = spacing.sm)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitleParts = listOfNotNull(
                    if (isAudio) stringResource(R.string.library_filter_audio) else stringResource(R.string.library_filter_video),
                    sizeLabel.takeIf { it.isNotBlank() }
                )
                Text(
                    text = subtitleParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryMediaListRow(
    item: LibraryMediaEntity,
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

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
    }

    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(spacing.itemRadius),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onOpenContextMenu
            )
            .testTag("library_media_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.sm, end = spacing.xs, top = spacing.sm, bottom = spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.panelElevated),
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
                } else {
                    Icon(
                        imageVector = if (isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (item.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(Color(0xC40A0A0D), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatTimecode(item.durationMs),
                            style = VesperTheme.timecodeStyle,
                            color = Color(0xFFF5F4F0)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val metaParts = listOfNotNull(
                    resolutionBadge,
                    sizeLabel.takeIf { it.isNotBlank() },
                    if (isAudio) stringResource(R.string.library_filter_audio) else null
                )
                Text(
                    text = metaParts.joinToString(" • ").ifBlank {
                        stringResource(if (isAudio) R.string.library_filter_audio else R.string.library_filter_video)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onOpenContextMenu,
                modifier = Modifier.testTag("library_item_more_button")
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
}
