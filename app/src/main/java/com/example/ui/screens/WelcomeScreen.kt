package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Artist
import com.example.data.FavoriteMediaEntity
import com.example.data.HomeSectionId
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryFolderGroup
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibraryQualityFilter
import com.example.data.LibraryRepository
import com.example.data.LibraryScanProgress
import com.example.data.LibrarySortOrder
import com.example.data.LibraryViewMode
import com.example.data.RecentMediaEntity
import com.example.data.Track
import com.example.playback.MediaKind
import com.example.playback.formatTimecode
import com.example.ui.components.CustomizeHomeButton
import com.example.ui.components.CustomizeHomeSectionsDialog
import com.example.ui.components.HomeFavoriteArtistsSection
import com.example.ui.components.HomeMadeForYouSection
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.components.VesperEmptyStateCard
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.components.VesperIllustrationKind
import com.example.ui.components.VesperLogoMark
import com.example.ui.components.VesperSectionReveal
import com.example.ui.components.VesperStaggeredReveal
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Screen 2 — Home: Ultra-clean, transparent-card media hub:
 * - Preserves scroll position & thumbnails when opening/exiting folders (overlay pattern = ZERO repaint!)
 * - Hierarchical top-level Folders (e.g. WhatsApp Business -> nested subfolders inside)
 * - Clean All / Videos / Audio media-type filter pills
 * - Loved / Favorites smart collection card
 * - Continue Watching carousel & Recently Played grid with transparent cards & mini vinyl art
 */
