package com.example.data

import java.util.Locale

enum class AudioQualityBadge {
    HI_RES,
    LOSSLESS,
    HIGH,
    STANDARD
}

/**
 * Unified relational domain models linked by deterministic stable IDs so UI screens
 * can bind cleanly to either the local Room/MediaStore repository or any future remote API.
 */
data class Track(
    val id: String,
    val uriString: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumName: String,
    val albumArtistName: String,
    val genreId: String,
    val genreName: String,
    val year: Int,
    val trackNumber: Int,
    val discNumber: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val mimeType: String,
    val folderKey: String,
    val artworkPath: String?,
    val playCount: Int,
    val lastPlayedAtMs: Long,
    val dateAddedMs: Long,
    val dateModifiedMs: Long,
    val rating: Int,
    val customTags: List<String>,
    val isPinned: Boolean,
    val isFavorite: Boolean,
    val isPrivate: Boolean,
    val qualityBadge: AudioQualityBadge
)

data class Artist(
    val id: String,
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val primaryArtworkPath: String?,
    val isFollowed: Boolean,
    val totalPlayCount: Int
)

data class Album(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val genreName: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationMs: Long,
    val discCount: Int,
    val qualityBadge: AudioQualityBadge,
    val artworkPath: String?
)

data class Genre(
    val id: String,
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val primaryArtworkPath: String?,
    val accentSeed: Int
)

enum class SmartPlaylistRuleType {
    MOST_PLAYED,
    RECENTLY_ADDED,
    NOT_PLAYED_LATELY,
    HIGH_RATED,
    BY_GENRE,
    BY_YEAR_RANGE,
    BY_TAG,
    LONG_TRACKS
}

data class SmartPlaylistRule(
    val type: SmartPlaylistRuleType,
    val textParam: String = "",
    val minNumber: Int = 0,
    val maxNumber: Int = 0,
    val limit: Int = 50
) {
    fun encode(): String = "${type.name}|$textParam|$minNumber|$maxNumber|$limit"

    companion object {
        fun decode(raw: String): SmartPlaylistRule? {
            if (raw.isBlank()) return null
            val parts = raw.split('|')
            val type = SmartPlaylistRuleType.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: return null
            return SmartPlaylistRule(
                type = type,
                textParam = parts.getOrNull(1).orEmpty(),
                minNumber = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                maxNumber = parts.getOrNull(3)?.toIntOrNull() ?: 0,
                limit = (parts.getOrNull(4)?.toIntOrNull() ?: 50).coerceIn(5, 500)
            )
        }
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val coverPath: String?,
    val collageArtworkPaths: List<String>,
    val isSmart: Boolean,
    val smartRule: SmartPlaylistRule?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

data class ArtistDetail(
    val artist: Artist,
    val topTracks: List<Track>,
    val latestAlbum: Album?,
    val albums: List<Album>,
    val singlesAndEps: List<Album>,
    val appearsOn: List<Album>,
    val similarArtists: List<Artist>,
    val totalDurationMs: Long
)

data class AlbumDetail(
    val album: Album,
    val tracksByDisc: Map<Int, List<Track>>,
    val moreByArtist: List<Album>
)

data class GenreDetail(
    val genre: Genre,
    val tracks: List<Track>,
    val albums: List<Album>,
    val artists: List<Artist>
)

data class TrackDuplicateGroup(
    val signature: String,
    val displayTitle: String,
    val tracks: List<Track>,
    val reclaimableBytes: Long
)

data class MusicStatsSummary(
    val todayListenedMs: Long,
    val weekListenedMs: Long,
    val monthListenedMs: Long,
    val totalListenedMs: Long,
    val totalPlays: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val topTracks: List<Pair<Track, Int>>,
    val topArtists: List<Pair<Artist, Int>>,
    val topAlbums: List<Pair<Album, Int>>,
    val topGenres: List<Pair<String, Int>>
)

data class MusicSearchResults(
    val query: String,
    val topTrack: Track?,
    val topArtist: Artist?,
    val topAlbum: Album?,
    val tracks: List<Track>,
    val artists: List<Artist>,
    val albums: List<Album>,
    val playlists: List<Playlist>,
    val genres: List<Genre>
)

object MusicIdGenerator {
    const val UNKNOWN_ARTIST = "Unknown Artist"
    const val UNKNOWN_ALBUM = "Single & Unsorted"
    const val UNKNOWN_GENRE = "Other"

    fun artistId(artistName: String): String {
        val norm = normalizeName(artistName, UNKNOWN_ARTIST)
        return "artist::${norm.lowercase(Locale.US)}"
    }

    fun albumId(albumName: String, artistName: String): String {
        val normAlbum = normalizeName(albumName, UNKNOWN_ALBUM)
        val normArtist = normalizeName(artistName, UNKNOWN_ARTIST)
        return "album::${normArtist.lowercase(Locale.US)}::${normAlbum.lowercase(Locale.US)}"
    }

    fun genreId(genreName: String): String {
        val norm = normalizeName(genreName, UNKNOWN_GENRE)
        return "genre::${norm.lowercase(Locale.US)}"
    }

    fun normalizeName(raw: String?, fallback: String): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned.equals("<unknown>", ignoreCase = true) || cleaned.equals("unknown", ignoreCase = true)) {
            return fallback
        }
        return cleaned
    }

    fun classifyAudioQuality(
        mimeType: String,
        title: String,
        bitrateKbps: Int,
        sampleRateHz: Int
    ): AudioQualityBadge {
        val lowerMime = mimeType.lowercase(Locale.US)
        val lowerTitle = title.lowercase(Locale.US)
        val isLosslessFormat = lowerMime.contains("flac") ||
            lowerMime.contains("alac") ||
            lowerMime.contains("wav") ||
            lowerMime.contains("aiff") ||
            lowerTitle.endsWith(".flac") ||
            lowerTitle.endsWith(".wav") ||
            lowerTitle.endsWith(".alac") ||
            lowerTitle.endsWith(".aiff") ||
            lowerTitle.endsWith(".dsf")
        return when {
            isLosslessFormat && (sampleRateHz >= 88_200 || bitrateKbps >= 1_400) -> AudioQualityBadge.HI_RES
            isLosslessFormat || bitrateKbps >= 700 -> AudioQualityBadge.LOSSLESS
            bitrateKbps >= 256 -> AudioQualityBadge.HIGH
            else -> AudioQualityBadge.STANDARD
        }
    }
}
