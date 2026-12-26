package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Album
import com.example.data.Artist
import com.example.data.Genre
import com.example.data.LibraryFolderEntity
import com.example.data.LibrarySortOrder
import com.example.data.Playlist
import com.example.data.RecentMediaEntity
import com.example.data.Track
import com.example.ui.MusicLibrarySection
import com.example.ui.components.AlbumArtworkTile
import com.example.ui.components.ArtistAvatarBox
import com.example.ui.components.AudioQualityPill
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.LibrarySortSheet
import com.example.ui.components.MusicActionPillRow
import com.example.ui.components.MusicTrackRow
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.VesperBackdropBlurBackground
import com.example.ui.components.VesperBottomFloatingBar
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperEmptyStateView
import com.example.ui.components.VesperFloatingBackButton
import com.example.ui.components.VesperFloatingCapsuleBar
import com.example.ui.components.VesperFloatingCapsuleIconButton
import com.example.ui.components.VesperFloatingCircleButton
import com.example.ui.components.VesperFloatingReveal
import com.example.ui.components.VesperShimmerPlaceholder
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.formatTrackTime
import com.example.ui.components.genreAccentColor
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.vesperMediaCardShape
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.VesperTheme
import java.util.Locale

private data class LibraryCategoryRowSpec(
    val section: MusicLibrarySection,
    val titleRes: Int,
    val icon: ImageVector,
    val count: Int
)

/**
 * Apple Music-inspired Library hub keeping Vesper's exact solid/elevated surface aesthetic:
 * category list with live counts + Recently Added artwork grid below.
 */