@Composable
fun WelcomeScreen(
    isDragHovering: Boolean,
    recentMedia: List<RecentMediaEntity>,
    folders: List<LibraryFolderEntity>,
    libraryMedia: List<LibraryMediaEntity>,
    isScanningLibrary: Boolean,
    themeMode: ThemeMode,
    onOpenFilesClick: () -> Unit,
    onAutoScanStorageClick: () -> Unit = {},
    onRescanFoldersClick: () -> Unit,
    onOpenFolderClick: (String) -> Unit,
    onOpenRecentClick: (RecentMediaEntity) -> Unit,
    onRemoveRecentClick: (String) -> Unit,
    onClearRecentsClick: () -> Unit,
    onCycleThemeClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedFolderUri: String? = null,
    viewMode: LibraryViewMode = LibraryViewMode.GRID,
    searchQuery: String = "",
    qualityFilter: LibraryQualityFilter = LibraryQualityFilter.ALL,
    sortOrder: LibrarySortOrder = LibrarySortOrder.NAME_ASC,
    scanProgress: LibraryScanProgress? = null,
    onSelectFolder: (String?) -> Unit = {},
    onNavigateFolderUp: () -> Unit = { onSelectFolder(null) },
    onToggleViewMode: () -> Unit = {},
    onSelectViewMode: ((LibraryViewMode) -> Unit)? = null,
    onSearchQueryChange: (String) -> Unit = {},
    onQualityFilterChange: (LibraryQualityFilter) -> Unit = {},
    onSortOrderChange: (LibrarySortOrder) -> Unit = {},
    onPlayLibraryItem: (items: List<LibraryMediaEntity>, index: Int) -> Unit = { _, _ -> },
    onPlayNextItem: (LibraryMediaEntity) -> Unit = {},
    onAddToPlaylist: (LibraryMediaEntity) -> Unit = {},
    onDeleteMediaItem: (LibraryMediaEntity, Boolean) -> Unit = { _, _ -> },
    thumbnailPathsByUri: Map<String, String> = emptyMap(),
    statusMessage: String? = null,
    onDismissStatus: () -> Unit = {},
    hasLeftSidebar: Boolean = false,
    hasMiniPlayer: Boolean = false,
    isActivePage: Boolean = true,
    homeMediaFilter: LibraryMediaFilter = LibraryMediaFilter.ALL,
    onHomeMediaFilterChange: (LibraryMediaFilter) -> Unit = {},
    favorites: List<FavoriteMediaEntity> = emptyList(),
    favoriteUris: Set<String> = emptySet(),
    onToggleFavoriteItem: (LibraryMediaEntity) -> Unit = {},
    onPlayFavoritesClick: () -> Unit = {},
    onShuffleMusicClick: () -> Unit = {},
    isLibraryLoaded: Boolean = true,
    onOpenSettingsClick: (() -> Unit)? = null,
    musicTracks: List<Track> = emptyList(),
    musicArtists: List<Artist> = emptyList(),
    homeSectionOrder: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER,
    onPlayMusicTracks: (List<Track>, Int, Boolean) -> Unit = { _, _, _ -> },
    onOpenArtist: (String) -> Unit = {},
    onUpdateHomeSectionOrder: ((List<HomeSectionId>) -> Unit)? = null
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors
    var showCustomizeHomeDialog by rememberSaveable { mutableStateOf(false) }

    // Global Home Search across all folders, videos, and audio tracks
    var isGlobalSearchOpen by rememberSaveable { mutableStateOf(false) }
    var globalSearchQuery by rememberSaveable { mutableStateOf("") }
    val globalSearchFocusRequester = remember { FocusRequester() }
    val showGlobalSearch = isGlobalSearchOpen || globalSearchQuery.isNotEmpty()

    LaunchedEffect(isGlobalSearchOpen) {
        if (isGlobalSearchOpen) {
            runCatching { globalSearchFocusRequester.requestFocus() }
        }
    }

    val globalSearchResults = remember(libraryMedia, globalSearchQuery) {
        val q = globalSearchQuery.trim()
        if (q.isEmpty()) emptyList()
        else libraryMedia
            .filter { it.title.contains(q, ignoreCase = true) }
            .sortedByDescending { it.dateModifiedMs }
            .take(30)
    }

    // Build hierarchical top-level folders (e.g. WhatsApp Business collapses its child subfolders neatly)
    val rootTreeLevel = remember(folders, libraryMedia, homeMediaFilter) {
        LibraryLogic.buildFolderTreeLevel(
            folders = folders,
            mediaItems = libraryMedia,
            parentBucketKey = null,
            mediaFilter = homeMediaFilter
        )
    }
    val folderGroups = rootTreeLevel.subfolders

    val selectedFolderDisplayName = remember(folders, libraryMedia, selectedFolderUri, homeMediaFilter) {
        when (selectedFolderUri) {
            null -> null
            LibraryLogic.FAVORITES_BUCKET_KEY -> "Loved"
            else -> LibraryLogic.treeBucketDisplayName(selectedFolderUri)
        }
    }

    val themeIcon = when (themeMode) {
        ThemeMode.DARK -> Icons.Rounded.DarkMode
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    }
    val themeTooltip = when (themeMode) {
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    }
    val homeViewModeIcon = when (viewMode) {
        LibraryViewMode.GRID -> Icons.AutoMirrored.Rounded.ViewList
        LibraryViewMode.LIST -> Icons.Rounded.ViewAgenda
        LibraryViewMode.TILES -> Icons.Rounded.GridView
    }
    val homeViewModeDescription = when (viewMode) {
        LibraryViewMode.GRID -> stringResource(R.string.tooltip_list_view)
        LibraryViewMode.LIST -> stringResource(R.string.tooltip_tiles_view)
        LibraryViewMode.TILES -> stringResource(R.string.tooltip_grid_view)
    }

    // Unified Continue Watching / Jump Back In shelf (replaces duplicate bottom Recently Played!)
    val continueWatchingItems = remember(recentMedia) {
        recentMedia.filter { !it.isMissing }
    }

    // Recently Added shelf: newest discovered videos & songs sorted by dateModifiedMs descending
    val recentlyAddedItems = remember(libraryMedia, homeMediaFilter) {
        libraryMedia
            .filter { item ->
                when (homeMediaFilter) {
                    LibraryMediaFilter.ALL -> true
                    LibraryMediaFilter.VIDEO -> item.mediaKind == MediaKind.VIDEO.name
                    LibraryMediaFilter.AUDIO -> item.mediaKind == MediaKind.AUDIO.name
                }
            }
            .sortedByDescending { it.dateModifiedMs }
            .take(10)
    }

    val audioItemCount = remember(libraryMedia) {
        libraryMedia.count { it.mediaKind == MediaKind.AUDIO.name }
    }

    // Keep homeScrollState mounted permanently so navigating into a folder and back NEVER resets scroll or repaints!
    val homeScrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val isHeaderScrolled by remember {
        derivedStateOf { homeScrollState.value > 12 }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .testTag("home_screen")
        ) {
            val isWideViewport = maxWidth >= 680.dp
            val gridColumns = when {
                maxWidth >= 960.dp -> 4
                maxWidth >= 640.dp -> 3
                else -> 2
            }
            val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomSpacerHeight = when {
                hasLeftSidebar && hasMiniPlayer -> 112.dp + navBarsBottom
                hasLeftSidebar -> spacing.lg + navBarsBottom
                hasMiniPlayer -> 184.dp + navBarsBottom
                else -> 104.dp + navBarsBottom
            }
            val isSoleFoldersEmpty = isLibraryLoaded &&
                continueWatchingItems.isEmpty() &&
                folderGroups.isEmpty() &&
                libraryMedia.isEmpty() &&
                favorites.isEmpty()
            val statusBannerReserve = if (!statusMessage.isNullOrBlank()) 76.dp else 0.dp
            val emptyCardMinHeight = (
                maxHeight - statusBarsTop - 80.dp - (spacing.sectionSpacing * 2) - 40.dp - bottomSpacerHeight - statusBannerReserve
            ).coerceAtLeast(300.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .vesperBackdropSource(backdropState)
                    .verticalScroll(homeScrollState)
                    .padding(horizontal = if (isWideViewport) spacing.screenMarginWide else spacing.screenMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
            ) {
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(if (showGlobalSearch) 138.dp else 80.dp)
                )

                // Optional status banner
                VesperSectionReveal(
                    visible = !statusMessage.isNullOrBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1080.dp)
                ) {
                    Surface(
                        color = colors.panel.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(spacing.cardRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, colors.divider.copy(alpha = 0.25f), RoundedCornerShape(spacing.cardRadius))
                            .testTag("home_status_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = spacing.md, end = spacing.xs, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissStatus,
                                modifier = Modifier.testTag("home_dismiss_status_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_dismiss_card),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Global Search Results View (when user types a query in Home header)
                if (globalSearchQuery.isNotBlank()) {
                    HomeGlobalSearchResultsSection(
                        results = globalSearchResults,
                        onPlayItem = { idx -> onPlayLibraryItem(globalSearchResults, idx) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                    )
                } else {
                    val orderedSections = remember(homeSectionOrder) {
                        if (homeSectionOrder.isEmpty()) HomeSectionId.DEFAULT_ORDER else homeSectionOrder
                    }
                    orderedSections.forEach { sectionId ->
                        when (sectionId) {
                            HomeSectionId.CONTINUE_WATCHING -> {
                                if (continueWatchingItems.isNotEmpty()) {
                                    ContinueWatchingSection(
                                        items = continueWatchingItems,
                                        thumbnailPathsByUri = thumbnailPathsByUri,
                                        onOpenItem = onOpenRecentClick,
                                        onRemoveItem = onRemoveRecentClick,
                                        onClearAll = onClearRecentsClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }

                            HomeSectionId.MADE_FOR_YOU -> {
                                if (musicTracks.isNotEmpty() && homeMediaFilter != LibraryMediaFilter.VIDEO) {
                                    HomeMadeForYouSection(
                                        tracks = musicTracks,
                                        onPlayTracks = onPlayMusicTracks,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }

                            HomeSectionId.FAVORITE_ARTISTS -> {
                                if (musicArtists.isNotEmpty() && homeMediaFilter != LibraryMediaFilter.VIDEO) {
                                    HomeFavoriteArtistsSection(
                                        artists = musicArtists,
                                        onOpenArtist = onOpenArtist,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }

                            HomeSectionId.LOVED_AND_QUICK_HUB -> {
                                if (audioItemCount > 0 || favorites.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp),
                                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                                    ) {
                                        if (favorites.isNotEmpty()) {
                                            LovedCollectionCard(
                                                favoriteCount = favorites.size,
                                                onOpenCollection = { onOpenFolderClick(LibraryLogic.FAVORITES_BUCKET_KEY) },
                                                onPlayAll = onPlayFavoritesClick,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (audioItemCount > 0) {
                                            HomeQuickHubRow(
                                                audioCount = audioItemCount,
                                                onShuffleMusic = onShuffleMusicClick,
                                                onOpenAnyFile = onOpenFilesClick,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            HomeSectionId.FOLDERS -> {
                                if (isLibraryLoaded || folderGroups.isNotEmpty()) {
                                    HomeFoldersSection(
                                        folderGroups = folderGroups,
                                        hasAnyMedia = libraryMedia.isNotEmpty(),
                                        homeMediaFilter = homeMediaFilter,
                                        onHomeMediaFilterChange = onHomeMediaFilterChange,
                                        viewMode = viewMode,
                                        columns = gridColumns,
                                        isScanning = isScanningLibrary,
                                        onOpenFolder = onOpenFolderClick,
                                        onAutoScanStorageClick = onAutoScanStorageClick,
                                        onRescanClick = onRescanFoldersClick,
                                        emptyCardMinHeight = if (isSoleFoldersEmpty) emptyCardMinHeight else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }

                            HomeSectionId.RECENTLY_ADDED -> {
                                if (recentlyAddedItems.isNotEmpty()) {
                                    RecentlyAddedSection(
                                        items = recentlyAddedItems,
                                        onPlayItem = { idx -> onPlayLibraryItem(recentlyAddedItems, idx) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (onUpdateHomeSectionOrder != null && (libraryMedia.isNotEmpty() || musicTracks.isNotEmpty())) {
                        CustomizeHomeButton(
                            onClick = { showCustomizeHomeDialog = true },
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(bottomSpacerHeight))
            }

            if (showCustomizeHomeDialog && onUpdateHomeSectionOrder != null) {
                CustomizeHomeSectionsDialog(
                    currentOrder = homeSectionOrder,
                    onDismiss = { showCustomizeHomeDialog = false },
                    onSaveOrder = onUpdateHomeSectionOrder
                )
            }

            // Floating transparent top header — icon-only brand mark on the left
            VesperFloatingGlassHeader(
                title = "",
                subtitle = null,
                isScrolled = isHeaderScrolled,
                backdropState = backdropState,
                isExpanded = showGlobalSearch,
                leading = {
                    VesperLogoMark(size = if (isHeaderScrolled) 28.dp else 32.dp)
                },
                actions = {
                    if (libraryMedia.isNotEmpty()) {
                        VesperIconButtonWithTooltip(
                            icon = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_library),
                            tooltipText = stringResource(R.string.tooltip_search),
                            tint = if (showGlobalSearch) colors.accent else colors.textPrimary,
                            onClick = {
                                if (showGlobalSearch) {
                                    globalSearchQuery = ""
                                    isGlobalSearchOpen = false
                                } else {
                                    isGlobalSearchOpen = true
                                }
                            },
                            testTag = "home_search_toggle_button"
                        )
                    }
                    IconButton(
                        onClick = onToggleViewMode,
                        modifier = Modifier.testTag("home_view_toggle_button")
                    ) {
                        Icon(
                            imageVector = homeViewModeIcon,
                            contentDescription = homeViewModeDescription,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    VesperIconButtonWithTooltip(
                        icon = themeIcon,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tooltipText = themeTooltip,
                        tint = colors.accent,
                        onClick = onCycleThemeClick,
                        testTag = "theme_mode_toggle_button"
                    )
                    if (onOpenSettingsClick != null) {
                        IconButton(
                            onClick = onOpenSettingsClick,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_open_settings),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                },
                expandedContent = {
                    TextField(
                        value = globalSearchQuery,
                        onValueChange = { globalSearchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.home_global_search_placeholder),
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
                                    if (globalSearchQuery.isNotEmpty()) {
                                        globalSearchQuery = ""
                                    } else {
                                        isGlobalSearchOpen = false
                                    }
                                },
                                modifier = Modifier.testTag("home_clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(
                                        if (globalSearchQuery.isNotEmpty()) R.string.cd_clear_search else R.string.cd_close_search
                                    ),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.panel.copy(alpha = 0.85f),
                            unfocusedContainerColor = colors.panel.copy(alpha = 0.72f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(globalSearchFocusRequester)
                            .testTag("home_global_search_input")
                    )
                },
                headerTestTag = "home_floating_header",
                modifier = Modifier.align(Alignment.TopCenter)
            )

            AnimatedVisibility(
                visible = isDragHovering,
                enter = fadeIn(tween(VesperMotion.FastDurationMs)),
                exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = colors.accentContainer,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.drop_zone_active),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onAccentContainer,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp)
                        )
                    }
                }
            }
        }

        // Render Folder Detail as an overlay sibling above Home so Home NEVER disposes or repaints!
        if (selectedFolderUri != null && selectedFolderDisplayName != null) {
            HomeFolderDetailView(
                selectedFolderUri = selectedFolderUri,
                folderDisplayName = selectedFolderDisplayName,
                folders = folders,
                mediaItems = libraryMedia,
                viewMode = viewMode,
                searchQuery = searchQuery,
                qualityFilter = qualityFilter,
                sortOrder = sortOrder,
                isScanning = isScanningLibrary,
                scanProgress = scanProgress,
                statusMessage = statusMessage,
                onBack = onNavigateFolderUp,
                onOpenSubfolder = onOpenFolderClick,
                onToggleViewMode = onToggleViewMode,
                onSelectViewMode = onSelectViewMode,
                onSearchQueryChange = onSearchQueryChange,
                onQualityFilterChange = onQualityFilterChange,
                onSortOrderChange = onSortOrderChange,
                onRescanClick = onRescanFoldersClick,
                onPlayLibraryItem = onPlayLibraryItem,
                onPlayNextItem = onPlayNextItem,
                onAddToPlaylist = onAddToPlaylist,
                onDeleteMediaItem = onDeleteMediaItem,
                onDismissStatus = onDismissStatus,
                hasLeftSidebar = hasLeftSidebar,
                hasMiniPlayer = hasMiniPlayer,
                isActivePage = isActivePage,
                homeMediaFilter = homeMediaFilter,
                favoriteUris = favoriteUris,
                onToggleFavoriteItem = onToggleFavoriteItem,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LovedCollectionCard(
    favoriteCount: Int,
    onOpenCollection: () -> Unit,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFE5486A).copy(alpha = 0.16f),
                        colors.accent.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
            .border(0.75.dp, Color(0xFFE5486A).copy(alpha = 0.28f), shape)
            .clickable(role = Role.Button, onClick = onOpenCollection)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
            .testTag("home_loved_collection_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFE5486A).copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFE5486A),
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.loved_collection_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.home_folder_item_count_format, favoriteCount),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onPlayAll,
            modifier = Modifier.testTag("home_loved_play_all_button")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE5486A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeFoldersSection(
    folderGroups: List<LibraryFolderGroup>,
    hasAnyMedia: Boolean,
    homeMediaFilter: LibraryMediaFilter,
    onHomeMediaFilterChange: (LibraryMediaFilter) -> Unit,
    viewMode: LibraryViewMode,
    columns: Int,
    isScanning: Boolean,
    onOpenFolder: (String) -> Unit,
    onAutoScanStorageClick: () -> Unit,
    onRescanClick: () -> Unit,
    emptyCardMinHeight: Dp? = null,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("home_folders_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.home_folders_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isScanning) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            trackColor = colors.panelElevated,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (hasAnyMedia) {
                    VesperIconButtonWithTooltip(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_rescan_library),
                        tooltipText = stringResource(R.string.tooltip_rescan),
                        onClick = onRescanClick,
                        testTag = "home_rescan_folders_button"
                    )
                }
            }
        }

        // Sleek All / Videos / Audio media-type filter concentric pills
        if (hasAnyMedia) {
            val filterOptions = listOf(
                LibraryMediaFilter.ALL to stringResource(R.string.library_filter_all),
                LibraryMediaFilter.VIDEO to stringResource(R.string.library_filter_videos_only),
                LibraryMediaFilter.AUDIO to stringResource(R.string.library_filter_audio_only)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("home_media_filter_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterOptions.forEach { (filter, label) ->
                    com.example.ui.components.VesperFilterPill(
                        label = label,
                        selected = homeMediaFilter == filter,
                        onClick = { onHomeMediaFilterChange(filter) },
                        testTag = "home_filter_${filter.name.lowercase()}"
                    )
                }
            }
        }

        if (folderGroups.isEmpty() && !hasAnyMedia) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(spacing.panelRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (emptyCardMinHeight != null) Modifier.heightIn(min = emptyCardMinHeight) else Modifier)
                    .testTag("home_folders_empty_card")
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .padding(
                                horizontal = spacing.lg,
                                vertical = if (emptyCardMinHeight != null) spacing.xl else spacing.md
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(spacing.cardRadius))
                                .background(colors.accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.home_folders_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Button(
                            onClick = onAutoScanStorageClick,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("home_auto_scan_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_auto_scan_storage),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        } else if (folderGroups.isEmpty()) {
            Text(
                text = stringResource(R.string.home_filter_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = spacing.lg)
            )
        } else {
            when (viewMode) {
                LibraryViewMode.LIST -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_folders_list")
                    ) {
                        folderGroups.forEach { group ->
                            HomeFolderListRow(
                                group = group,
                                onClick = { onOpenFolder(group.bucketKey) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                LibraryViewMode.TILES -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_folders_tiles")
                    ) {
                        folderGroups.forEach { group ->
                            HomeFolderCard(
                                group = group,
                                onClick = { onOpenFolder(group.bucketKey) },
                                aspectRatio = 16f / 9f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                LibraryViewMode.GRID -> {
                    val rows = remember(folderGroups, columns) {
                        folderGroups.chunked(columns.coerceAtLeast(1))
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_folders_grid")
                    ) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                rowItems.forEach { group ->
                                    HomeFolderCard(
                                        group = group,
                                        onClick = { onOpenFolder(group.bucketKey) },
                                        aspectRatio = 16f / 10f,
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
    }
}

@Composable
private fun HomeFolderListRow(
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
    val coverBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = group.coverThumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(group.coverThumbnailPath)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(6.dp)
            .heightIn(min = 52.dp)
            .testTag("home_folder_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 48.dp)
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
                    tint = colors.accent.copy(alpha = 0.85f),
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
            val subtitleText = buildString {
                if (group.subfolderCount > 0) {
                    append(stringResource(R.string.home_subfolder_count_format, group.subfolderCount))
                    append(" • ")
                }
                append(stringResource(R.string.home_folder_item_count_format, group.itemCount))
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Redesigned transparent-background Home Folder Card:
 * Clean borderless outer layout with crisp rounded thumbnail, hairline glass edge,
 * mini vinyl preview for audio-only folders, and subfolder + item count badges.
 */
@Composable
private fun HomeFolderCard(
    group: LibraryFolderGroup,
    onClick: () -> Unit,
    aspectRatio: Float = 16f / 10f,
    modifier: Modifier = Modifier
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

    Column(
        modifier = modifier
            .clip(thumbShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("home_folder_card")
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
                // Bottom legibility gradient scrim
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
                    modifier = Modifier.size(56.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(36.dp)
                )
            }

            // Subfolder badge top-left when folder holds nested subfolders (e.g. WhatsApp Business)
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

            // Item count pill bottom-end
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
                .padding(horizontal = 4.dp, vertical = 7.dp)
        ) {
            Text(
                text = group.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitleText = buildString {
                if (group.videoCount > 0 && group.audioCount > 0) {
                    append("${group.videoCount} video • ${group.audioCount} audio")
                } else if (!group.parentLabel.isNullOrBlank()) {
                    append(group.parentLabel)
                } else if (group.videoCount > 0) {
                    append(stringResource(R.string.library_filter_videos_only))
                } else if (group.audioCount > 0) {
                    append(stringResource(R.string.library_filter_audio_only))
                }
            }
            if (subtitleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<RecentMediaEntity>,
    thumbnailPathsByUri: Map<String, String>,
    onOpenItem: (RecentMediaEntity) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("continue_watching_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.continue_watching_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            TextButton(
                onClick = onClearAll,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_recents_button")
            ) {
                Text(
                    text = stringResource(R.string.action_clear_all),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            contentPadding = PaddingValues(end = spacing.sm)
        ) {
            items(items = items, key = { "cw_${it.uriString}" }) { item ->
                ContinueWatchingCard(
                    item = item,
                    thumbnailPath = thumbnailPathsByUri[item.uriString],
                    onClick = { onOpenItem(item) },
                    onRemove = { onRemoveItem(item.uriString) }
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: RecentMediaEntity,
    thumbnailPath: String?,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = VesperTheme.colors
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val thumbShape = RoundedCornerShape(16.dp)
    val progress = if (item.durationMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (item.durationMs - item.lastPositionMs).coerceAtLeast(0L)

    val initialThumb = remember(thumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(thumbnailPath)
    }
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(thumbnailPath)
    }

    Column(
        modifier = Modifier
            .width(236.dp)
            .clip(thumbShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("continue_watching_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.panel.copy(alpha = 0.55f))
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
                    modifier = Modifier.size(34.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xA60A0A0D)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFFF5F4F0),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0x990A0A0D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_remove_item),
                        tint = Color(0xFFF5F4F0),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            val badgeText = when {
                item.lastPositionMs > 1_000L && remainingMs > 0L -> stringResource(R.string.time_left_format, formatTimecode(remainingMs))
                item.durationMs > 0L -> formatTimecode(item.durationMs)
                else -> formatTimecode(item.lastPositionMs)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(Color(0xC40A0A0D), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = VesperTheme.timecodeStyle,
                    color = Color(0xFFF5F4F0)
                )
            }

            if (item.lastPositionMs > 1_000L && item.durationMs > 0L) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = colors.accent,
                    trackColor = Color(0x55FFFFFF),
                    drawStopIndicator = {},
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = if (item.lastPositionMs > 1_000L) {
                    stringResource(R.string.resume_from_format, formatTimecode(item.lastPositionMs))
                } else if (isAudio) {
                    stringResource(R.string.library_filter_audio)
                } else {
                    stringResource(R.string.library_filter_video)
                },
                style = VesperTheme.timecodeStyle,
                color = colors.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeQuickHubRow(
    audioCount: Int,
    onShuffleMusic: () -> Unit,
    onOpenAnyFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onShuffleMusic,
            shape = RoundedCornerShape(999.dp),
            color = colors.accentContainer.copy(alpha = 0.72f),
            contentColor = colors.onAccentContainer,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .border(0.7.dp, colors.accent.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                .testTag("home_shuffle_music_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.home_shuffle_music)} ($audioCount)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = onOpenAnyFile,
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            contentColor = colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .border(0.7.dp, colors.divider.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                .testTag("home_open_any_file_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_open_file),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RecentlyAddedSection(
    items: List<LibraryMediaEntity>,
    onPlayItem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("home_recently_added_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.home_recently_added_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            contentPadding = PaddingValues(end = spacing.sm)
        ) {
            items(count = items.size, key = { idx -> "recent_add_${items[idx].uriString}" }) { idx ->
                val item = items[idx]
                val isAudio = item.mediaKind == MediaKind.AUDIO.name
                val thumbShape = RoundedCornerShape(16.dp)
                val initialThumb = remember(item.thumbnailPath) {
                    LibraryRepository.getCachedThumbnailSync(item.thumbnailPath)
                }
                val bmp by produceState<Bitmap?>(initialValue = initialThumb, key1 = item.thumbnailPath) {
                    value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
                }

                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .clip(thumbShape)
                        .clickable(role = Role.Button) { onPlayItem(idx) }
                        .testTag("recently_added_card")
                ) {
                    // Exact identical 16:10 thumbnail height for BOTH audio and video cards!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(thumbShape)
                            .background(colors.panel.copy(alpha = 0.55f))
                            .border(0.6.dp, colors.divider.copy(alpha = 0.28f), thumbShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val art = bmp
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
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
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        if (item.durationMs > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .background(Color(0xC40A0A0D), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = stringResource(
                                if (isAudio) R.string.library_filter_audio else R.string.library_filter_video
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeGlobalSearchResultsSection(
    results: List<LibraryMediaEntity>,
    onPlayItem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Column(
        modifier = modifier.testTag("home_global_search_results"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.home_global_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            results.forEachIndexed { idx, item ->
                val isAudio = item.mediaKind == MediaKind.AUDIO.name
                val initialThumb = remember(item.thumbnailPath) {
                    LibraryRepository.getCachedThumbnailSync(item.thumbnailPath)
                }
                val bmp by produceState<Bitmap?>(initialValue = initialThumb, key1 = item.thumbnailPath) {
                    value = LibraryRepository.loadThumbnailBitmap(item.thumbnailPath)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.6.dp, colors.divider.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onPlayItem(idx) }
                        .padding(8.dp)
                        .testTag("home_global_search_result_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 52.dp, height = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.panel.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        val art = bmp
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (isAudio) {
                            MiniVinylDiscThumb(
                                isPlaying = false,
                                accentColor = colors.accent,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            append(if (isAudio) stringResource(R.string.library_filter_audio) else stringResource(R.string.library_filter_video))
                            if (item.durationMs > 0L) append(" • ${formatTimecode(item.durationMs)}")
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
