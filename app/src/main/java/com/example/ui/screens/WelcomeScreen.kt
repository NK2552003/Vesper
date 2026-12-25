package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryFolderGroup
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryQualityFilter
import com.example.data.LibraryRepository
import com.example.data.LibraryScanProgress
import com.example.data.LibrarySortOrder
import com.example.data.LibraryViewMode
import com.example.data.RecentMediaEntity
import com.example.playback.MediaKind
import com.example.playback.formatTimecode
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
 * Screen 2 — Home: Ultra-minimal, content-first start screen with zero duplicate hero cards:
 * - "Continue Watching" horizontal carousel with thumbnails & progress bars
 * - "Folders" organized folder-wise (auto-grouped by discovered subfolders, refreshed on launch)
 * - "Recently Played" responsive thumbnail grid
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
    onToggleViewMode: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onQualityFilterChange: (LibraryQualityFilter) -> Unit = {},
    onSortOrderChange: (LibrarySortOrder) -> Unit = {},
    onPlayLibraryItem: (items: List<LibraryMediaEntity>, index: Int) -> Unit = { _, _ -> },
    onAddToPlaylist: (LibraryMediaEntity) -> Unit = {},
    onDeleteMediaItem: (LibraryMediaEntity, Boolean) -> Unit = { _, _ -> },
    thumbnailPathsByUri: Map<String, String> = emptyMap(),
    statusMessage: String? = null,
    onDismissStatus: () -> Unit = {},
    hasLeftSidebar: Boolean = false,
    hasMiniPlayer: Boolean = false,
    isActivePage: Boolean = true
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors

    val folderGroups = remember(folders, libraryMedia) {
        LibraryLogic.buildFolderGroups(folders, libraryMedia)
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
            onBack = { onSelectFolder(null) },
            onToggleViewMode = onToggleViewMode,
            onSearchQueryChange = onSearchQueryChange,
            onQualityFilterChange = onQualityFilterChange,
            onSortOrderChange = onSortOrderChange,
            onRescanClick = onRescanFoldersClick,
            onPlayLibraryItem = onPlayLibraryItem,
            onAddToPlaylist = onAddToPlaylist,
            onDeleteMediaItem = onDeleteMediaItem,
            onDismissStatus = onDismissStatus,
            hasLeftSidebar = hasLeftSidebar,
            hasMiniPlayer = hasMiniPlayer,
            isActivePage = isActivePage,
            modifier = modifier
        )
        return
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

    val continueWatchingItems = remember(recentMedia) {
        recentMedia.filter { item ->
            !item.isMissing &&
                item.lastPositionMs > 1_000L &&
                (item.durationMs <= 0L || item.lastPositionMs < (item.durationMs * 0.96f).toLong())
        }
    }

    val continueWatchingUris = remember(continueWatchingItems) {
        continueWatchingItems.map { it.uriString }.toSet()
    }

    val nonContinueRecentMedia = remember(recentMedia, continueWatchingUris) {
        recentMedia.filterNot { it.uriString in continueWatchingUris }
    }

    val homeScrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val isHeaderScrolled by remember {
        derivedStateOf { homeScrollState.value > 12 }
    }

    BoxWithConstraints(
        modifier = modifier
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
        val isSoleFoldersEmpty = continueWatchingItems.isEmpty() &&
            folderGroups.isEmpty() &&
            nonContinueRecentMedia.isEmpty()
        val statusBannerReserve = if (!statusMessage.isNullOrBlank()) 76.dp else 0.dp
        val emptyCardMinHeight = (
            maxHeight - statusBarsTop - 80.dp - (spacing.sectionSpacing * 2) - 40.dp - bottomSpacerHeight - statusBannerReserve
        ).coerceAtLeast(300.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .vesperBackdropSource(backdropState)
                .verticalScroll(homeScrollState)
                .animateContentSize(tween(VesperMotion.StandardDurationMs))
                .padding(horizontal = if (isWideViewport) spacing.screenMarginWide else spacing.screenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
        ) {
            // Compact clearance for pinned top header with sub-heading
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(80.dp)
            )

            // Optional scan status notice (e.g. Auto Scan results or Scoped Storage guidance)
            VesperSectionReveal(
                visible = !statusMessage.isNullOrBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1080.dp)
            ) {
                Surface(
                    color = colors.panelElevated,
                    shape = RoundedCornerShape(spacing.cardRadius),
                    modifier = Modifier
                        .fillMaxWidth()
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

            // 1. Continue Watching horizontal carousel (shown whenever resumable items exist)
            VesperSectionReveal(
                visible = continueWatchingItems.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1080.dp)
            ) {
                ContinueWatchingSection(
                    items = continueWatchingItems,
                    thumbnailPathsByUri = thumbnailPathsByUri,
                    onOpenItem = onOpenRecentClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Folder-wise Media Organization section
            VesperSectionReveal(
                visible = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1080.dp)
            ) {
                HomeFoldersSection(
                    folderGroups = folderGroups,
                    columns = gridColumns,
                    isScanning = isScanningLibrary,
                    onOpenFolder = onOpenFolderClick,
                    onAutoScanStorageClick = onAutoScanStorageClick,
                    onRescanClick = onRescanFoldersClick,
                    emptyCardMinHeight = if (isSoleFoldersEmpty) emptyCardMinHeight else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Recently Played responsive thumbnail grid (excludes Continue Watching items to avoid duplicates)
            VesperSectionReveal(
                visible = nonContinueRecentMedia.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1080.dp)
            ) {
                RecentlyPlayedGridSection(
                    recentMedia = nonContinueRecentMedia,
                    columns = gridColumns,
                    thumbnailPathsByUri = thumbnailPathsByUri,
                    onOpenRecent = onOpenRecentClick,
                    onRemoveRecent = onRemoveRecentClick,
                    onClearAll = onClearRecentsClick,
                    onOpenFilesClick = onOpenFilesClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Bottom clearance for phone floating bottom dock + optional Mini Player bar
            Spacer(modifier = Modifier.height(bottomSpacerHeight))
        }

        // Compact top header (clean with sub-heading at top, floating blur pill when scrolled)
        VesperFloatingGlassHeader(
            title = if (hasLeftSidebar) stringResource(R.string.dock_home) else stringResource(R.string.app_name),
            subtitle = stringResource(R.string.brand_tagline),
            isScrolled = isHeaderScrolled,
            backdropState = backdropState,
            leading = if (hasLeftSidebar) null else {
                { VesperLogoMark(size = if (isHeaderScrolled) 26.dp else 30.dp) }
            },
            actions = {
                VesperIconButtonWithTooltip(
                    icon = themeIcon,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tooltipText = themeTooltip,
                    tint = colors.accent,
                    onClick = onCycleThemeClick,
                    testTag = "theme_mode_toggle_button"
                )
            },
            headerTestTag = "home_floating_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Invisible desktop drag-and-drop overlay feedback (only appears while dragging files)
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
}

@Composable
private fun HomeFoldersSection(
    folderGroups: List<LibraryFolderGroup>,
    columns: Int,
    isScanning: Boolean,
    onOpenFolder: (String) -> Unit,
    onAutoScanStorageClick: () -> Unit,
    onRescanClick: () -> Unit,
    emptyCardMinHeight: androidx.compose.ui.unit.Dp? = null,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier
            .animateContentSize(tween(VesperMotion.StandardDurationMs))
            .testTag("home_folders_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.home_folders_title),
                style = MaterialTheme.typography.titleMedium,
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
                } else if (folderGroups.isNotEmpty()) {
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

        if (folderGroups.isEmpty()) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(spacing.panelRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (emptyCardMinHeight != null) {
                            Modifier.heightIn(min = emptyCardMinHeight)
                        } else {
                            Modifier
                        }
                    )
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

                        // Single primary action: Auto Scan whole internal storage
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
        } else {
            val rows = remember(folderGroups, columns) {
                folderGroups.chunked(columns.coerceAtLeast(1))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_folders_grid")
            ) {
                rows.forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        rowItems.forEachIndexed { colIndex, group ->
                            VesperStaggeredReveal(
                                index = rowIndex * columns + colIndex,
                                modifier = Modifier.weight(1f)
                            ) {
                                HomeFolderCard(
                                    group = group,
                                    onClick = { onOpenFolder(group.bucketKey) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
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
private fun HomeFolderCard(
    group: LibraryFolderGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    val coverBitmap by produceState<Bitmap?>(initialValue = null, key1 = group.coverThumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(group.coverThumbnailPath)
    }

    Surface(
        onClick = onClick,
        color = colors.panel,
        shape = RoundedCornerShape(spacing.cardRadius),
        modifier = modifier.testTag("home_folder_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.panelElevated),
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
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Item count badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color(0xC40A0A0D), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_folder_item_count_format, group.itemCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF5F4F0)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.sm, vertical = spacing.sm)
            ) {
                Text(
                    text = group.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!group.parentLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = group.parentLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<RecentMediaEntity>,
    thumbnailPathsByUri: Map<String, String>,
    onOpenItem: (RecentMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        modifier = modifier.testTag("continue_watching_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.continue_watching_title),
            style = MaterialTheme.typography.titleMedium,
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
                    onClick = { onOpenItem(item) }
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: RecentMediaEntity,
    thumbnailPath: String?,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val progress = if (item.durationMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0.15f
    }
    val remainingMs = (item.durationMs - item.lastPositionMs).coerceAtLeast(0L)

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(thumbnailPath)
    }

    Surface(
        onClick = onClick,
        color = colors.panel,
        shape = RoundedCornerShape(spacing.cardRadius),
        modifier = Modifier
            .width(244.dp)
            .testTag("continue_watching_card")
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
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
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

                val badgeText = if (remainingMs > 0L) {
                    stringResource(R.string.time_left_format, formatTimecode(remainingMs))
                } else {
                    formatTimecode(item.lastPositionMs)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
                        .background(Color(0xC40A0A0D), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = VesperTheme.timecodeStyle,
                        color = Color(0xFFF5F4F0)
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = colors.accent,
                    trackColor = Color(0x55FFFFFF),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                )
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.resume_from_format, formatTimecode(item.lastPositionMs)),
                    style = VesperTheme.timecodeStyle,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RecentlyPlayedGridSection(
    recentMedia: List<RecentMediaEntity>,
    columns: Int,
    thumbnailPathsByUri: Map<String, String>,
    onOpenRecent: (RecentMediaEntity) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenFilesClick: () -> Unit,
    emptyCardMinHeight: androidx.compose.ui.unit.Dp? = null,
    modifier: Modifier = Modifier
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors

    Column(
        modifier = modifier.testTag("recently_played_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.recently_played_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )

            if (recentMedia.isNotEmpty()) {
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
        }

        if (recentMedia.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                VesperEmptyStateCard(
                    illustration = VesperIllustrationKind.EMPTY_MEDIA,
                    title = stringResource(R.string.home_empty_title),
                    body = stringResource(R.string.recently_played_empty),
                    actionLabel = stringResource(R.string.action_open_file),
                    actionIcon = Icons.Rounded.FolderOpen,
                    actionTestTag = "home_empty_open_button",
                    onActionClick = onOpenFilesClick,
                    fillFullHeight = emptyCardMinHeight != null,
                    modifier = if (emptyCardMinHeight != null) {
                        Modifier.heightIn(min = emptyCardMinHeight)
                    } else {
                        Modifier
                    }
                )
            }
        } else {
            val rows = remember(recentMedia, columns) {
                recentMedia.chunked(columns.coerceAtLeast(1))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recently_played_grid")
            ) {
                rows.forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        rowItems.forEachIndexed { colIndex, item ->
                            VesperStaggeredReveal(
                                index = rowIndex * columns + colIndex,
                                modifier = Modifier.weight(1f)
                            ) {
                                RecentMediaGridCard(
                                    item = item,
                                    thumbnailPath = thumbnailPathsByUri[item.uriString],
                                    onClick = { onOpenRecent(item) },
                                    onRemove = { onRemoveRecent(item.uriString) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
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
private fun RecentMediaGridCard(
    item: RecentMediaEntity,
    thumbnailPath: String?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val progress = if (item.durationMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = thumbnailPath) {
        value = LibraryRepository.loadThumbnailBitmap(thumbnailPath)
    }

    Surface(
        color = if (item.isMissing) colors.errorContainer else colors.panel,
        shape = RoundedCornerShape(spacing.cardRadius),
        modifier = modifier
            .clip(RoundedCornerShape(spacing.cardRadius))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("recent_media_row")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(if (item.isMissing) colors.panel else colors.panelElevated),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnailBitmap
                if (bmp != null && !item.isMissing) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when {
                            item.isMissing -> Icons.Rounded.ErrorOutline
                            isAudio -> Icons.Rounded.MusicNote
                            else -> Icons.Rounded.Movie
                        },
                        contentDescription = null,
                        tint = if (item.isMissing) colors.error else colors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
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

                if (!item.isMissing && item.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 8.dp)
                            .background(Color(0xC40A0A0D), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatTimecode(item.durationMs),
                            style = VesperTheme.timecodeStyle,
                            color = Color(0xFFF5F4F0)
                        )
                    }
                }

                if (!item.isMissing && item.lastPositionMs > 1_000L && item.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = colors.accent,
                        trackColor = Color(0x55FFFFFF),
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
                    .padding(horizontal = spacing.sm, vertical = spacing.sm)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        item.isMissing -> stringResource(R.string.file_unavailable_label)
                        item.lastPositionMs > 1_000L -> stringResource(
                            R.string.resume_from_format,
                            formatTimecode(item.lastPositionMs)
                        )
                        isAudio -> stringResource(R.string.library_filter_audio)
                        else -> stringResource(R.string.library_filter_video)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isMissing) colors.error else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
