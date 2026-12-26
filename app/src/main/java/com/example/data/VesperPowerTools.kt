package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Salted SHA-256 PIN hashing and constant-time verification for the Private Vault.
 * PINs are never persisted in plaintext.
 */
object PrivateVaultSecurity {
    private const val SALT = "vesper::vault::v1::"

    fun isValidPinFormat(pin: String): Boolean {
        val trimmed = pin.trim()
        return trimmed.length in 4..6 && trimmed.all { it.isDigit() }
    }

    fun hashPin(pin: String): String {
        val normalized = pin.trim()
        if (!isValidPinFormat(normalized)) return ""
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + normalized).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank() || !isValidPinFormat(pin)) return false
        val candidate = hashPin(pin)
        if (candidate.length != storedHash.length) return false
        var diff = 0
        for (i in candidate.indices) {
            diff = diff or (candidate[i].code xor storedHash[i].code)
        }
        return diff == 0
    }
}

data class BackupPlaylistEntry(
    val name: String,
    val description: String,
    val trackUris: List<String>
)

data class BackupTrackOverride(
    val trackUri: String,
    val rating: Int,
    val customTags: List<String>,
    val isPinned: Boolean
)

data class BackupArtistEntry(
    val artistId: String,
    val artistName: String
)

data class VesperBackupPayload(
    val schemaVersion: Int,
    val exportedAtMs: Long,
    val playlists: List<BackupPlaylistEntry>,
    val favoriteUris: List<String>,
    val followedArtists: List<BackupArtistEntry>,
    val trackOverrides: List<BackupTrackOverride>
)

/**
 * Portable JSON backup & restore codec for playlists, favorites, followed artists,
 * star ratings, custom tags, and pinned items (100% local via Android SAF).
 */
object VesperBackupManager {
    const val SCHEMA_VERSION: Int = 1

    fun exportBackupJson(
        playlists: List<BackupPlaylistEntry>,
        favoriteUris: List<String>,
        followedArtists: List<BackupArtistEntry>,
        trackOverrides: List<BackupTrackOverride>,
        exportedAtMs: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("app", "Vesper")
        root.put("exportedAtMs", exportedAtMs)

        val playlistsArr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("name", pl.name)
            obj.put("description", pl.description)
            val uris = JSONArray()
            pl.trackUris.forEach { uris.put(it) }
            obj.put("trackUris", uris)
            playlistsArr.put(obj)
        }
        root.put("playlists", playlistsArr)

        val favArr = JSONArray()
        favoriteUris.distinct().forEach { favArr.put(it) }
        root.put("favoriteUris", favArr)

        val artistsArr = JSONArray()
        followedArtists.forEach { artist ->
            artistsArr.put(
                JSONObject().apply {
                    put("artistId", artist.artistId)
                    put("artistName", artist.artistName)
                }
            )
        }
        root.put("followedArtists", artistsArr)

        val overridesArr = JSONArray()
        trackOverrides.forEach { ov ->
            val tags = JSONArray()
            ov.customTags.forEach { tags.put(it) }
            overridesArr.put(
                JSONObject().apply {
                    put("trackUri", ov.trackUri)
                    put("rating", ov.rating.coerceIn(0, 5))
                    put("customTags", tags)
                    put("isPinned", ov.isPinned)
                }
            )
        }
        root.put("trackOverrides", overridesArr)

        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): VesperBackupPayload? = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", 0)
        if (version <= 0) return null

        val playlists = buildList {
            val arr = root.optJSONArray("playlists") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val desc = obj.optString("description")
                val urisArr = obj.optJSONArray("trackUris") ?: JSONArray()
                val uris = buildList {
                    for (j in 0 until urisArr.length()) {
                        val u = urisArr.optString(j).trim()
                        if (u.isNotEmpty()) add(u)
                    }
                }
                add(BackupPlaylistEntry(name = name, description = desc, trackUris = uris))
            }
        }

        val favorites = buildList {
            val arr = root.optJSONArray("favoriteUris") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val u = arr.optString(i).trim()
                if (u.isNotEmpty()) add(u)
            }
        }

        val artists = buildList {
            val arr = root.optJSONArray("followedArtists") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("artistId").trim()
                val name = obj.optString("artistName").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    add(BackupArtistEntry(artistId = id, artistName = name))
                }
            }
        }

        val overrides = buildList {
            val arr = root.optJSONArray("trackOverrides") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uri = obj.optString("trackUri").trim()
                if (uri.isEmpty()) continue
                val tagsArr = obj.optJSONArray("customTags") ?: JSONArray()
                val tags = buildList {
                    for (j in 0 until tagsArr.length()) {
                        val t = tagsArr.optString(j).trim()
                        if (t.isNotEmpty()) add(t)
                    }
                }
                add(
                    BackupTrackOverride(
                        trackUri = uri,
                        rating = obj.optInt("rating", 0).coerceIn(0, 5),
                        customTags = tags,
                        isPinned = obj.optBoolean("isPinned", false)
                    )
                )
            }
        }

        VesperBackupPayload(
            schemaVersion = version,
            exportedAtMs = root.optLong("exportedAtMs", 0L),
            playlists = playlists,
            favoriteUris = favorites,
            followedArtists = artists,
            trackOverrides = overrides
        )
    }.getOrNull()
}

