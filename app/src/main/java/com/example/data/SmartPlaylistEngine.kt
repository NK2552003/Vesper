package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

data class BuiltInSmartPlaylistSpec(
    val id: String,
    val name: String,
    val description: String,
    val rule: SmartPlaylistRule
)

data class GeneratedMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>,
    val artworkPaths: List<String>
)

/**
 * Pure, deterministic engines for Smart Playlists, Discovery mixes ("Play Similar", Daily Mix,
 * Mood/Activity mixes, Surprise Me), Duplicate Finder, Listening Stats & Streaks, and
 * typo-tolerant fuzzy music search.
 */
object SmartPlaylistEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun builtInSmartPlaylists(): List<BuiltInSmartPlaylistSpec> = listOf(
        BuiltInSmartPlaylistSpec(
            id = "smart::most_played",
            name = "Most Played",
            description = "Your highest-rotation tracks",
            rule = SmartPlaylistRule(type = SmartPlaylistRuleType.MOST_PLAYED, minNumber = 1, limit = 50)
        ),
        BuiltInSmartPlaylistSpec(
            id = "smart::recently_added",
            name = "Recently Added",
            description = "Newest additions to your library",
            rule = SmartPlaylistRule(type = SmartPlaylistRuleType.RECENTLY_ADDED, limit = 50)
        ),
        BuiltInSmartPlaylistSpec(
            id = "smart::not_played_lately",
            name = "Forgotten Gems",
            description = "Great tracks you haven't spun in 30+ days",
            rule = SmartPlaylistRule(type = SmartPlaylistRuleType.NOT_PLAYED_LATELY, minNumber = 30, limit = 40)
        ),
        BuiltInSmartPlaylistSpec(
            id = "smart::high_rated",
            name = "Top Rated",
            description = "Tracks rated 4 stars & up or Loved",
            rule = SmartPlaylistRule(type = SmartPlaylistRuleType.HIGH_RATED, minNumber = 4, limit = 50)
        )
    )

    fun evaluateRule(
        rule: SmartPlaylistRule,
        tracks: List<Track>,
        nowMs: Long = System.currentTimeMillis()
    ): List<Track> {
        val limit = rule.limit.coerceIn(5, 500)
        val result = when (rule.type) {
            SmartPlaylistRuleType.MOST_PLAYED -> {
                val minPlays = rule.minNumber.coerceAtLeast(1)
                tracks.filter { it.playCount >= minPlays }
                    .sortedWith(
                        compareByDescending<Track> { it.playCount }
                            .thenByDescending { it.lastPlayedAtMs }
                            .thenBy { it.title.lowercase(Locale.US) }
                    )
            }
            SmartPlaylistRuleType.RECENTLY_ADDED -> {
                tracks.sortedWith(
                    compareByDescending<Track> { maxOf(it.dateAddedMs, it.dateModifiedMs) }
                        .thenBy { it.title.lowercase(Locale.US) }
                )
            }
            SmartPlaylistRuleType.NOT_PLAYED_LATELY -> {
                val staleDays = rule.minNumber.coerceAtLeast(7)
                val cutoffMs = nowMs - staleDays * DAY_MS
                tracks.filter { it.lastPlayedAtMs == 0L || it.lastPlayedAtMs < cutoffMs }
                    .sortedWith(
                        compareBy<Track> { it.lastPlayedAtMs }
                            .thenByDescending { it.rating }
                            .thenBy { it.title.lowercase(Locale.US) }
                    )
            }
            SmartPlaylistRuleType.HIGH_RATED -> {
                val minStars = rule.minNumber.coerceIn(1, 5)
                tracks.filter { it.rating >= minStars || (minStars <= 4 && it.isFavorite) }
                    .sortedWith(
                        compareByDescending<Track> { it.rating }
                            .thenByDescending { if (it.isFavorite) 1 else 0 }
                            .thenByDescending { it.playCount }
                    )
            }
            SmartPlaylistRuleType.BY_GENRE -> {
                val target = rule.textParam.trim().lowercase(Locale.US)
                if (target.isEmpty()) emptyList()
                else tracks.filter { it.genreName.lowercase(Locale.US).contains(target) }
                    .sortedWith(compareByDescending<Track> { it.playCount }.thenBy { it.title.lowercase(Locale.US) })
            }
            SmartPlaylistRuleType.BY_YEAR_RANGE -> {
                val minY = rule.minNumber.takeIf { it > 0 } ?: 1900
                val maxY = rule.maxNumber.takeIf { it >= minY } ?: 2100
                tracks.filter { it.year in minY..maxY }
                    .sortedWith(compareByDescending<Track> { it.year }.thenBy { it.albumName.lowercase(Locale.US) })
            }
            SmartPlaylistRuleType.BY_TAG -> {
                val target = rule.textParam.trim().lowercase(Locale.US)
                if (target.isEmpty()) emptyList()
                else tracks.filter { t -> t.customTags.any { it.equals(target, ignoreCase = true) } }
                    .sortedBy { it.title.lowercase(Locale.US) }
            }
            SmartPlaylistRuleType.LONG_TRACKS -> {
                val minMinutes = rule.minNumber.coerceAtLeast(5)
                val minMs = minMinutes * 60_000L
                tracks.filter { it.durationMs >= minMs }
                    .sortedByDescending { it.durationMs }
            }
        }
        return result.take(limit)
    }

    // --- On-Device Discovery (Zero Server Required) ---

    fun buildSimilarTracks(
        seed: Track,
        allTracks: List<Track>,
        limit: Int = 25
    ): List<Track> {
        val candidates = allTracks.filterNot { it.uriString == seed.uriString }
        if (candidates.isEmpty()) return emptyList()
        val seedTags = seed.customTags.map { it.lowercase(Locale.US) }.toSet()

        return candidates.map { candidate ->
            var score = 0
            if (candidate.artistId == seed.artistId && seed.artistName != MusicIdGenerator.UNKNOWN_ARTIST) score += 50
            if (candidate.genreId == seed.genreId && seed.genreName != MusicIdGenerator.UNKNOWN_GENRE) score += 35
            if (candidate.albumId == seed.albumId && seed.albumName != MusicIdGenerator.UNKNOWN_ALBUM) score += 15
            if (seed.year > 0 && candidate.year > 0 && abs(seed.year - candidate.year) <= 4) score += 14
            if (seedTags.isNotEmpty()) {
                val overlap = candidate.customTags.count { it.lowercase(Locale.US) in seedTags }
                score += overlap * 20
            }
            if (seed.durationMs > 0L && candidate.durationMs > 0L) {
                val diffSec = abs(seed.durationMs - candidate.durationMs) / 1_000L
                if (diffSec <= 45L) score += 8
            }
            if (candidate.isFavorite) score += 6
            score += min(candidate.playCount, 10)
            candidate to score
        }.sortedWith(
            compareByDescending<Pair<Track, Int>> { it.second }
                .thenBy { it.first.title.lowercase(Locale.US) }
        ).take(limit).map { it.first }
    }

    fun buildDailyMix(
        tracks: List<Track>,
        daySeed: Long = System.currentTimeMillis() / DAY_MS,
        limit: Int = 25
    ): GeneratedMix? {
        if (tracks.isEmpty()) return null
        val rng = Random(daySeed)
        val favoritesAndTop = tracks
            .filter { it.isFavorite || it.playCount > 0 || it.rating >= 4 }
            .sortedByDescending { it.playCount * 2 + it.rating + if (it.isFavorite) 5 else 0 }
        val freshDiscoveries = tracks
            .filter { it.playCount == 0 && !it.isFavorite }
            .shuffled(rng)

        val picked = linkedSetOf<Track>()
        favoritesAndTop.take((limit * 0.65).toInt().coerceAtLeast(1))
            .shuffled(rng)
            .forEach { picked.add(it) }
        freshDiscoveries.forEach {
            if (picked.size < limit) picked.add(it)
        }
        tracks.shuffled(rng).forEach {
            if (picked.size < limit) picked.add(it)
        }

        val finalTracks = picked.toList().take(limit)
        val topArtistNames = finalTracks
            .map { it.artistName }
            .filter { it != MusicIdGenerator.UNKNOWN_ARTIST }
            .distinct()
            .take(3)
        val subtitle = if (topArtistNames.isNotEmpty()) {
            topArtistNames.joinToString(", ")
        } else {
            "${finalTracks.size} hand-picked tracks from your library"
        }
        return GeneratedMix(
            id = "mix::daily::$daySeed",
            title = "Daily Mix",
            subtitle = subtitle,
            tracks = finalTracks,
            artworkPaths = finalTracks.mapNotNull { it.artworkPath }.distinct().take(4)
        )
    }

    fun buildMoodMixes(tracks: List<Track>): List<GeneratedMix> {
        if (tracks.isEmpty()) return emptyList()
        val mixes = mutableListOf<GeneratedMix>()

        // Group by top genres first
        tracks.groupBy { it.genreName }
            .filterKeys { it != MusicIdGenerator.UNKNOWN_GENRE }
            .entries
            .sortedByDescending { it.value.size }
            .take(4)
            .forEach { (genre, list) ->
                if (list.size >= 2) {
                    val ordered = list.sortedByDescending { it.playCount }
                    mixes.add(
                        GeneratedMix(
                            id = "mix::genre::${genre.lowercase(Locale.US)}",
                            title = "$genre Mix",
                            subtitle = "${ordered.size} tracks • Your $genre favorites",
                            tracks = ordered.take(30),
                            artworkPaths = ordered.mapNotNull { it.artworkPath }.distinct().take(4)
                        )
                    )
                }
            }

        // Add Hi-Res / Lossless Audiophile mix when lossless tracks exist
        val audiophile = tracks.filter {
            it.qualityBadge == AudioQualityBadge.HI_RES || it.qualityBadge == AudioQualityBadge.LOSSLESS
        }
        if (audiophile.size >= 2) {
            mixes.add(
                GeneratedMix(
                    id = "mix::audiophile",
                    title = "Lossless Lounge",
                    subtitle = "${audiophile.size} studio-quality tracks",
                    tracks = audiophile.take(30),
                    artworkPaths = audiophile.mapNotNull { it.artworkPath }.distinct().take(4)
                )
            )
        }

        // Deep Focus / Long Sessions mix
        val deepFocus = tracks.filter { it.durationMs >= 4L * 60_000L }.sortedByDescending { it.durationMs }
        if (deepFocus.size >= 2) {
            mixes.add(
                GeneratedMix(
                    id = "mix::deep_focus",
                    title = "Deep Focus",
                    subtitle = "${deepFocus.size} extended tracks",
                    tracks = deepFocus.take(30),
                    artworkPaths = deepFocus.mapNotNull { it.artworkPath }.distinct().take(4)
                )
            )
        }

        return mixes
    }

    fun surpriseMeQueue(
        tracks: List<Track>,
        seed: Long = System.currentTimeMillis(),
        limit: Int = 30
    ): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        return tracks.shuffled(Random(seed)).take(limit)
    }

    // --- Duplicate Finder ---

    fun findDuplicates(tracks: List<Track>): List<TrackDuplicateGroup> {
        if (tracks.size < 2) return emptyList()
        return tracks.groupBy { duplicateSignature(it) }
            .filterValues { it.size >= 2 }
            .map { (sig, group) ->
                val sorted = group.sortedWith(
                    compareByDescending<Track> { it.bitrateKbps }
                        .thenByDescending { it.sizeBytes }
                )
                val reclaimable = sorted.drop(1).sumOf { it.sizeBytes.coerceAtLeast(0L) }
                TrackDuplicateGroup(
                    signature = sig,
                    displayTitle = sorted.first().title,
                    tracks = sorted,
                    reclaimableBytes = reclaimable
                )
            }
            .sortedByDescending { it.reclaimableBytes }
    }

    private fun duplicateSignature(track: Track): String {
        val normTitle = normalizeSearchText(track.title.substringBeforeLast('.'))
        val normArtist = normalizeSearchText(track.artistName)
        val durationBucket = (track.durationMs / 3_000L).coerceAtLeast(0L)
        return "$normTitle::$normArtist::$durationBucket"
    }

    // --- Listening Stats & Streaks ---

    fun computeStats(
        events: List<ListeningEventEntity>,
        tracks: List<Track>,
        artists: List<Artist>,
        albums: List<Album>,
        nowMs: Long = System.currentTimeMillis()
    ): MusicStatsSummary {
        val todayStartMs = startOfDayMs(nowMs)
        val weekStartMs = nowMs - 7L * DAY_MS
        val monthStartMs = nowMs - 30L * DAY_MS

        var todayMs = 0L
        var weekMs = 0L
        var monthMs = 0L
        var totalMs = 0L

        val dayBuckets = hashSetOf<Long>()
        val eventPlaysByTrack = linkedMapOf<String, Int>()
        val eventPlaysByArtist = linkedMapOf<String, Int>()
        val eventPlaysByAlbum = linkedMapOf<String, Int>()
        val eventPlaysByGenre = linkedMapOf<String, Int>()

        for (event in events) {
            val dur = event.listenedMs.coerceAtLeast(0L)
            totalMs += dur
            if (event.playedAtMs >= todayStartMs) todayMs += dur
            if (event.playedAtMs >= weekStartMs) weekMs += dur
            if (event.playedAtMs >= monthStartMs) monthMs += dur
            if (event.playedAtMs > 0L) {
                dayBuckets.add(dayIndex(event.playedAtMs))
            }
            eventPlaysByTrack[event.trackUri] = (eventPlaysByTrack[event.trackUri] ?: 0) + 1
            if (event.artistId.isNotBlank()) {
                eventPlaysByArtist[event.artistId] = (eventPlaysByArtist[event.artistId] ?: 0) + 1
            } else if (event.artistName.isNotBlank()) {
                val aid = MusicIdGenerator.artistId(event.artistName)
                eventPlaysByArtist[aid] = (eventPlaysByArtist[aid] ?: 0) + 1
            }
            if (event.albumId.isNotBlank()) {
                eventPlaysByAlbum[event.albumId] = (eventPlaysByAlbum[event.albumId] ?: 0) + 1
            } else if (event.albumName.isNotBlank()) {
                val alid = MusicIdGenerator.albumId(event.albumName, event.artistName)
                eventPlaysByAlbum[alid] = (eventPlaysByAlbum[alid] ?: 0) + 1
            }
            if (event.genreName.isNotBlank()) {
                val g = MusicIdGenerator.normalizeName(event.genreName, MusicIdGenerator.UNKNOWN_GENRE)
                eventPlaysByGenre[g] = (eventPlaysByGenre[g] ?: 0) + 1
            }
        }

        val (currentStreak, longestStreak) = computeDayStreaks(dayBuckets, dayIndex(nowMs))

        val trackByUri = tracks.associateBy { it.uriString }
        val topTracks = if (eventPlaysByTrack.isNotEmpty()) {
            eventPlaysByTrack.entries
                .mapNotNull { (uri, count) -> trackByUri[uri]?.let { it to maxOf(count, it.playCount) } }
                .sortedByDescending { it.second }
                .take(10)
        } else {
            tracks.filter { it.playCount > 0 }
                .sortedByDescending { it.playCount }
                .take(10)
                .map { it to it.playCount }
        }

        val artistById = artists.associateBy { it.id }
        val topArtists = if (eventPlaysByArtist.isNotEmpty()) {
            eventPlaysByArtist.entries
                .mapNotNull { (id, count) -> artistById[id]?.let { it to maxOf(count, it.totalPlayCount) } }
                .sortedByDescending { it.second }
                .take(10)
        } else {
            artists.filter { it.totalPlayCount > 0 }
                .sortedByDescending { it.totalPlayCount }
                .take(10)
                .map { it to it.totalPlayCount }
        }

        val albumById = albums.associateBy { it.id }
        val topAlbums = eventPlaysByAlbum.entries
            .mapNotNull { (id, count) -> albumById[id]?.let { it to count } }
            .sortedByDescending { it.second }
            .take(10)

        val topGenres = if (eventPlaysByGenre.isNotEmpty()) {
            eventPlaysByGenre.entries
                .sortedByDescending { it.value }
                .take(8)
                .map { it.key to it.value }
        } else {
            tracks.filter { it.playCount > 0 }
                .groupBy { it.genreName }
                .map { (genre, list) -> genre to list.sumOf { it.playCount } }
                .sortedByDescending { it.second }
                .take(8)
        }

        val totalPlays = maxOf(events.size, tracks.sumOf { it.playCount })
        return MusicStatsSummary(
            todayListenedMs = todayMs,
            weekListenedMs = weekMs,
            monthListenedMs = monthMs,
            totalListenedMs = totalMs,
            totalPlays = totalPlays,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            topTracks = topTracks,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topGenres = topGenres
        )
    }

    private fun computeDayStreaks(days: Set<Long>, todayIdx: Long): Pair<Int, Int> {
        if (days.isEmpty()) return 0 to 0
        val sorted = days.sorted()
        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1L) {
                run++
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }
        val anchor = when {
            todayIdx in days -> todayIdx
            (todayIdx - 1L) in days -> todayIdx - 1L
            else -> return 0 to longest
        }
        var current = 0
        var cursor = anchor
        while (cursor in days) {
            current++
            cursor--
        }
        return current to longest
    }

    private fun startOfDayMs(epochMs: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun dayIndex(epochMs: Long): Long = startOfDayMs(epochMs) / DAY_MS

    // --- Instant Typo-Tolerant Fuzzy Search ---

    fun search(
        query: String,
        tracks: List<Track>,
        artists: List<Artist>,
        albums: List<Album>,
        playlists: List<Playlist>,
        genres: List<Genre>
    ): MusicSearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return MusicSearchResults(
                query = "",
                topTrack = null,
                topArtist = null,
                topAlbum = null,
                tracks = emptyList(),
                artists = emptyList(),
                albums = emptyList(),
                playlists = emptyList(),
                genres = emptyList()
            )
        }
        val normQuery = normalizeSearchText(trimmed)

        val scoredTracks = tracks.mapNotNull { track ->
            val score = maxOf(
                fuzzyScore(normQuery, track.title),
                (fuzzyScore(normQuery, track.artistName) * 0.85f).toInt(),
                (fuzzyScore(normQuery, track.albumName) * 0.75f).toInt(),
                (fuzzyScore(normQuery, track.genreName) * 0.65f).toInt(),
                track.customTags.maxOfOrNull { (fuzzyScore(normQuery, it) * 0.8f).toInt() } ?: 0
            )
            if (score > 0) track to score else null
        }.sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenByDescending { it.first.playCount })

        val scoredArtists = artists.mapNotNull { artist ->
            val score = fuzzyScore(normQuery, artist.name)
            if (score > 0) artist to score else null
        }.sortedWith(compareByDescending<Pair<Artist, Int>> { it.second }.thenByDescending { it.first.totalPlayCount })

        val scoredAlbums = albums.mapNotNull { album ->
            val score = maxOf(
                fuzzyScore(normQuery, album.title),
                (fuzzyScore(normQuery, album.artistName) * 0.85f).toInt()
            )
            if (score > 0) album to score else null
        }.sortedWith(compareByDescending<Pair<Album, Int>> { it.second }.thenByDescending { it.first.year })

        val scoredPlaylists = playlists.mapNotNull { playlist ->
            val score = maxOf(
                fuzzyScore(normQuery, playlist.name),
                (fuzzyScore(normQuery, playlist.description) * 0.6f).toInt()
            )
            if (score > 0) playlist to score else null
        }.sortedByDescending { it.second }

        val scoredGenres = genres.mapNotNull { genre ->
            val score = fuzzyScore(normQuery, genre.name)
            if (score > 0) genre to score else null
        }.sortedByDescending { it.second }

        return MusicSearchResults(
            query = trimmed,
            topTrack = scoredTracks.firstOrNull()?.first,
            topArtist = scoredArtists.firstOrNull()?.first,
            topAlbum = scoredAlbums.firstOrNull()?.first,
            tracks = scoredTracks.map { it.first },
            artists = scoredArtists.map { it.first },
            albums = scoredAlbums.map { it.first },
            playlists = scoredPlaylists.map { it.first },
            genres = scoredGenres.map { it.first }
        )
    }

    internal fun fuzzyScore(normQuery: String, candidateRaw: String): Int {
        if (normQuery.isEmpty() || candidateRaw.isBlank()) return 0
        val candidate = normalizeSearchText(candidateRaw)
        if (candidate.isEmpty()) return 0

        if (candidate == normQuery) return 100
        if (candidate.startsWith(normQuery)) return 92
        if (candidate.contains(normQuery)) return 82

        val queryTokens = normQuery.split(' ').filter { it.isNotBlank() }
        val candTokens = candidate.split(' ').filter { it.isNotBlank() }
        if (queryTokens.isEmpty() || candTokens.isEmpty()) return 0

        var matchedScoreSum = 0
        for (qTok in queryTokens) {
            var bestTokenScore = 0
            for (cTok in candTokens) {
                val tokScore = when {
                    cTok == qTok -> 88
                    cTok.startsWith(qTok) -> 78
                    cTok.contains(qTok) -> 68
                    qTok.length >= 4 -> {
                        val maxDist = if (qTok.length >= 7) 2 else 1
                        val d = boundedLevenshtein(qTok, cTok.take(qTok.length + maxDist), maxDist)
                        if (d <= maxDist) 62 - d * 12 else 0
                    }
                    else -> 0
                }
                if (tokScore > bestTokenScore) bestTokenScore = tokScore
            }
            if (bestTokenScore == 0) return 0
            matchedScoreSum += bestTokenScore
        }
        return matchedScoreSum / queryTokens.size
    }

    private fun normalizeSearchText(raw: String): String {
        return raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\p{L}]+"), " ")
            .trim()
    }

    private fun boundedLevenshtein(a: String, b: String, maxDistance: Int): Int {
        if (abs(a.length - b.length) > maxDistance) return maxDistance + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
