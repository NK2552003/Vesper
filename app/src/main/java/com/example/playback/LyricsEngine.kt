package com.example.playback

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class SongLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val sourceLabel: String = "LRC"
)

/**
 * Apple Music-grade lyrics engine supporting:
 * - Standard & extended LRC timestamps ([mm:ss.xx], [mm:ss.xxx], [mm:ss], multi-timestamp rows, [offset:ms])
 * - Auto-detection of sidecar `.lrc` files beside local audio tracks
 * - Embedded ID3v2 USLT / Vorbis LYRICS tag extraction from audio files
 * - Manual `.lrc` / `.txt` import via Storage Access Framework
 */
object LyricsEngine {

    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_REGEX = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val META_TAG_REGEX = Regex("""^\[(ar|ti|al|by|re|ve|length|tool|au|lr):.*]$""", RegexOption.IGNORE_CASE)

    fun parseLrc(rawText: String, sourceLabel: String = "LRC"): SongLyrics? {
        val cleaned = rawText.replace("\uFEFF", "").trim()
        if (cleaned.isEmpty()) return null

        var offsetMs = 0L
        val timedLines = mutableListOf<LyricLine>()
        val plainLines = mutableListOf<String>()

        cleaned.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            OFFSET_REGEX.find(line)?.let { match ->
                offsetMs = match.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }
            if (META_TAG_REGEX.matches(line)) return@forEach

            val matches = TIMESTAMP_REGEX.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val lyricBody = TIMESTAMP_REGEX.replace(line, "").trim()
                if (lyricBody.isNotEmpty()) {
                    matches.forEach { m ->
                        val minutes = m.groupValues[1].toLongOrNull() ?: 0L
                        val seconds = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracRaw = m.groupValues[3]
                        val millis = when (fracRaw.length) {
                            0 -> 0L
                            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                            else -> fracRaw.take(3).toLongOrNull() ?: 0L
                        }
                        val timeMs = (minutes * 60_000L + seconds * 1_000L + millis + offsetMs).coerceAtLeast(0L)
                        timedLines.add(LyricLine(timeMs = timeMs, text = lyricBody))
                    }
                }
            } else {
                plainLines.add(line)
            }
        }

        if (timedLines.isNotEmpty()) {
            return SongLyrics(
                lines = timedLines.sortedBy { it.timeMs },
                isSynced = true,
                sourceLabel = sourceLabel
            )
        }

        if (plainLines.isNotEmpty()) {
            return SongLyrics(
                lines = plainLines.mapIndexed { idx, text ->
                    LyricLine(timeMs = idx * 1_000L, text = text)
                },
                isSynced = false,
                sourceLabel = sourceLabel
            )
        }

        return null
    }

    /**
     * Binary-searches synced lyrics for the active line at [positionMs].
     * Returns -1 before the first lyric timestamp.
     */
    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (positionMs < lines.first().timeMs) return -1
        var low = 0
        var high = lines.lastIndex
        var result = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    fun formatTimestamp(timeMs: Long): String {
        val clamped = timeMs.coerceAtLeast(0L)
        val minutes = clamped / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val centis = (clamped % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
    }

    fun serializeToLrc(lyrics: SongLyrics): String {
        return if (lyrics.isSynced) {
            lyrics.lines.joinToString("\n") { line ->
                "${formatTimestamp(line.timeMs)}${line.text}"
            }
        } else {
            lyrics.lines.joinToString("\n") { it.text }
        }
    }

    fun applyOffset(lyrics: SongLyrics, offsetMs: Long): SongLyrics {
        if (!lyrics.isSynced || offsetMs == 0L) return lyrics
        return lyrics.copy(
            lines = lyrics.lines.map { line ->
                line.copy(timeMs = (line.timeMs + offsetMs).coerceAtLeast(0L))
            }.sortedBy { it.timeMs }
        )
    }

    private fun customLyricsFileFor(context: Context, uri: Uri): File {
        val dir = File(context.filesDir, "custom_lyrics").apply { mkdirs() }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uri.toString().toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return File(dir, "$digest.lrc")
    }

    suspend fun saveCustomLyrics(
        context: Context,
        uri: Uri,
        rawText: String
    ): SongLyrics? = withContext(Dispatchers.IO) {
        val file = customLyricsFileFor(context, uri)
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            runCatching { if (file.exists()) file.delete() }
            return@withContext null
        }
        val parsed = parseLrc(trimmed, sourceLabel = "Edited") ?: return@withContext null
        runCatching {
            file.writeText(trimmed, StandardCharsets.UTF_8)
        }
        parsed
    }

    suspend fun detectLyricsForMedia(
        context: Context,
        uri: Uri?,
        title: String
    ): SongLyrics? = withContext(Dispatchers.IO) {
        if (uri == null) return@withContext null

        // 0. Check user-edited custom lyrics stored in app-private storage first
        val customFile = customLyricsFileFor(context, uri)
        if (customFile.exists() && customFile.isFile && customFile.canRead()) {
            val parsed = runCatching {
                parseLrc(customFile.readText(StandardCharsets.UTF_8), sourceLabel = "Edited")
            }.getOrNull()
            if (parsed != null) return@withContext parsed
        }

        // 1. Check for sidecar .lrc / .txt file next to the local audio file
        val filePath = resolveLocalFilePath(context, uri)
        if (!filePath.isNullOrBlank()) {
            val audioFile = File(filePath)
            val parentDir = audioFile.parentFile
            if (parentDir != null && parentDir.exists()) {
                val baseName = audioFile.nameWithoutExtension
                val candidates = listOf(
                    File(parentDir, "$baseName.lrc"),
                    File(parentDir, "$baseName.LRC"),
                    File(parentDir, "${title.substringBeforeLast('.')}.lrc")
                )
                for (candidate in candidates) {
                    if (candidate.exists() && candidate.isFile && candidate.canRead()) {
                        val parsed = runCatching {
                            parseLrc(candidate.readText(StandardCharsets.UTF_8), sourceLabel = "Auto .lrc")
                        }.getOrNull()
                        if (parsed != null) return@withContext parsed
                    }
                }
            }
        }

        // 2. Scan embedded ID3v2 USLT or Vorbis LYRICS tags from the audio stream header
        val embeddedText = extractEmbeddedLyricsTag(context, uri)
        if (!embeddedText.isNullOrBlank()) {
            val parsed = parseLrc(embeddedText, sourceLabel = "Embedded")
            if (parsed != null) return@withContext parsed
        }

        null
    }

    suspend fun loadLyricsFromUri(context: Context, lrcUri: Uri): SongLyrics? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(lrcUri)?.use { stream ->
                val raw = stream.bufferedReader(StandardCharsets.UTF_8).readText()
                parseLrc(raw, sourceLabel = "Imported")
            }
        }.getOrNull()
    }

    private fun resolveLocalFilePath(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.path
        if (uri.scheme != "content") return null
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    /**
     * Lightweight, bounded header scan (max 512 KB) for embedded ID3v2 `USLT` frames (MP3)
     * or Vorbis comment `LYRICS=` / `UNSYNCEDLYRICS=` blocks (FLAC/OGG/Opus).
     */
    private fun extractEmbeddedLyricsTag(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(512 * 1024)
                var totalRead = 0
                while (totalRead < buffer.size) {
                    val n = input.read(buffer, totalRead, buffer.size - totalRead)
                    if (n <= 0) break
                    totalRead += n
                }
                if (totalRead < 16) return@use null

                // Check ID3v2 header ("ID3")
                if (buffer[0] == 'I'.code.toByte() &&
                    buffer[1] == 'D'.code.toByte() &&
                    buffer[2] == '3'.code.toByte()
                ) {
                    parseId3Uslt(buffer, totalRead)?.let { return@use it }
                }

                // Check Vorbis comment LYRICS= tag (FLAC / OGG / Opus)
                parseVorbisLyrics(buffer, totalRead)?.let { return@use it }
                null
            }
        }.getOrNull()
    }

    private fun parseId3Uslt(bytes: ByteArray, length: Int): String? {
        val majorVersion = bytes[3].toInt() and 0xFF
        if (majorVersion !in 3..4) return null
        val tagSize = syncSafeInt(bytes, 6)
        val endLimit = minOf(length, 10 + tagSize)
        var pos = 10

        while (pos + 10 < endLimit) {
            val frameId = String(bytes, pos, 4, StandardCharsets.ISO_8859_1)
            if (frameId[0] == '\u0000') break
            val frameSize = if (majorVersion == 4) {
                syncSafeInt(bytes, pos + 4)
            } else {
                ((bytes[pos + 4].toInt() and 0xFF) shl 24) or
                    ((bytes[pos + 5].toInt() and 0xFF) shl 16) or
                    ((bytes[pos + 6].toInt() and 0xFF) shl 8) or
                    (bytes[pos + 7].toInt() and 0xFF)
            }
            if (frameSize <= 0 || pos + 10 + frameSize > endLimit) break

            if (frameId == "USLT" && frameSize > 5) {
                val payloadStart = pos + 10
                val encoding = bytes[payloadStart].toInt() and 0xFF
                // Skip encoding (1 byte) + language (3 bytes) + content descriptor up to null terminator
                val charset: Charset = when (encoding) {
                    1 -> StandardCharsets.UTF_16
                    2 -> StandardCharsets.UTF_16BE
                    3 -> StandardCharsets.UTF_8
                    else -> StandardCharsets.ISO_8859_1
                }
                val isTwoByteNull = encoding == 1 || encoding == 2
                var cursor = payloadStart + 4
                val payloadEnd = payloadStart + frameSize
                while (cursor < payloadEnd) {
                    if (isTwoByteNull) {
                        if (cursor + 1 < payloadEnd && bytes[cursor].toInt() == 0 && bytes[cursor + 1].toInt() == 0) {
                            cursor += 2
                            break
                        }
                        cursor += 2
                    } else {
                        if (bytes[cursor].toInt() == 0) {
                            cursor += 1
                            break
                        }
                        cursor += 1
                    }
                }
                if (cursor < payloadEnd) {
                    val text = String(bytes, cursor, payloadEnd - cursor, charset).trim('\u0000', ' ', '\r', '\n')
                    if (text.length >= 8) return text
                }
            }
            pos += 10 + frameSize
        }
        return null
    }

    private fun parseVorbisLyrics(bytes: ByteArray, length: Int): String? {
        val text = String(bytes, 0, length, StandardCharsets.ISO_8859_1)
        val markers = listOf("LYRICS=", "UNSYNCEDLYRICS=", "lyrics=", "unsyncedlyrics=")
        for (marker in markers) {
            val idx = text.indexOf(marker)
            if (idx >= 4) {
                // Vorbis comment is preceded by a 4-byte little-endian length prefix
                val commentLen = ((bytes[idx - 1].toInt() and 0xFF) shl 24) or
                    ((bytes[idx - 2].toInt() and 0xFF) shl 16) or
                    ((bytes[idx - 3].toInt() and 0xFF) shl 8) or
                    (bytes[idx - 4].toInt() and 0xFF)
                val valueStart = idx + marker.length
                val valueLen = (commentLen - marker.length).coerceIn(0, length - valueStart)
                if (valueLen in 8..131_072) {
                    val extracted = String(bytes, valueStart, valueLen, StandardCharsets.UTF_8).trim()
                    if (extracted.isNotBlank()) return extracted
                }
            }
        }
        return null
    }

    private fun syncSafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }
}
