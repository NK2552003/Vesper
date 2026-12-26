package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

data class AudiobookChapter(
    val index: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long
)

data class LyricSearchMatch(
    val track: Track,
    val matchedLine: String
)

/**
 * Local-first repository for Phase 3 More Content:
 * - Real RSS Podcasts (live XML fetch, Room persistence, offline episode download to app-private filesDir, resume progress)
 * - Internet Radio (open-access live streams + custom user stream URLs)
 * - Audiobooks (long-form audio detection, chapter generation, persistent bookmarks)
 * - Searchable Lyrics Cache (instant full-text search across cached LRC/embedded lyrics)
 */
class MoreContentRepository(
    private val appContext: Context,
    private val dao: MoreContentDao
) {
    val podcastShows: Flow<List<PodcastShowEntity>> = dao.observePodcastShows()
    val allEpisodes: Flow<List<PodcastEpisodeEntity>> = dao.observeAllEpisodes()
    val radioStations: Flow<List<RadioStationEntity>> = dao.observeRadioStations()
    val allBookmarks: Flow<List<AudiobookBookmarkEntity>> = dao.observeAllBookmarks()
    val lyricsCache: Flow<List<TrackLyricsCacheEntity>> = dao.observeLyricsCache()

    private val _downloadProgressByGuid = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgressByGuid: StateFlow<Map<String, Float>> = _downloadProgressByGuid.asStateFlow()

    fun observeEpisodesForShow(feedUrl: String): Flow<List<PodcastEpisodeEntity>> =
        dao.observeEpisodesForShow(feedUrl)

    fun observeBookmarksForTrack(trackUri: String): Flow<List<AudiobookBookmarkEntity>> =
        dao.observeBookmarksForTrack(trackUri)

    suspend fun ensureDefaultRadioStations() = withContext(Dispatchers.IO) {
        if (dao.radioStationCount() > 0) return@withContext
        val now = System.currentTimeMillis()
        dao.insertRadioStationsIgnore(defaultOpenRadioStations(now))
    }

    suspend fun addCustomRadioStation(
        name: String,
        streamUrl: String,
        genre: String
    ): Result<RadioStationEntity> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanUrl = streamUrl.trim()
        if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a station name"))
        if (!isValidHttpUrl(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// stream URL"))
        }
        val station = RadioStationEntity(
            id = "radio_${UUID.randomUUID()}",
            name = cleanName,
            streamUrl = cleanUrl,
            genre = genre.trim().ifBlank { "Custom Stream" },
            country = "",
            isFavorite = false,
            isBuiltIn = false,
            addedAtMs = System.currentTimeMillis(),
            lastPlayedAtMs = 0L
        )
        dao.upsertRadioStation(station)
        Result.success(station)
    }

    suspend fun toggleRadioFavorite(station: RadioStationEntity) = withContext(Dispatchers.IO) {
        dao.setRadioFavorite(station.id, !station.isFavorite)
    }

    suspend fun markRadioPlayed(stationId: String) = withContext(Dispatchers.IO) {
        dao.markRadioPlayed(stationId, System.currentTimeMillis())
    }

    suspend fun deleteRadioStation(stationId: String) = withContext(Dispatchers.IO) {
        dao.deleteRadioStation(stationId)
    }

    // --- RSS Podcasts ---

    suspend fun subscribeOrRefreshPodcast(rawFeedUrl: String): Result<PodcastShowEntity> = withContext(Dispatchers.IO) {
        val cleanUrl = rawFeedUrl.trim()
        if (!isValidHttpUrl(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// RSS feed URL"))
        }
        val xml = runCatching { fetchTextOverHttp(cleanUrl) }
            .getOrElse { err ->
                return@withContext Result.failure(
                    IllegalStateException("Could not reach RSS feed: ${err.message ?: "network error"}")
                )
            }
        val parsed = RssPodcastParser.parse(cleanUrl, xml)
            ?: return@withContext Result.failure(IllegalArgumentException("No valid RSS podcast feed found at that URL"))

        val existing = dao.getPodcastShow(cleanUrl)
        val now = System.currentTimeMillis()
        val show = PodcastShowEntity(
            feedUrl = cleanUrl,
            title = parsed.title,
            author = parsed.author,
            description = parsed.description,
            artworkUrl = parsed.artworkUrl ?: existing?.artworkUrl,
            lastRefreshedAtMs = now,
            subscribedAtMs = existing?.subscribedAtMs ?: now
        )
        dao.upsertPodcastShow(show)

        val entities = parsed.episodes.take(100).map { ep ->
            PodcastEpisodeEntity(
                guid = ep.guid,
                feedUrl = cleanUrl,
                title = ep.title,
                description = ep.description,
                audioUrl = ep.audioUrl,
                publishedAtMs = ep.publishedAtMs,
                durationMs = ep.durationMs
            )
        }
        dao.insertEpisodesIgnore(entities)
        entities.forEach { ep ->
            dao.updateEpisodeMetadata(
                guid = ep.guid,
                title = ep.title,
                description = ep.description,
                audioUrl = ep.audioUrl,
                publishedAtMs = ep.publishedAtMs,
                durationMs = ep.durationMs
            )
        }
        Result.success(show)
    }

    suspend fun unsubscribePodcast(feedUrl: String) = withContext(Dispatchers.IO) {
        // Delete any downloaded episode files belonging to this show before removing DB rows
        val dir = podcastDownloadsDir()
        val prefix = sha256Short(feedUrl)
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix)) {
                runCatching { file.delete() }
            }
        }
        dao.deletePodcastShow(feedUrl)
    }

    suspend fun downloadEpisode(episode: PodcastEpisodeEntity): Result<File> = withContext(Dispatchers.IO) {
        if (!isValidHttpUrl(episode.audioUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid episode audio URL"))
        }
        val dir = podcastDownloadsDir().apply { mkdirs() }
        val ext = guessAudioExtension(episode.audioUrl)
        val fileName = "${sha256Short(episode.feedUrl)}_${sha256Short(episode.guid)}.$ext"
        val target = File(dir, fileName)
        val temp = File(dir, "$fileName.part")

        _downloadProgressByGuid.update { it + (episode.guid to 0.02f) }
        try {
            val conn = openConnectionWithRedirects(episode.audioUrl)
            val total = conn.contentLengthLong.coerceAtLeast(0L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastEmit = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 120L) {
                            lastEmit = now
                            val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0.02f, 0.99f) else 0.5f
                            _downloadProgressByGuid.update { it + (episode.guid to frac) }
                        }
                    }
                    output.flush()
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            dao.updateEpisodeDownload(
                guid = episode.guid,
                localPath = target.absolutePath,
                downloadedBytes = downloaded,
                totalBytes = maxOf(total, downloaded)
            )
            _downloadProgressByGuid.update { it - episode.guid }
            Result.success(target)
        } catch (err: Exception) {
            runCatching { temp.delete() }
            _downloadProgressByGuid.update { it - episode.guid }
            Result.failure(err)
        }
    }

    suspend fun removeEpisodeDownload(episode: PodcastEpisodeEntity) = withContext(Dispatchers.IO) {
        episode.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.updateEpisodeDownload(
            guid = episode.guid,
            localPath = null,
            downloadedBytes = 0L,
            totalBytes = 0L
        )
    }

    suspend fun updateEpisodeProgressBySource(
        sourceUri: String,
        positionMs: Long,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        val clean = sourceUri.removePrefix("file://")
        val episode = dao.findEpisodeBySource(sourceUri) ?: dao.findEpisodeBySource(clean) ?: return@withContext
        val effectiveDur = maxOf(durationMs, episode.durationMs)
        val completed = effectiveDur > 0L && positionMs >= (effectiveDur * 0.94).toLong()
        dao.updateEpisodeProgress(
            guid = episode.guid,
            positionMs = if (completed) 0L else positionMs.coerceAtLeast(0L),
            isPlayed = completed
        )
    }

    suspend fun markEpisodePlayed(guid: String, played: Boolean) = withContext(Dispatchers.IO) {
        dao.updateEpisodeProgress(guid = guid, positionMs = 0L, isPlayed = played)
    }

    // --- Audiobooks ---

    suspend fun addAudiobookBookmark(
        trackUri: String,
        positionMs: Long,
        label: String,
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        dao.insertBookmark(
            AudiobookBookmarkEntity(
                trackUri = trackUri,
                positionMs = positionMs.coerceAtLeast(0L),
                label = label.trim().ifBlank { "Bookmark" },
                note = note.trim(),
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAudiobookBookmark(bookmarkId: Long) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(bookmarkId)
    }

    // --- Lyrics Search Cache ---

    suspend fun cacheTrackLyrics(trackUri: String, plainText: String) = withContext(Dispatchers.IO) {
        val clean = plainText.trim()
        if (trackUri.isBlank() || clean.isBlank()) return@withContext
        dao.upsertLyricsCache(
            TrackLyricsCacheEntity(
                trackUri = trackUri,
                plainText = clean,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun podcastDownloadsDir(): File = File(appContext.filesDir, "podcasts")

    private fun fetchTextOverHttp(urlString: String): String {
        val conn = openConnectionWithRedirects(urlString)
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun openConnectionWithRedirects(initialUrl: String): HttpURLConnection {
        var current = initialUrl
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "VesperMediaPlayer/1.0 (Android)")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Empty redirect location")
                current = URL(URL(current), loc).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                throw IllegalStateException("HTTP $code")
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    companion object {
        const val AUDIOBOOK_MIN_DURATION_MS = 15L * 60_000L

        fun isValidHttpUrl(url: String): Boolean {
            val lower = url.trim().lowercase(Locale.US)
            return (lower.startsWith("http://") || lower.startsWith("https://")) && lower.length > 10
        }

        fun detectAudiobooks(tracks: List<Track>): List<Track> {
            return tracks.filter { t ->
                t.durationMs >= AUDIOBOOK_MIN_DURATION_MS ||
                    t.genreName.contains("audiobook", ignoreCase = true) ||
                    t.genreName.contains("spoken", ignoreCase = true) ||
                    t.genreName.contains("book", ignoreCase = true) ||
                    t.folderKey.contains("audiobook", ignoreCase = true) ||
                    t.folderKey.contains("books", ignoreCase = true)
            }.sortedByDescending { it.durationMs }
        }

        fun buildAudiobookChapters(durationMs: Long): List<AudiobookChapter> {
            if (durationMs <= 0L) return emptyList()
            val stepMs = when {
                durationMs >= 3L * 3_600_000L -> 30L * 60_000L
                durationMs >= 45L * 60_000L -> 15L * 60_000L
                else -> 5L * 60_000L
            }
            val chapters = mutableListOf<AudiobookChapter>()
            var start = 0L
            var idx = 1
            while (start < durationMs) {
                val end = minOf(start + stepMs, durationMs)
                chapters.add(
                    AudiobookChapter(
                        index = idx,
                        title = "Chapter $idx",
                        startMs = start,
                        endMs = end
                    )
                )
                start = end
                idx++
            }
            return chapters
        }

        private val LRC_TAG_REGEX = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]\s*""")

        fun searchCachedLyrics(
            query: String,
            tracks: List<Track>,
            cache: List<TrackLyricsCacheEntity>
        ): List<LyricSearchMatch> {
            val q = query.trim().lowercase(Locale.US)
            if (q.length < 2 || cache.isEmpty()) return emptyList()
            val trackByUri = tracks.associateBy { it.uriString }
            return cache.mapNotNull { entry ->
                val track = trackByUri[entry.trackUri] ?: return@mapNotNull null
                val matchingLine = entry.plainText.lineSequence()
                    .map { it.replace(LRC_TAG_REGEX, "").trim() }
                    .firstOrNull { it.isNotEmpty() && it.lowercase(Locale.US).contains(q) }
                    ?: return@mapNotNull null
                LyricSearchMatch(track = track, matchedLine = matchingLine)
            }.take(12)
        }

        fun defaultOpenRadioStations(nowMs: Long = System.currentTimeMillis()): List<RadioStationEntity> = listOf(
            RadioStationEntity(
                id = "builtin_somafm_groovesalad",
                name = "SomaFM Groove Salad",
                streamUrl = "https://ice2.somafm.com/groovesalad-128-mp3",
                genre = "Ambient • Downtempo",
                country = "USA",
                isFavorite = false,
                isBuiltIn = true,
                addedAtMs = nowMs - 4000L
            ),
            RadioStationEntity(
                id = "builtin_somafm_dronezone",
                name = "SomaFM Drone Zone",
                streamUrl = "https://ice2.somafm.com/dronezone-128-mp3",
                genre = "Atmospheric • Focus",
                country = "USA",
                isFavorite = false,
                isBuiltIn = true,
                addedAtMs = nowMs - 3000L
            ),
            RadioStationEntity(
                id = "builtin_radioparadise_main",
                name = "Radio Paradise Main Mix",
                streamUrl = "https://stream.radioparadise.com/aac-128",
                genre = "Eclectic • Listener-Supported",
                country = "USA",
                isFavorite = false,
                isBuiltIn = true,
                addedAtMs = nowMs - 2000L
            ),
            RadioStationEntity(
                id = "builtin_kexp_903",
                name = "KEXP 90.3 FM Seattle",
                streamUrl = "https://kexp-mp3-128.streamguys1.com/kexp128.mp3",
                genre = "Indie • Alternative",
                country = "USA",
                isFavorite = false,
                isBuiltIn = true,
                addedAtMs = nowMs - 1000L
            )
        )

        private fun guessAudioExtension(url: String): String {
            val path = url.substringBefore('?').lowercase(Locale.US)
            return when {
                path.endsWith(".m4a") -> "m4a"
                path.endsWith(".ogg") -> "ogg"
                path.endsWith(".opus") -> "opus"
                path.endsWith(".aac") -> "aac"
                else -> "mp3"
            }
        }

        private fun sha256Short(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return digest.take(8).joinToString("") { "%02x".format(it) }
        }
    }
}