/**
 * Privacy-first local crash logger: writes NOTHING unless the user has explicitly opted in.
 * Stores capped diagnostic text locally inside app-private filesDir so users can review/share it.
 */
object VesperCrashLogger {
    private const val LOG_FILE_NAME = "vesper_crash_log.txt"
    private const val MAX_LOG_BYTES = 64 * 1024
    @Volatile
    private var installed = false

    fun install(context: Context, isConsented: () -> Boolean) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isConsented()) {
                recordException(appContext, thread.name, throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordException(context: Context, threadName: String, throwable: Throwable) {
        runCatching {
            val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val entry = buildString {
                append("=== $stamp [thread=$threadName] ===\n")
                append(throwable.stackTraceToString())
                append("\n\n")
            }
            val existing = if (file.exists()) file.readText() else ""
            val combined = (entry + existing).take(MAX_LOG_BYTES)
            file.writeText(combined)
        }
    }

    fun readCrashLog(context: Context): String = runCatching {
        val file = File(context.applicationContext.filesDir, LOG_FILE_NAME)
        if (file.exists()) file.readText() else ""
    }.getOrDefault("")

    fun hasCrashLog(context: Context): Boolean =
        File(context.applicationContext.filesDir, LOG_FILE_NAME).let { it.exists() && it.length() > 0L }

    fun clearCrashLog(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, LOG_FILE_NAME).delete()
        }
    }
}

sealed interface TrimAudioResult {
    data class Success(val outputUri: Uri, val displayName: String, val durationMs: Long) : TrimAudioResult
    data class Error(val message: String) : TrimAudioResult
}

/**
 * Pure Android MediaExtractor + MediaMuxer audio trimmer and Play-Policy-compliant
 * Ringtone Setter (scoped MediaStore + Settings.System.canWrite check).
 */
object VesperAudioTrimmer {
    const val MIN_TRIM_MS: Long = 3_000L
    const val MAX_RINGTONE_MS: Long = 60_000L

    fun canWriteSystemSettings(context: Context): Boolean {
        return runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
    }

    fun createWriteSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun setDefaultRingtone(context: Context, audioUri: Uri): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                audioUri
            )
            true
        }.getOrDefault(false)
    }

    fun trimAudioSegment(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        outputTitle: String
    ): TrimAudioResult {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + MIN_TRIM_MS)
        val safeName = outputTitle.replace(Regex("[^a-zA-Z0-9._ -]"), "").trim()
            .ifBlank { "Vesper_Ringtone" } + "_trim"

        val tempFile = File(context.cacheDir, "${safeName}_${System.currentTimeMillis()}.m4a")
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        return try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return TrimAudioResult.Error("No compatible audio track found in this file.")
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val outputFormat = if (mime.contains("opus") || mime.contains("vorbis")) {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            } else {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            }

            extractor.selectTrack(audioTrackIndex)
            extractor.seekTo(safeStart * 1_000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            muxer = MediaMuxer(tempFile.absolutePath, outputFormat)
            val muxTrackIdx = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            val endUs = safeEnd * 1_000L
            var firstSampleUs = -1L

            while (true) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break
                if (firstSampleUs < 0L) firstSampleUs = sampleTimeUs
                info.presentationTimeUs = (sampleTimeUs - firstSampleUs).coerceAtLeast(0L)
                @Suppress("DEPRECATION")
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(muxTrackIdx, buffer, info)
                extractor.advance()
            }

            muxer.stop()
            muxer.release()
            muxer = null

            val savedUri = insertIntoMediaStoreRingtones(context, tempFile, "$safeName.m4a", outputTitle)
                ?: return TrimAudioResult.Error("Unable to save trimmed audio to Ringtones.")

            TrimAudioResult.Success(
                outputUri = savedUri,
                displayName = "$safeName.m4a",
                durationMs = safeEnd - safeStart
            )
        } catch (t: Throwable) {
            TrimAudioResult.Error(
                t.localizedMessage ?: "This audio codec cannot be losslessly remuxed on this device."
            )
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
            runCatching { tempFile.delete() }
        }
    }

    private fun insertIntoMediaStoreRingtones(
        context: Context,
        sourceFile: File,
        fileName: String,
        title: String
    ): Uri? {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
        val inserted = runCatching {
            resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        val copied = runCatching {
            resolver.openOutputStream(inserted)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ready = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                resolver.update(inserted, ready, null, null)
            }
            true
        }.getOrDefault(false)

        return if (copied) inserted else {
            runCatching { resolver.delete(inserted, null, null) }
            null
        }
    }
}