@Composable
fun MusicLibraryHubScreen(
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    playlists: List<Playlist>,
    folders: List<LibraryFolderEntity>,
    recentMedia: List<RecentMediaEntity>,
    isLibraryLoaded: Boolean,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onOpenSection: (MusicLibrarySection) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCreatePlaylist: (name: String, description: String) -> Unit,
    onAutoScanStorage: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenDuplicateFinder: () -> Unit = {},
    onOpenPrivateVault: () -> Unit = {},
    onOpenWifiTransfer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible by rememberFloatingChromeVisible(listState)
    var showCreatePlaylist by rememberSaveable { mutableStateOf(false) }

    val favoritesCount = remember(tracks) { tracks.count { it.isFavorite } }
    val recentAlbums = remember(tracks, albums) {
        val newestByAlbum = tracks.groupBy { it.albumId }
            .mapValues { (_, list) -> list.maxOf { maxOf(it.dateAddedMs, it.dateModifiedMs) } }
        albums.sortedByDescending { newestByAlbum[it.id] ?: 0L }.take(12)
    }

    val categories = remember(playlists.size, artists.size, albums.size, tracks.size, genres.size, folders.size, favoritesCount, recentMedia.size) {
        listOf(
            LibraryCategoryRowSpec(MusicLibrarySection.PLAYLISTS, R.string.library_section_playlists, Icons.AutoMirrored.Rounded.QueueMusic, playlists.size),
            LibraryCategoryRowSpec(MusicLibrarySection.ARTISTS, R.string.library_section_artists, Icons.Rounded.Person, artists.size),
            LibraryCategoryRowSpec(MusicLibrarySection.ALBUMS, R.string.library_section_albums, Icons.Rounded.Album, albums.size),
            LibraryCategoryRowSpec(MusicLibrarySection.SONGS, R.string.library_section_songs, Icons.Rounded.MusicNote, tracks.size),
            LibraryCategoryRowSpec(MusicLibrarySection.GENRES, R.string.library_section_genres, Icons.Rounded.Style, genres.size),
            LibraryCategoryRowSpec(MusicLibrarySection.FOLDERS, R.string.library_section_folders, Icons.Rounded.Folder, folders.size),
            LibraryCategoryRowSpec(MusicLibrarySection.FAVORITES, R.string.library_section_favorites, Icons.Rounded.Favorite, favoritesCount),
            LibraryCategoryRowSpec(MusicLibrarySection.HISTORY, R.string.library_section_history, Icons.Rounded.History, recentMedia.size)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("music_library_hub")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val shellOffset = vesperShellBottomOffset(
            hasLeftSidebar = hasLeftSidebar,
            hasMiniPlayer = hasMiniPlayer
        )
        val bottomPad = navBottom + shellOffset + 84.dp

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomPad),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "library_top_title") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.dock_library),
                    headerTestTag = "library_hub_header"
                )
            }
            // Crisp category rows
            itemsIndexed(categories, key = { _, cat -> cat.section.name }) { idx, cat ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable { onOpenSection(cat.section) }
                                .padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                .testTag("library_cat_${cat.section.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(cat.titleRes),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (cat.count > 0) {
                                Text(
                                    text = cat.count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (idx < categories.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = colors.divider.copy(alpha = 0.4f),
                                modifier = Modifier.padding(start = spacing.screenMargin + 36.dp, end = spacing.screenMargin)
                            )
                        }
                    }
                }
            }

            item(key = "tools_section_spacer") {
                Spacer(modifier = Modifier.height(spacing.lg))
            }

            item(key = "tools_and_insights") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                            .padding(horizontal = spacing.screenMargin)
                            .testTag("library_tools_section")
                    ) {
                        Text(
                            text = stringResource(R.string.library_tools_section),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_stats),
                                icon = Icons.Rounded.BarChart,
                                onClick = onOpenStats,
                                testTag = "library_tool_stats",
                                modifier = Modifier.weight(1f)
                            )
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_duplicates),
                                icon = Icons.Rounded.FilterNone,
                                onClick = onOpenDuplicateFinder,
                                testTag = "library_tool_duplicates",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_vault),
                                icon = Icons.Rounded.Lock,
                                onClick = onOpenPrivateVault,
                                testTag = "library_tool_vault",
                                modifier = Modifier.weight(1f)
                            )
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_wifi),
                                icon = Icons.Rounded.Wifi,
                                onClick = onOpenWifiTransfer,
                                testTag = "library_tool_wifi",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(spacing.xl))
            }

            // Loading skeleton or empty state or Recently Added artwork grid
            if (!isLibraryLoaded) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        repeat(2) {
                            VesperShimmerPlaceholder(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            } else if (recentAlbums.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin),
                        contentAlignment = Alignment.Center
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "Your Music Library is Ready",
                            subtitle = "Scan your device storage to organize your songs into albums, artists, playlists, and genres.",
                            actionLabel = "Scan Music Storage",
                            onAction = onAutoScanStorage,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.library_section_recently_added),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1080.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                        )
                    }
                }

                val chunked = recentAlbums.chunked(columns)
                items(chunked) { rowAlbums ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1080.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                        ) {
                            rowAlbums.forEach { album ->
                                AlbumGridCard(
                                    album = album,
                                    onClick = { onOpenAlbum(album.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowAlbums.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right floating New Playlist orb (Settings lives solely on the Glass Dock)
        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            trailingContent = {
                VesperFloatingCircleButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_new_playlist),
                    onClick = { showCreatePlaylist = true },
                    tint = colors.accent,
                    testTag = "library_new_playlist_button"
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showCreatePlaylist) {
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_new_playlist),
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylist = false
            }
        )
    }
}

