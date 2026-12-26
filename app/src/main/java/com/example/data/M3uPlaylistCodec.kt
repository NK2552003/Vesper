package com.example.data

import java.net.URLDecoder
import java.util.Locale

data class ParsedM3uPlaylist(
    val name: String?,
    val matchedTrackUris: List<String>,
    val unmatchedEntries: List<String>
)

/**
 * Pure M3U / M3U8 playlist serializer and parser supporting `#EXTM3U`, `#PLAYLIST`,
 * `#EXTINF`, exact URI matches, decoded path suffix matches, and title/filename fallback.
 */
object M3uPlaylistCodec {

    fun exportToM3u(playlistName: String, tracks: List<Track>): String {
        val sb = StringBuilder()
        sb.append("#EXTM3U\n")
        if (playlistName.isNotBlank()) {
            sb.append("#PLAYLIST:").append(playlistName.replace("\n", " ").trim()).append('\n')
        }
        tracks.forEach { track ->
            val durationSec = (track.durationMs / 1_000L).coerceAtLeast(-1L)
            val artistLabel = track.artistName.takeIf { it != MusicIdGenerator.UNKNOWN_ARTIST }.orEmpty()
            val displayLabel = if (artistLabel.isNotBlank()) {
                "$artistLabel - ${track.title}"
            } else {
                track.title
            }.replace("\n", " ").trim()
            sb.append("#EXTINF:").append(durationSec).append(',').append(displayLabel).append('\n')
            sb.append(track.uriString).append('\n')
        }
        return sb.toString()
    }

    fun parseM3u(rawText: String, indexedTracks: List<Track>): ParsedM3uPlaylist {
        val byExactUri = indexedTracks.associateBy { it.uriString }
        val byFileName = indexedTracks.associateBy { extractNormalizedTail(it.uriString) }
        val byTitle = indexedTracks.associateBy { normalizeTitleKey(it.title) }

        var parsedName: String? = null
        var pendingExtInfTitle: String? = null
        val matched = linkedSetOf<String>()
        val unmatched = mutableListOf<String>()

        rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                when {
                    line.startsWith("#PLAYLIST:", ignoreCase = true) -> {
                        parsedName = line.substringAfter(':').trim().takeIf { it.isNotBlank() }
                    }
                    line.startsWith("#EXTINF:", ignoreCase = true) -> {
                        pendingExtInfTitle = line.substringAfter(',', "").trim().takeIf { it.isNotBlank() }
                    }
                    line.startsWith("#") -> {
                        // Ignore other directives/comments
                    }
                    else -> {
                        val found = resolveTrack(
                            entry = line,
                            extInfTitle = pendingExtInfTitle,
                            byExactUri = byExactUri,
                            byFileName = byFileName,
                            byTitle = byTitle
                        )
                        if (found != null) {
                            matched.add(found.uriString)
                        } else {
                            unmatched.add(line)
                        }
                        pendingExtInfTitle = null
                    }
                }
            }

        return ParsedM3uPlaylist(
            name = parsedName,
            matchedTrackUris = matched.toList(),
            unmatchedEntries = unmatched
        )
    }

    private fun resolveTrack(
        entry: String,
        extInfTitle: String?,
        byExactUri: Map<String, Track>,
        byFileName: Map<String, Track>,
        byTitle: Map<String, Track>
    ): Track? {
        byExactUri[entry]?.let { return it }

        val entryTail = extractNormalizedTail(entry)
        if (entryTail.isNotBlank()) {
            byFileName[entryTail]?.let { return it }
            val stem = entryTail.substringBeforeLast('.')
            byTitle[normalizeTitleKey(stem)]?.let { return it }
        }

        if (!extInfTitle.isNullOrBlank()) {
            val cleanedTitle = extInfTitle.substringAfter(" - ", extInfTitle)
            byTitle[normalizeTitleKey(cleanedTitle)]?.let { return it }
            byTitle[normalizeTitleKey(extInfTitle)]?.let { return it }
        }
        return null
    }

    private fun extractNormalizedTail(rawPath: String): String {
        val decoded = runCatching { URLDecoder.decode(rawPath, "UTF-8") }.getOrDefault(rawPath)
        return decoded.replace('\\', '/')
            .substringBefore('?')
            .substringAfterLast('/')
            .substringAfterLast(':')
            .trim()
            .lowercase(Locale.US)
    }

    private fun normalizeTitleKey(raw: String): String {
        return raw.trim()
            .substringBeforeLast('.')
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\p{L}]+"), " ")
            .trim()
    }
}
