package com.example.ui

/**
 * Library hub categories for the Apple Music-inspired Vesper Library screen.
 */
enum class MusicLibrarySection {
    PLAYLISTS,
    ARTISTS,
    ALBUMS,
    SONGS,
    GENRES,
    FOLDERS,
    FAVORITES,
    HISTORY
}

/**
 * Type-safe detail destinations pushed onto the Music navigation backstack while keeping
 * underlying tab scroll positions mounted and preserved.
 */
sealed interface MusicDetailDestination {
    data class LibrarySection(val section: MusicLibrarySection) : MusicDetailDestination
    data class Album(val albumId: String) : MusicDetailDestination
    data class Artist(val artistId: String) : MusicDetailDestination
    data class Playlist(val playlistId: String) : MusicDetailDestination
    data class Genre(val genreId: String) : MusicDetailDestination
    data object Podcasts : MusicDetailDestination
    data class PodcastShow(val feedUrl: String) : MusicDetailDestination
    data object Radio : MusicDetailDestination
    data object Audiobooks : MusicDetailDestination
    data class AudiobookDetail(val trackUri: String) : MusicDetailDestination
    data object Stats : MusicDetailDestination
    data object PrivateVault : MusicDetailDestination
    data object DuplicateFinder : MusicDetailDestination
}

/**
 * Lightweight Undo banner payload for destructive queue and playlist edits.
 */
class UndoBannerState(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val onUndo: () -> Unit
)