/**
 * Full-featured Library sub-page screen for Playlists, Artists, Albums, Songs, Genres,
 * Folders, Favorites, and Listening History — redesigned bottom-first with floating controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibrarySectionScreen(
    section: MusicLibrarySection,
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    playlists: List<Playlist>,
    folders: List<LibraryFolderEntity>,
    hiddenFolderKeys: Set<String>,
    recentMedia: List<RecentMediaEntity>,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onSetFolderHidden: (String, Boolean) -> Unit,
    onOpenRecent: (RecentMediaEntity) -> Unit,
    onClearHistory: () -> Unit,
    onBatchAddToPlaylist: (List<String>) -> Unit = {},
    onBatchMoveToVault: (List<String>) -> Unit = {},
    onBatchRemoveTracks: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current

    var query by rememberSaveable(section) { mutableStateOf("") }
    var searchOpen by rememberSaveable(section) { mutableStateOf(false) }
    var sortOrder by rememberSaveable(section) { mutableStateOf(LibrarySortOrder.NAME_ASC) }
    var isGridView by rememberSaveable(section) {
        mutableStateOf(
            section == MusicLibrarySection.ALBUMS ||
                section == MusicLibrarySection.GENRES ||
                section == MusicLibrarySection.PLAYLISTS
        )
    }
    var showSortSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var isSelectionMode by remember(section) { mutableStateOf(false) }
    var selectedUris by remember(section) { mutableStateOf(emptySet<String>()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedUris = emptySet()
        } else {
            onBack()
        }
    })

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val listChromeVisible by rememberFloatingChromeVisible(listState)
    val gridChromeVisible by rememberFloatingChromeVisible(gridState)

    val titleRes = when (section) {
        MusicLibrarySection.PLAYLISTS -> R.string.library_section_playlists
        MusicLibrarySection.ARTISTS -> R.string.library_section_artists
        MusicLibrarySection.ALBUMS -> R.string.library_section_albums
        MusicLibrarySection.SONGS -> R.string.library_section_songs
        MusicLibrarySection.GENRES -> R.string.library_section_genres
        MusicLibrarySection.FOLDERS -> R.string.library_section_folders
        MusicLibrarySection.FAVORITES -> R.string.library_section_favorites
        MusicLibrarySection.HISTORY -> R.string.library_section_history
    }

    val headerTitle = if (isSelectionMode) {
        stringResource(R.string.library_multiselect_selected_format, selectedUris.size)
    } else {
        stringResource(titleRes)
    }

    val supportsGridToggle = section in setOf(
        MusicLibrarySection.PLAYLISTS,
        MusicLibrarySection.ARTISTS,
        MusicLibrarySection.ALBUMS,
        MusicLibrarySection.GENRES
    )
    val supportsSort = section in setOf(
        MusicLibrarySection.SONGS,
        MusicLibrarySection.ALBUMS,
        MusicLibrarySection.ARTISTS,
        MusicLibrarySection.FAVORITES
    )
    val supportsMultiSelect = section == MusicLibrarySection.SONGS || section == MusicLibrarySection.FAVORITES
    val isCurrentlyGrid = isGridView && supportsGridToggle
    val chromeVisible = searchOpen || isSelectionMode || (if (isCurrentlyGrid) gridChromeVisible else listChromeVisible)

    val q = query.trim().lowercase(Locale.US)
    val filteredTracks = remember(tracks, section, q, sortOrder) {
        val base = when (section) {
            MusicLibrarySection.FAVORITES -> tracks.filter { it.isFavorite }
            else -> tracks
        }
        val matching = if (q.isEmpty()) base else base.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.artistName.lowercase(Locale.US).contains(q) ||
                it.albumName.lowercase(Locale.US).contains(q)
        }
        sortTrackList(matching, sortOrder)
    }

    val filteredAlbums = remember(albums, q, sortOrder) {
        val base = if (q.isEmpty()) albums else albums.filter {
            it.title.lowercase(Locale.US).contains(q) || it.artistName.lowercase(Locale.US).contains(q)
        }
        when (sortOrder) {
            LibrarySortOrder.NAME_ASC -> base.sortedBy { it.title.lowercase(Locale.US) }
            LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.title.lowercase(Locale.US) }
            LibrarySortOrder.DATE_NEWEST -> base.sortedByDescending { it.year }
            LibrarySortOrder.DURATION_DESC -> base.sortedByDescending { it.totalDurationMs }
            LibrarySortOrder.SIZE_DESC, LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.trackCount }
        }
    }

    val filteredArtists = remember(artists, q, sortOrder) {
        val base = if (q.isEmpty()) artists else artists.filter { it.name.lowercase(Locale.US).contains(q) }
        when (sortOrder) {
            LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.name.lowercase(Locale.US) }
            LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.totalPlayCount }
            else -> base.sortedBy { it.name.lowercase(Locale.US) }
        }
    }

    val filteredPlaylists = remember(playlists, q) {
        if (q.isEmpty()) playlists else playlists.filter { it.name.lowercase(Locale.US).contains(q) }
    }

    val filteredGenres = remember(genres, q) {
        if (q.isEmpty()) genres else genres.filter { it.name.lowercase(Locale.US).contains(q) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("library_section_${section.name.lowercase()}")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val isImeVisible = imeBottom > navBottom + 24.dp
        val shellOffset = vesperShellBottomOffset(
            hasLeftSidebar = hasLeftSidebar,
            hasMiniPlayer = hasMiniPlayer
        )
        val floatingBarBottom = if (isImeVisible) imeBottom + 10.dp else navBottom + 12.dp + shellOffset
        val topPad = statusTop + 68.dp
        val bottomPad = floatingBarBottom + (if (searchOpen && !isSelectionMode) 140.dp else 80.dp)

        when (section) {
            MusicLibrarySection.PLAYLISTS -> {
                if (isGridView) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = 0.dp, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "library_section_header"
                            )
                        }
                        item {
                            CreatePlaylistGridTile(onClick = { showCreatePlaylist = true })
                        }
                        items(filteredPlaylists, key = { it.id }) { pl ->
                            PlaylistGridCard(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable { showCreatePlaylist = true }
                                    .padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                    .testTag("create_playlist_row")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentContainer)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = stringResource(R.string.action_new_playlist),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accent
                                )
                            }
                        }
                        items(filteredPlaylists, key = { it.id }) { pl ->
                            PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                        }
                    }
                }
            }

            MusicLibrarySection.ARTISTS -> {
                if (filteredArtists.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.Person, "No Artists Found", "Indexed music with artist metadata will appear here.", 0.dp, bottomPad)
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = 0.dp, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(filteredArtists, key = { it.id }) { artist ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(vesperMediaCardShape(14.dp))
                                    .clickable { onOpenArtist(artist.id) }
                                    .padding(bottom = 4.dp)
                                    .testTag("artist_card_${artist.id}")
                            ) {
                                ArtistAvatarBox(
                                    artworkPath = artist.primaryArtworkPath,
                                    artistName = artist.name,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${artist.trackCount} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(filteredArtists, key = { it.id }) { artist ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 66.dp)
                                    .clickable { onOpenArtist(artist.id) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                    .testTag("artist_row_${artist.id}")
                            ) {
                                ArtistAvatarBox(
                                    artworkPath = artist.primaryArtworkPath,
                                    artistName = artist.name,
                                    modifier = Modifier.size(50.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${artist.albumCount} albums • ${artist.trackCount} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (artist.isFollowed) {
                                    Text(
                                        text = stringResource(R.string.action_following),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.ALBUMS -> {
                if (filteredAlbums.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.Album, "No Albums Found", "Scan local audio folders to browse your albums.", 0.dp, bottomPad)
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = 0.dp, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(filteredAlbums, key = { it.id }) { album ->
                            AlbumGridCard(album = album, onClick = { onOpenAlbum(album.id) })
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(filteredAlbums, key = { it.id }) { album ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 68.dp)
                                    .clickable { onOpenAlbum(album.id) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                    .testTag("album_row_${album.id}")
                            ) {
                                AlbumArtworkTile(
                                    artworkPath = album.artworkPath,
                                    albumTitle = album.title,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(album.artistName)
                                            if (album.year > 0) append(" • ${album.year}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                AudioQualityPill(badge = album.qualityBadge)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.GENRES -> {
                if (filteredGenres.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.Style, "No Genres Yet", "Audio files with genre tags will be organized here.", 0.dp, bottomPad)
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(if (isGridView) columns else 1),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = 0.dp, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                horizontalPadding = 0.dp,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(filteredGenres, key = { it.id }) { genre ->
                            val tint = genreAccentColor(genre.accentSeed)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isGridView) 96.dp else 68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(tint.copy(alpha = 0.24f), colors.panelElevated)
                                        )
                                    )
                                    .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .clickable { onOpenGenre(genre.id) }
                                    .padding(14.dp)
                                    .testTag("genre_card_${genre.id}")
                            ) {
                                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                    Text(
                                        text = genre.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${genre.trackCount} songs • ${genre.albumCount} albums",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.FOLDERS -> {
                val tracksByFolder = remember(tracks) { tracks.groupBy { it.folderKey } }
                val visibleFolders = remember(folders, hiddenFolderKeys) {
                    folders.filterNot { it.treeUriString in hiddenFolderKeys }
                }
                val hiddenFolders = remember(folders, hiddenFolderKeys) {
                    folders.filter { it.treeUriString in hiddenFolderKeys }
                }
                if (folders.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.Folder, "No Audio Folders", "Scan storage to browse, play, shuffle, or hide folders.", 0.dp, bottomPad)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(visibleFolders, key = { it.treeUriString }) { folder ->
                            val folderTracks = tracksByFolder[folder.treeUriString].orEmpty()
                            LibraryFolderManageRow(
                                folder = folder,
                                audioCount = folderTracks.size,
                                isHidden = false,
                                onPlay = { if (folderTracks.isNotEmpty()) onPlayTracks(folderTracks, 0, false) },
                                onShuffle = { if (folderTracks.isNotEmpty()) onPlayTracks(folderTracks, 0, true) },
                                onToggleHidden = { onSetFolderHidden(folder.treeUriString, true) }
                            )
                        }
                        if (hiddenFolders.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Hidden Folders",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = spacing.screenMargin, vertical = 12.dp)
                                )
                            }
                            items(hiddenFolders, key = { "hidden_${it.treeUriString}" }) { folder ->
                                LibraryFolderManageRow(
                                    folder = folder,
                                    audioCount = folder.itemCount,
                                    isHidden = true,
                                    onPlay = {},
                                    onShuffle = {},
                                    onToggleHidden = { onSetFolderHidden(folder.treeUriString, false) }
                                )
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.HISTORY -> {
                if (recentMedia.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.History, "No Listening History", "Tracks and videos you play will appear here unless Private Session is active.", 0.dp, bottomPad)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        items(recentMedia, key = { it.uriString }) { recent ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable { onOpenRecent(recent) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.History, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recent.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${recent.mediaKind} • ${formatTrackTime(recent.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SONGS, FAVORITES
            else -> {
                if (filteredTracks.isEmpty()) {
                    val emptyMsg = when (section) {
                        MusicLibrarySection.FAVORITES -> "Tap the heart on any song to build your Favorites."
                        else -> "No matching songs found in your library."
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        VesperTopTitleHeader(title = headerTitle, headerTestTag = "library_section_header")
                        CenteredEmptySection(Icons.Rounded.MusicNote, "No Songs Yet", emptyMsg, 0.dp, bottomPad)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            bottom = bottomPad + if (isSelectionMode) 76.dp else 0.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VesperTopTitleHeader(
                                title = headerTitle,
                                headerTestTag = "library_section_header"
                            )
                        }
                        if (!isSelectionMode) {
                            item {
                                MusicActionPillRow(
                                    onPlayClick = { onPlayTracks(filteredTracks, 0, false) },
                                    onShuffleClick = { onPlayTracks(filteredTracks, 0, true) },
                                    modifier = Modifier.padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                )
                            }
                        }
                        itemsIndexed(filteredTracks, key = { _, t -> t.uriString }) { idx, track ->
                            if (isSelectionMode) {
                                val isChecked = track.uriString in selectedUris
                                val toggleTrack = {
                                    selectedUris = if (isChecked) {
                                        selectedUris - track.uriString
                                    } else {
                                        selectedUris + track.uriString
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = toggleTrack)
                                        .padding(start = 8.dp)
                                        .testTag("section_track_select_$idx")
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { toggleTrack() },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.accent,
                                            checkmarkColor = colors.onAccent,
                                            uncheckedColor = colors.textSecondary
                                        )
                                    )
                                    MusicTrackRow(
                                        track = track,
                                        isPlayingNow = track.uriString == currentPlayingUri,
                                        onClick = toggleTrack,
                                        onMoreClick = { onTrackMoreClick(track) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                MusicTrackRow(
                                    track = track,
                                    isPlayingNow = track.uriString == currentPlayingUri,
                                    onClick = { onPlayTracks(filteredTracks, idx, false) },
                                    onMoreClick = { onTrackMoreClick(track) },
                                    modifier = Modifier.testTag("section_track_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom-anchored floating controls (Back on bottom-left, actions/search on bottom-right)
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
            if (isSelectionMode && supportsMultiSelect) {
                val selectedTracks = remember(filteredTracks, selectedUris) {
                    filteredTracks.filter { it.uriString in selectedUris }
                }
                val selectedList = remember(selectedTracks) { selectedTracks.map { it.uriString } }
                VesperFloatingCapsuleBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .testTag("library_multiselect_bar")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(
                            enabled = selectedTracks.isNotEmpty(),
                            onClick = {
                                onPlayTracks(selectedTracks, 0, false)
                                isSelectionMode = false
                                selectedUris = emptySet()
                            },
                            modifier = Modifier.testTag("batch_action_play")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play selected",
                                tint = if (selectedTracks.isNotEmpty()) colors.accent else colors.textMuted
                            )
                        }
                        IconButton(
                            enabled = selectedList.isNotEmpty(),
                            onClick = {
                                onBatchAddToPlaylist(selectedList)
                                isSelectionMode = false
                                selectedUris = emptySet()
                            },
                            modifier = Modifier.testTag("batch_action_playlist")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Add selected to playlist",
                                tint = if (selectedList.isNotEmpty()) colors.textPrimary else colors.textMuted
                            )
                        }
                        IconButton(
                            enabled = selectedTracks.isNotEmpty(),
                            onClick = {
                                val summary = selectedTracks.joinToString("\n") { "${it.title} — ${it.artistName}" }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share tracks"))
                                }
                            },
                            modifier = Modifier.testTag("batch_action_share")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share selected",
                                tint = if (selectedTracks.isNotEmpty()) colors.textPrimary else colors.textMuted
                            )
                        }
                        IconButton(
                            enabled = selectedList.isNotEmpty(),
                            onClick = {
                                onBatchMoveToVault(selectedList)
                                isSelectionMode = false
                                selectedUris = emptySet()
                            },
                            modifier = Modifier.testTag("batch_action_vault")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.action_move_to_vault),
                                tint = if (selectedList.isNotEmpty()) colors.textPrimary else colors.textMuted
                            )
                        }
                        IconButton(
                            enabled = selectedList.isNotEmpty(),
                            onClick = { showBatchDeleteConfirm = true },
                            modifier = Modifier.testTag("batch_action_delete")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove selected",
                                tint = if (selectedList.isNotEmpty()) colors.error else colors.textMuted
                            )
                        }
                    }
                }
            }

            if (searchOpen && !isSelectionMode) {
                val pillShape = RoundedCornerShape(28.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .shadow(8.dp, pillShape, ambientColor = colors.glassShadow, spotColor = colors.glassShadow)
                        .clip(pillShape)
                        .border(0.75.dp, colors.accent.copy(alpha = 0.5f), pillShape)
                ) {
                    VesperBackdropBlurBackground(
                        backdropState = null,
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
                            if (query.isEmpty()) {
                                Text(
                                    text = "Filter ${stringResource(titleRes).lowercase(Locale.US)}…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("section_search_input")
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (query.isNotEmpty()) query = "" else searchOpen = false
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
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
                    if (isSelectionMode) {
                        VesperFloatingCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = {
                                isSelectionMode = false
                                selectedUris = emptySet()
                            },
                            testTag = "library_section_back"
                        )
                        VesperFloatingCircleButton(
                            icon = Icons.Rounded.SelectAll,
                            contentDescription = stringResource(R.string.library_multiselect_select_all),
                            tint = colors.accent,
                            onClick = {
                                selectedUris = if (selectedUris.size == filteredTracks.size) {
                                    emptySet()
                                } else {
                                    filteredTracks.map { it.uriString }.toSet()
                                }
                            },
                            testTag = "library_multiselect_select_all"
                        )
                    } else {
                        VesperFloatingBackButton(
                            onClick = onBack,
                            testTag = "library_section_back"
                        )
                        VesperFloatingCapsuleBar {
                            if (supportsMultiSelect && filteredTracks.isNotEmpty()) {
                                VesperFloatingCapsuleIconButton(
                                    icon = Icons.Rounded.Checklist,
                                    contentDescription = "Select tracks",
                                    onClick = {
                                        isSelectionMode = true
                                        selectedUris = emptySet()
                                    },
                                    testTag = "library_songs_multiselect_toggle"
                                )
                            }
                            VesperFloatingCapsuleIconButton(
                                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.cd_search_library),
                                active = searchOpen,
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) query = ""
                                },
                                testTag = "section_search_button"
                            )
                            if (supportsSort) {
                                VesperFloatingCapsuleIconButton(
                                    icon = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Sort",
                                    active = sortOrder != LibrarySortOrder.NAME_ASC,
                                    onClick = { showSortSheet = true },
                                    testTag = "section_sort_button"
                                )
                            }
                            if (supportsGridToggle) {
                                VesperFloatingCapsuleIconButton(
                                    icon = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                    contentDescription = if (isGridView) "List view" else "Grid view",
                                    onClick = { isGridView = !isGridView },
                                    testTag = "section_view_toggle_button"
                                )
                            }
                            if (section == MusicLibrarySection.HISTORY && recentMedia.isNotEmpty()) {
                                VesperFloatingCapsuleIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear History",
                                    tint = colors.error,
                                    onClick = { showClearHistoryConfirm = true },
                                    testTag = "section_clear_history_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        LibrarySortSheet(
            currentSort = sortOrder,
            onSelectSort = {
                sortOrder = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showCreatePlaylist) {
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_new_playlist),
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylist = false
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val urisToDelete = selectedUris.toList()
        ModalBottomSheet(
            onDismissRequest = { showBatchDeleteConfirm = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.panel,
            contentColor = colors.textPrimary,
            modifier = Modifier.testTag("library_multiselect_delete_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenMargin, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.library_multiselect_delete_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.library_multiselect_delete_body, urisToDelete.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.action_remove),
                    destructive = true,
                    onClick = {
                        onBatchRemoveTracks(urisToDelete)
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedUris = emptySet()
                    },
                    testTag = "library_multiselect_delete_confirm"
                )
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.Close,
                    label = stringResource(R.string.action_cancel),
                    onClick = { showBatchDeleteConfirm = false }
                )
            }
        }
    }

    if (showClearHistoryConfirm) {
        ModalBottomSheet(
            onDismissRequest = { showClearHistoryConfirm = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.panel,
            contentColor = colors.textPrimary
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenMargin, vertical = 12.dp)
            ) {
                Text(
                    text = "Clear Listening History?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "This clears your recently played history inside Vesper.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Clear History",
                    destructive = true,
                    onClick = {
                        onClearHistory()
                        showClearHistoryConfirm = false
                    }
                )
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.Close,
                    label = stringResource(R.string.action_cancel),
                    onClick = { showClearHistoryConfirm = false }
                )
            }
        }
    }
}

@Composable
private fun LibraryToolTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun AlbumGridCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    // Main card: only bottom corners sharp (0.dp); inner AlbumArtworkTile corner radius & border unchanged.
    Column(
        modifier = modifier
            .clip(vesperMediaCardShape(14.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
            .testTag("album_card_${album.id}")
    ) {
        AlbumArtworkTile(
            artworkPath = album.artworkPath,
            albumTitle = album.title,
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = album.artistName,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CreatePlaylistGridTile(onClick: () -> Unit) {
    val colors = VesperTheme.colors
    // Main card: only bottom corners sharp (0.dp); inner artwork box radius & border unchanged.
    Column(
        modifier = Modifier
            .clip(vesperMediaCardShape(14.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
            .testTag("create_playlist_card")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.panelElevated)
                .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_new_playlist),
                tint = colors.accent,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.action_new_playlist),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Custom collection",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun PlaylistGridCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    // Main card: only bottom corners sharp (0.dp); inner PlaylistCollageArtwork radius & border unchanged.
    Column(
        modifier = modifier
            .clip(vesperMediaCardShape(14.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
            .testTag("playlist_card_${playlist.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            PlaylistCollageArtwork(
                coverPath = playlist.coverPath,
                collagePaths = playlist.collageArtworkPaths,
                contentDescription = playlist.name,
                modifier = Modifier.fillMaxSize()
            )
            if (playlist.isSmart) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.panel.copy(alpha = 0.88f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Smart playlist",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${playlist.trackCount} songs",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlaylistListRow(
    playlist: Playlist,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
            .testTag("playlist_row_${playlist.id}")
    ) {
        PlaylistCollageArtwork(
            coverPath = playlist.coverPath,
            collagePaths = playlist.collageArtworkPaths,
            contentDescription = playlist.name,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlist.isSmart) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = "${playlist.trackCount} songs",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
    }
}

@Composable
private fun LibraryFolderManageRow(
    folder: LibraryFolderEntity,
    audioCount: Int,
    isHidden: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleHidden: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = spacing.screenMargin, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("library_folder_row_${folder.displayName}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.panelElevated)
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (isHidden) colors.textMuted else colors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.displayName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (isHidden) colors.textSecondary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isHidden) "Hidden from music views" else "$audioCount audio tracks",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        if (!isHidden && audioCount > 0) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play folder", tint = colors.accent)
            }
            IconButton(onClick = onShuffle) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle folder", tint = colors.textSecondary)
            }
        }
        IconButton(
            onClick = onToggleHidden,
            modifier = Modifier.testTag("toggle_hide_folder_${folder.displayName}")
        ) {
            Icon(
                imageVector = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = stringResource(if (isHidden) R.string.action_show_folder else R.string.action_hide_folder),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CenteredEmptySection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    topPad: androidx.compose.ui.unit.Dp,
    bottomPad: androidx.compose.ui.unit.Dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPad, bottom = bottomPad, start = 20.dp, end = 20.dp)
    ) {
        VesperEmptyStateView(
            icon = icon,
            title = title,
            subtitle = subtitle
        )
    }
}

private fun sortTrackList(tracks: List<Track>, sortOrder: LibrarySortOrder): List<Track> {
    return when (sortOrder) {
        LibrarySortOrder.NAME_ASC -> tracks.sortedBy { it.title.lowercase(Locale.US) }
        LibrarySortOrder.NAME_DESC -> tracks.sortedByDescending { it.title.lowercase(Locale.US) }
        LibrarySortOrder.DATE_NEWEST -> tracks.sortedByDescending { maxOf(it.dateAddedMs, it.dateModifiedMs) }
        LibrarySortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
        LibrarySortOrder.SIZE_DESC -> tracks.sortedByDescending { it.sizeBytes }
        LibrarySortOrder.PLAY_COUNT_DESC -> tracks.sortedByDescending { it.playCount }
    }
}
