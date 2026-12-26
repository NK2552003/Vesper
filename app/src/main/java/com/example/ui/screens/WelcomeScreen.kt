package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.CustomizeHomeSectionsDialog
import com.example.ui.components.HomeFavoriteArtistsSection
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.components.VesperBottomFloatingBar
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperBottomSheetSectionLabel
import com.example.ui.components.VesperFloatingCircleButton
import com.example.ui.components.VesperLogoMark
import com.example.ui.components.VesperSectionReveal
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.components.vesperMediaCardShape
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Screen 2 — Redesigned Apple-style, Bottom-First Home:
 * - Non-tappable top title bar with brand emblem (zero top controls)
 * - Uncluttered, non-duplicated content sections: Continue Watching, Favorite Artists, and Folders
 *   (Made For You belongs in Browse; Favorites & Recently Added belong in Library; Search is in Browse;
 *    Theme belongs in Settings; Settings lives once in the floating bottom dock)
 * - Sharp bottom corners on all media cards with non-clipping titles/subtitles (artwork corners untouched)
 * - Floating bottom-right Options button opening a bottom ModalBottomSheet for Filter, Layout, Open Files,
 *   Shuffle All Music, Rescan, Clear Continue Watching, and Customize Section Order
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var showCustomizeHomeSheet by rememberSaveable { mutableStateOf(false) }
    var showHomeOptionsSheet by rememberSaveable { mutableStateOf(false) }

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

    val continueWatchingItems = remember(recentMedia) {
        recentMedia.filter { !it.isMissing }
    }

    val audioItemCount = remember(libraryMedia) {
        libraryMedia.count { it.mediaKind == MediaKind.AUDIO.name }
    }

    val homeScrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val floatingChromeVisible by rememberFloatingChromeVisible(homeScrollState)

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
            val shellBottomOffset = vesperShellBottomOffset(hasLeftSidebar, hasMiniPlayer)
            // Reserve clearance for dock + mini player + Home's floating bottom options orb
            val bottomSpacerHeight = shellBottomOffset + navBarsBottom + 88.dp

            val isSoleFoldersEmpty = isLibraryLoaded &&
                continueWatchingItems.isEmpty() &&
                folderGroups.isEmpty() &&
                libraryMedia.isEmpty() &&
                musicArtists.isEmpty()
            val statusBannerReserve = if (!statusMessage.isNullOrBlank()) 76.dp else 0.dp
            val emptyCardMinHeight = (
                maxHeight - statusBarsTop - 88.dp - (spacing.xl * 2) - bottomSpacerHeight - statusBannerReserve
            ).coerceAtLeast(280.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .vesperBackdropSource(backdropState)
                    .verticalScroll(homeScrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Non-tappable top title header (status bar + brand mark + Home heading)
                VesperTopTitleHeader(
                    title = stringResource(R.string.dock_home),
                    subtitle = if (homeMediaFilter != LibraryMediaFilter.ALL) {
                        when (homeMediaFilter) {
                            LibraryMediaFilter.VIDEO -> stringResource(R.string.library_filter_videos_only)
                            LibraryMediaFilter.AUDIO -> stringResource(R.string.library_filter_audio_only)
                            LibraryMediaFilter.ALL -> null
                        }
                    } else null,
                    leading = { VesperLogoMark(size = 30.dp) },
                    headerTestTag = "home_floating_header"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isWideViewport) spacing.screenMarginWide else spacing.screenMargin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Optional transient status banner
                    VesperSectionReveal(
                        visible = !statusMessage.isNullOrBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                    ) {
                        Surface(
                            color = colors.panel.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(spacing.cardRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, colors.divider.copy(alpha = 0.28f), RoundedCornerShape(spacing.cardRadius))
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

                    // Active, non-duplicated Home sections honoring user-defined ordering
                    val activeSections = remember(homeSectionOrder) {
                        val validIds = setOf(
                            HomeSectionId.CONTINUE_WATCHING,
                            HomeSectionId.FAVORITE_ARTISTS,
                            HomeSectionId.FOLDERS
                        )
                        val base = if (homeSectionOrder.isEmpty()) HomeSectionId.DEFAULT_ORDER else homeSectionOrder
                        val ordered = base.filter { it in validIds }
                        val missing = listOf(
                            HomeSectionId.CONTINUE_WATCHING,
                            HomeSectionId.FAVORITE_ARTISTS,
                            HomeSectionId.FOLDERS
                        ).filterNot { it in ordered }
                        ordered + missing
                    }

                    activeSections.forEach { sectionId ->
                        when (sectionId) {
                            HomeSectionId.CONTINUE_WATCHING -> {
                                if (continueWatchingItems.isNotEmpty()) {
                                    ContinueWatchingSection(
                                        items = continueWatchingItems,
                                        thumbnailPathsByUri = thumbnailPathsByUri,
                                        onOpenItem = onOpenRecentClick,
                                        onRemoveItem = onRemoveRecentClick,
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

                            HomeSectionId.FOLDERS -> {
                                if (isLibraryLoaded || folderGroups.isNotEmpty()) {
                                    HomeFoldersSection(
                                        folderGroups = folderGroups,
                                        hasAnyMedia = libraryMedia.isNotEmpty(),
                                        viewMode = viewMode,
                                        columns = gridColumns,
                                        isScanning = isScanningLibrary,
                                        onOpenFolder = onOpenFolderClick,
                                        onAutoScanStorageClick = onAutoScanStorageClick,
                                        onOpenFilesClick = onOpenFilesClick,
                                        emptyCardMinHeight = if (isSoleFoldersEmpty) emptyCardMinHeight else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1080.dp)
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }

                    Spacer(modifier = Modifier.height(bottomSpacerHeight))
                }
            }

            // Bottom-first floating Options orb (within thumb reach above the dock)
            VesperBottomFloatingBar(
                visible = floatingChromeVisible && selectedFolderUri == null,
                bottomExtraPadding = shellBottomOffset,
                backdropState = backdropState,
                trailingContent = {
                    VesperFloatingCircleButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_item_options),
                        tint = if (homeMediaFilter != LibraryMediaFilter.ALL) colors.accent else colors.textPrimary,
                        backdropState = backdropState,
                        onClick = { showHomeOptionsSheet = true },
                        testTag = "home_options_button"
                    )
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Bottom Options Sheet (Filter, Layout, Open Files, Shuffle Music, Rescan, Customize, Clear Recents)
            if (showHomeOptionsSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showHomeOptionsSheet = false },
                    sheetState = sheetState,
                    containerColor = colors.panel,
                    contentColor = colors.textPrimary,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("home_options_sheet"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        VesperBottomSheetSectionLabel(text = stringResource(R.string.home_folders_title))

                        val filterOptions = listOf(
                            Triple(LibraryMediaFilter.ALL, stringResource(R.string.library_filter_all), Icons.Rounded.Folder),
                            Triple(LibraryMediaFilter.VIDEO, stringResource(R.string.library_filter_videos_only), Icons.Rounded.Movie),
                            Triple(LibraryMediaFilter.AUDIO, stringResource(R.string.library_filter_audio_only), Icons.Rounded.LibraryMusic)
                        )
                        filterOptions.forEach { (filter, label, icon) ->
                            VesperBottomSheetActionRow(
                                icon = icon,
                                label = label,
                                selected = homeMediaFilter == filter,
                                onClick = {
                                    onHomeMediaFilterChange(filter)
                                    showHomeOptionsSheet = false
                                },
                                testTag = "home_filter_${filter.name.lowercase()}"
                            )
                        }

                        VesperBottomSheetSectionLabel(text = "Layout")
                        val layoutOptions = listOf(
                            Triple(LibraryViewMode.GRID, stringResource(R.string.tooltip_grid_view), Icons.Rounded.GridView),
                            Triple(LibraryViewMode.LIST, stringResource(R.string.tooltip_list_view), Icons.AutoMirrored.Rounded.ViewList),
                            Triple(LibraryViewMode.TILES, stringResource(R.string.tooltip_tiles_view), Icons.Rounded.ViewAgenda)
                        )
                        layoutOptions.forEach { (mode, label, icon) ->
                            VesperBottomSheetActionRow(
                                icon = icon,
                                label = label,
                                selected = viewMode == mode,
                                onClick = {
                                    if (onSelectViewMode != null) onSelectViewMode(mode) else onToggleViewMode()
                                    showHomeOptionsSheet = false
                                },
                                testTag = "home_view_${mode.name.lowercase()}"
                            )
                        }

                        VesperBottomSheetSectionLabel(text = "Actions")
                        VesperBottomSheetActionRow(
                            icon = Icons.Rounded.FolderOpen,
                            label = stringResource(R.string.action_open_file),
                            onClick = {
                                showHomeOptionsSheet = false
                                onOpenFilesClick()
                            },
                            testTag = "home_open_any_file_button"
                        )
                        if (audioItemCount > 0) {
                            VesperBottomSheetActionRow(
                                icon = Icons.Rounded.Shuffle,
                                label = "${stringResource(R.string.home_shuffle_music)} ($audioItemCount)",
                                onClick = {
                                    showHomeOptionsSheet = false
                                    onShuffleMusicClick()
                                },
                                testTag = "home_shuffle_music_button"
                            )
                        }
                        if (libraryMedia.isNotEmpty()) {
                            VesperBottomSheetActionRow(
                                icon = Icons.Rounded.Refresh,
                                label = stringResource(R.string.tooltip_rescan),
                                onClick = {
                                    showHomeOptionsSheet = false
                                    onRescanFoldersClick()
                                },
                                testTag = "home_rescan_folders_button"
                            )
                        }
                        if (onUpdateHomeSectionOrder != null && (libraryMedia.isNotEmpty() || musicTracks.isNotEmpty())) {
                            VesperBottomSheetActionRow(
                                icon = Icons.Rounded.Tune,
                                label = stringResource(R.string.home_customize_sections),
                                onClick = {
                                    showHomeOptionsSheet = false
                                    showCustomizeHomeSheet = true
                                },
                                testTag = "home_customize_sections_button"
                            )
                        }
                        if (continueWatchingItems.isNotEmpty()) {
                            VesperBottomSheetActionRow(
                                icon = Icons.Rounded.DeleteSweep,
                                label = stringResource(R.string.action_clear_all),
                                subtitle = stringResource(R.string.continue_watching_title),
                                destructive = true,
                                onClick = {
                                    showHomeOptionsSheet = false
                                    onClearRecentsClick()
                                },
                                testTag = "clear_recents_button"
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            if (showCustomizeHomeSheet && onUpdateHomeSectionOrder != null) {
                CustomizeHomeSectionsDialog(
                    currentOrder = homeSectionOrder,
                    onDismiss = { showCustomizeHomeSheet = false },
                    onSaveOrder = onUpdateHomeSectionOrder
                )
            }

            AnimatedVisibility(
                visible = isDragHovering,
                enter = fadeIn(tween(VesperMotion.FastDurationMs)),
                exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = 0.88f))
                        .padding(spacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = colors.panelElevated,
                        shape = RoundedCornerShape(spacing.panelRadius),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.drag_drop_prompt),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // In-place overlay for Folder Detail so Home scroll position stays completely intact
        if (selectedFolderUri != null) {
            HomeFolderDetailView(
                folderKey = selectedFolderUri,
                folderDisplayName = selectedFolderDisplayName ?: stringResource(R.string.home_folders_title),
                folders = folders,
                allMedia = libraryMedia,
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
private fun HomeFoldersSection(
    folderGroups: List<LibraryFolderGroup>,
    hasAnyMedia: Boolean,
    viewMode: LibraryViewMode,
    columns: Int,
    isScanning: Boolean,
    onOpenFolder: (String) -> Unit,
    onAutoScanStorageClick: () -> Unit,
    onOpenFilesClick: () -> Unit,
    emptyCardMinHeight: Dp? = null,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("home_folders_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.home_folders_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            if (isScanning) {
                CircularProgressIndicator(
                    color = colors.accent,
                    trackColor = colors.panelElevated,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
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
                            textAlign = TextAlign.Center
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

                        Surface(
                            onClick = onOpenFilesClick,
                            shape = RoundedCornerShape(999.dp),
                            color = colors.panel,
                            contentColor = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .border(0.7.dp, colors.divider.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_open_file),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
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
            .heightIn(min = 56.dp)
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
                maxLines = 2,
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
 * Main Folder Card:
 * - Outer card keeps sharp bottom corners (radius 0) so long titles and subtitles never clip.
 * - Inner artwork Box retains its exact rounded corners and hairline border untouched.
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
    val cardShape = vesperMediaCardShape(16.dp)
    val isAudioOnlyFolder = group.audioCount > 0 && group.videoCount == 0

    val initialThumb = remember(group.coverThumbnailPath) {
        LibraryRepository.getCachedThumbnailSync(group.coverThumbnailPath)
    }
    val coverBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = group.coverThumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(group.coverThumbnailPath)
    }

    Column(
        modifier = modifier
            .clip(cardShape)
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
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(
                text = group.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 2,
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
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("continue_watching_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.continue_watching_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )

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
    val cardShape = vesperMediaCardShape(16.dp)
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
            .clip(cardShape)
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
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
