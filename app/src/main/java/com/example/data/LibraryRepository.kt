package com.example.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.playback.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

data class LibraryScanProgress(
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val currentFileName: String = ""
) {
    val fraction: Float
        get() = if (totalCount > 0) (scannedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AutoScanResult(
    val foundItems: Int,
    val folderCount: Int,
    val scopedStorageLimited: Boolean
)

/**
 * Local Media Library repository backed by SAF persistable folder grants, Room indexing,
 * incremental background scan progress reporting, and cached JPEG thumbnails inside cacheDir.
 */
class LibraryRepository(
    private val appContext: Context,
    private val dao: LibraryDao
) {
    val folders: Flow<List<LibraryFolderEntity>> = dao.observeFolders()
    val allMedia: Flow<List<LibraryMediaEntity>> = dao.observeAllMedia()

    private val thumbDir: File by lazy {
        File(appContext.cacheDir, "vesper_thumbs").apply { if (!exists()) mkdirs() }
    }

    suspend fun addAndScanFolder(
        treeUri: Uri,
        onProgress: (LibraryScanProgress) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return@withContext 0
        val treeKey = treeUri.toString()
        val displayName = root.name?.takeIf { it.isNotBlank() }
            ?: treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
            ?: "Media Folder"

        val now = System.currentTimeMillis()
        dao.upsertFolder(
            LibraryFolderEntity(
                treeUriString = treeKey,
                displayName = displayName,
                addedAtMs = now,
                lastScannedAtMs = now,
                itemCount = 0
            )
        )
        scanFolderInternal(treeUri, displayName, addedAtMs = now, onProgress = onProgress)
    }

    suspend fun rescanAllFolders(
        onProgress: (LibraryScanProgress) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        val allFolders = dao.getAllFolders()
        val hasStorageFolders = allFolders.any { it.treeUriString.startsWith(STORAGE_BUCKET_PREFIX) }
        val safFolders = allFolders.filterNot { it.treeUriString.startsWith(STORAGE_BUCKET_PREFIX) }
        var total = 0
        if (hasStorageFolders || hasMediaReadPermission()) {
            total += scanAccessibleDeviceStorage(onProgress).foundItems
        }
        for (folder in safFolders) {
            total += scanFolderInternal(
                treeUri = Uri.parse(folder.treeUriString),
                displayName = folder.displayName,
                addedAtMs = folder.addedAtMs,
                onProgress = onProgress
            )
        }
        total
    }

    fun hasMediaReadPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.READ_MEDIA_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Emits whenever MediaStore reports newly added, updated, or deleted videos/audio on device storage
     * so new media entries appear automatically without manual rescanning.
     */
    fun observeDeviceMediaChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(Unit)
            }
        }
        val resolver = appContext.contentResolver
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            resolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            resolver.registerContentObserver(
                MediaStore.Files.getContentUri("external"),
                true,
                observer
            )
        }
        awaitClose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    /**
     * Automatically scans all OS-accessible device storage (MediaStore + readable storage roots
     * + any already-granted SAF folders) WITHOUT opening a folder picker dialog, organizing every
     * discovered video and audio item into its real folder bucket.
     */
    suspend fun autoScanStorage(
        onProgress: (LibraryScanProgress) -> Unit = {}
    ): AutoScanResult = withContext(Dispatchers.IO) {
        val storageResult = scanAccessibleDeviceStorage(onProgress)
        val safFolders = dao.getAllFolders().filterNot { it.treeUriString.startsWith(STORAGE_BUCKET_PREFIX) }
        var safTotal = 0
        for (folder in safFolders) {
            safTotal += scanFolderInternal(
                treeUri = Uri.parse(folder.treeUriString),
                displayName = folder.displayName,
                addedAtMs = folder.addedAtMs,
                onProgress = onProgress
            )
        }
        val combinedItems = storageResult.foundItems + safTotal
        val combinedFolders = dao.getAllFolders().size
        AutoScanResult(
            foundItems = combinedItems,
            folderCount = combinedFolders,
            scopedStorageLimited = combinedItems == 0 && storageResult.scopedStorageLimited
        )
    }

    private data class DiscoveredStorageEntry(
        val uri: Uri,
        val folderBucketKey: String,
        val folderDisplayName: String,
        val title: String,
        val kind: MediaKind,
        val durationMs: Long,
        val sizeBytes: Long,
        val dateModifiedMs: Long,
        val width: Int,
        val height: Int,
        val artist: String = "",
        val album: String = "",
        val albumArtist: String = "",
        val genre: String = "",
        val year: Int = 0,
        val trackNumber: Int = 0,
        val discNumber: Int = 1,
        val bitrateKbps: Int = 0,
        val mimeType: String = "",
        val dateAddedMs: Long = 0L
    )

    private suspend fun scanAccessibleDeviceStorage(
        onProgress: (LibraryScanProgress) -> Unit
    ): AutoScanResult {
        onProgress(LibraryScanProgress(scannedCount = 0, totalCount = 0, currentFileName = "Internal Storage"))
        val discoveredByUri = linkedMapOf<String, DiscoveredStorageEntry>()
        val seenFingerprints = hashSetOf<String>()
        var hitRestriction = false

        val primaryRootPath = runCatching {
            Environment.getExternalStorageDirectory()?.absolutePath?.trimEnd('/')
        }.getOrNull()

        fun normalizeFolderPath(rawPath: String?): String {
            if (rawPath.isNullOrBlank()) return "Internal Storage"
            var cleaned = rawPath.replace('\\', '/').trim('/')
            if (!primaryRootPath.isNullOrBlank()) {
                val strippedRoot = primaryRootPath.trim('/')
                if (cleaned.equals(strippedRoot, ignoreCase = true)) {
                    return "Internal Storage"
                }
                if (cleaned.startsWith("$strippedRoot/", ignoreCase = true)) {
                    cleaned = cleaned.substring(strippedRoot.length + 1).trim('/')
                }
            }
            return cleaned.ifBlank { "Internal Storage" }
        }

        fun entryFingerprint(folderNorm: String, title: String, sizeBytes: Long): String {
            val baseFolder = folderNorm.substringAfterLast('/').lowercase(Locale.US)
            return "$baseFolder::${title.lowercase(Locale.US)}::$sizeBytes"
        }

        // 1. Query MediaStore (all internal/external Videos + Audio via runtime media permissions)
        val mediaStoreSources = listOf(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to MediaKind.VIDEO,
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to MediaKind.AUDIO
        )
        for ((contentUri, kind) in mediaStoreSources) {
            try {
                val projection = buildList {
                    add(MediaStore.MediaColumns._ID)
                    add(MediaStore.MediaColumns.DISPLAY_NAME)
                    add(MediaStore.MediaColumns.SIZE)
                    add(MediaStore.MediaColumns.DATE_MODIFIED)
                    add(MediaStore.MediaColumns.DURATION)
                    add(MediaStore.MediaColumns.DATE_ADDED)
                    add(MediaStore.MediaColumns.MIME_TYPE)
                    if (kind == MediaKind.VIDEO) {
                        add(MediaStore.MediaColumns.WIDTH)
                        add(MediaStore.MediaColumns.HEIGHT)
                    } else {
                        add(MediaStore.Audio.AudioColumns.TITLE)
                        add(MediaStore.Audio.AudioColumns.ARTIST)
                        add(MediaStore.Audio.AudioColumns.ALBUM)
                        add(MediaStore.Audio.AudioColumns.YEAR)
                        add(MediaStore.Audio.AudioColumns.TRACK)
                        add(MediaStore.Audio.AudioColumns.IS_RINGTONE)
                        add(MediaStore.Audio.AudioColumns.IS_ALARM)
                        add(MediaStore.Audio.AudioColumns.IS_NOTIFICATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            add(MediaStore.Audio.AudioColumns.ALBUM_ARTIST)
                            add(MediaStore.Audio.AudioColumns.GENRE)
                            add(MediaStore.Audio.AudioColumns.DISC_NUMBER)
                            add(MediaStore.Audio.AudioColumns.BITRATE)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            add(MediaStore.Audio.AudioColumns.IS_RECORDING)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.MediaColumns.RELATIVE_PATH)
                        add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    } else {
                        @Suppress("DEPRECATION")
                        add(MediaStore.MediaColumns.DATA)
                    }
                }.toTypedArray()

                val selection = if (kind == MediaKind.AUDIO) {
                    buildString {
                        append("${MediaStore.Audio.AudioColumns.IS_RINGTONE} = 0")
                        append(" AND ${MediaStore.Audio.AudioColumns.IS_ALARM} = 0")
                        append(" AND ${MediaStore.Audio.AudioColumns.IS_NOTIFICATION} = 0")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            append(" AND ${MediaStore.Audio.AudioColumns.IS_RECORDING} = 0")
                        }
                    }
                } else {
                    null
                }

                appContext.contentResolver.query(
                    contentUri,
                    projection,
                    selection,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    val addedIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                    val durIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
                    val wIdx = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                    val hIdx = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                    val audioTitleIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.TITLE) else -1
                    val artistIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.ARTIST) else -1
                    val albumIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.ALBUM) else -1
                    val yearIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.YEAR) else -1
                    val trackIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.TRACK) else -1
                    val albumArtistIdx = if (kind == MediaKind.AUDIO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.AudioColumns.ALBUM_ARTIST)
                    } else -1
                    val genreIdx = if (kind == MediaKind.AUDIO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.AudioColumns.GENRE)
                    } else -1
                    val discIdx = if (kind == MediaKind.AUDIO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.AudioColumns.DISC_NUMBER)
                    } else -1
                    val bitrateIdx = if (kind == MediaKind.AUDIO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.AudioColumns.BITRATE)
                    } else -1
                    val ringtoneIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_RINGTONE) else -1
                    val alarmIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_ALARM) else -1
                    val notifIdx = if (kind == MediaKind.AUDIO) cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_NOTIFICATION) else -1
                    val recordingIdx = if (kind == MediaKind.AUDIO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_RECORDING)
                    } else -1
                    val relIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                    } else -1
                    val bucketIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    } else -1
                    @Suppress("DEPRECATION")
                    val dataIdx = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    } else -1

                    while (cursor.moveToNext() && discoveredByUri.size < MAX_DEVICE_SCAN_ITEMS) {
                        if (idIdx < 0) continue
                        val id = cursor.getLong(idIdx)
                        val itemUri = ContentUris.withAppendedId(contentUri, id)
                        val rawDisplayName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                        val fileName = rawDisplayName?.takeIf { it.isNotBlank() } ?: "Device Media"
                        val rawAudioTitle = if (audioTitleIdx >= 0) cursor.getString(audioTitleIdx) else null
                        val title = if (kind == MediaKind.AUDIO &&
                            !rawAudioTitle.isNullOrBlank() &&
                            !rawAudioTitle.equals("<unknown>", ignoreCase = true)
                        ) {
                            rawAudioTitle.trim()
                        } else {
                            fileName
                        }
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx).coerceAtLeast(0L) else 0L
                        if (size == 0L) continue
                        val modSec = if (modIdx >= 0) cursor.getLong(modIdx).coerceAtLeast(0L) else 0L
                        val addedSec = if (addedIdx >= 0) cursor.getLong(addedIdx).coerceAtLeast(0L) else 0L
                        val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                        val dur = if (durIdx >= 0) cursor.getLong(durIdx).coerceAtLeast(0L) else 0L
                        val width = if (wIdx >= 0) cursor.getInt(wIdx).coerceAtLeast(0) else 0
                        val height = if (hIdx >= 0) cursor.getInt(hIdx).coerceAtLeast(0) else 0

                        val rawArtist = if (artistIdx >= 0) cleanTagValue(cursor.getString(artistIdx)) else ""
                        val rawAlbum = if (albumIdx >= 0) cleanTagValue(cursor.getString(albumIdx)) else ""
                        val rawAlbumArtist = if (albumArtistIdx >= 0) cleanTagValue(cursor.getString(albumArtistIdx)) else ""
                        val rawGenre = if (genreIdx >= 0) cleanTagValue(cursor.getString(genreIdx)) else ""
                        val year = if (yearIdx >= 0) cursor.getInt(yearIdx).coerceAtLeast(0) else 0
                        val encodedTrack = if (trackIdx >= 0) cursor.getInt(trackIdx).coerceAtLeast(0) else 0
                        val decodedTrackNum = if (encodedTrack >= 1000) encodedTrack % 1000 else encodedTrack
                        val encodedDisc = if (encodedTrack >= 1000) (encodedTrack / 1000).coerceAtLeast(1) else 1
                        val rawDiscStr = if (discIdx >= 0) cursor.getString(discIdx) else null
                        val discNumber = parseLeadingInt(rawDiscStr).takeIf { it > 0 } ?: encodedDisc
                        val bitrateBps = if (bitrateIdx >= 0) cursor.getInt(bitrateIdx).coerceAtLeast(0) else 0
                        val bitrateKbps = if (bitrateBps > 20_000) bitrateBps / 1_000 else bitrateBps

                        val relPath = if (relIdx >= 0) cursor.getString(relIdx)?.trim('/') else null
                        val bucketName = if (bucketIdx >= 0) cursor.getString(bucketIdx)?.takeIf { it.isNotBlank() } else null
                        val legacyParent = if (dataIdx >= 0) {
                            cursor.getString(dataIdx)?.let { File(it).parent }
                        } else null

                        val normalizedFolder = normalizeFolderPath(
                            relPath?.takeIf { it.isNotBlank() } ?: legacyParent ?: bucketName
                        )

                        // Exclude messaging voice notes, call recordings, and system audio (ringtones/alarms/notifications)
                        if (kind == MediaKind.AUDIO) {
                            val isRingtone = ringtoneIdx >= 0 && cursor.getInt(ringtoneIdx) != 0
                            val isAlarm = alarmIdx >= 0 && cursor.getInt(alarmIdx) != 0
                            val isNotification = notifIdx >= 0 && cursor.getInt(notifIdx) != 0
                            val isRecording = recordingIdx >= 0 && cursor.getInt(recordingIdx) != 0
                            if (LibraryLogic.isVoiceNoteOrSystemAudio(
                                    folderPath = normalizedFolder,
                                    fileName = fileName,
                                    durationMs = dur,
                                    isRingtone = isRingtone,
                                    isAlarm = isAlarm,
                                    isNotification = isNotification,
                                    isRecording = isRecording
                                )
                            ) {
                                continue
                            }
                        }

                        val folderDisplay = normalizedFolder.substringAfterLast('/').ifBlank { "Internal Storage" }
                        val bucketKey = "$STORAGE_BUCKET_PREFIX$normalizedFolder"
                        val fingerprint = entryFingerprint(normalizedFolder, fileName, size)

                        if (seenFingerprints.add(fingerprint)) {
                            discoveredByUri[itemUri.toString()] = DiscoveredStorageEntry(
                                uri = itemUri,
                                folderBucketKey = bucketKey,
                                folderDisplayName = folderDisplay,
                                title = title,
                                kind = kind,
                                durationMs = dur,
                                sizeBytes = size,
                                dateModifiedMs = if (modSec > 0L) modSec * 1_000L else 0L,
                                width = width,
                                height = height,
                                artist = rawArtist,
                                album = rawAlbum,
                                albumArtist = rawAlbumArtist,
                                genre = rawGenre,
                                year = year,
                                trackNumber = decodedTrackNum,
                                discNumber = discNumber,
                                bitrateKbps = bitrateKbps,
                                mimeType = mimeType,
                                dateAddedMs = if (addedSec > 0L) addedSec * 1_000L else if (modSec > 0L) modSec * 1_000L else 0L
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {
                hitRestriction = true
            } catch (_: Exception) {
                // Best-effort MediaStore query
            }
        }

        // 2. Supplement from readable internal storage directories only for files not already indexed by MediaStore
        val candidateRoots = linkedSetOf<File>()
        runCatching {
            val primary = Environment.getExternalStorageDirectory()
            if (primary != null && primary.exists() && primary.isDirectory) {
                if (primary.canRead()) {
                    candidateRoots.add(primary)
                } else {
                    val standardMediaDirs = listOf(
                        "Movies", "Music", "Download", "Downloads", "DCIM", "Podcasts", "Audiobooks", "Videos"
                    )
                    standardMediaDirs.forEach { childName ->
                        val dir = File(primary, childName)
                        if (dir.exists() && dir.isDirectory && dir.canRead()) {
                            candidateRoots.add(dir)
                        } else if (dir.exists() && !dir.canRead()) {
                            hitRestriction = true
                        }
                    }
                }
            }
        }
        runCatching {
            appContext.getExternalFilesDirs(null)?.filterNotNull()?.forEach { dir ->
                if (dir.exists() && dir.isDirectory && dir.canRead()) candidateRoots.add(dir)
            }
        }
        @Suppress("DEPRECATION")
        runCatching {
            appContext.externalMediaDirs?.filterNotNull()?.forEach { dir ->
                if (dir.exists() && dir.isDirectory && dir.canRead()) candidateRoots.add(dir)
            }
        }

        fun traverseFileDir(dir: File, depth: Int) {
            if (depth > MAX_SCAN_DEPTH || discoveredByUri.size >= MAX_DEVICE_SCAN_ITEMS) return
            val children = try {
                dir.listFiles()
            } catch (_: SecurityException) {
                hitRestriction = true
                null
            } catch (_: Exception) {
                null
            } ?: return

            for (child in children) {
                if (discoveredByUri.size >= MAX_DEVICE_SCAN_ITEMS) break
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (name.equals("Android", ignoreCase = true) && depth <= 1) continue
                    traverseFileDir(child, depth + 1)
                } else if (child.isFile && child.canRead()) {
                    val kind = classifyFileName(name)
                    if (kind != MediaKind.UNKNOWN) {
                        val fileSize = child.length().coerceAtLeast(0L)
                        if (fileSize == 0L) continue
                        val parent = child.parentFile
                        val normalizedFolder = normalizeFolderPath(parent?.absolutePath)
                        if (kind == MediaKind.AUDIO && LibraryLogic.isVoiceNoteOrSystemAudio(
                                folderPath = normalizedFolder,
                                fileName = name
                            )
                        ) {
                            continue
                        }
                        val fingerprint = entryFingerprint(normalizedFolder, name, fileSize)
                        if (!seenFingerprints.add(fingerprint)) continue

                        val fileUri = Uri.fromFile(child)
                        val key = fileUri.toString()
                        val folderDisplay = normalizedFolder.substringAfterLast('/').ifBlank { "Internal Storage" }
                        val folderKey = "$STORAGE_BUCKET_PREFIX$normalizedFolder"
                        discoveredByUri[key] = DiscoveredStorageEntry(
                            uri = fileUri,
                            folderBucketKey = folderKey,
                            folderDisplayName = folderDisplay,
                            title = name,
                            kind = kind,
                            durationMs = 0L,
                            sizeBytes = fileSize,
                            dateModifiedMs = child.lastModified().coerceAtLeast(0L),
                            width = 0,
                            height = 0
                        )
                    }
                }
            }
        }

        for (rootDir in candidateRoots) {
            traverseFileDir(rootDir, 0)
        }

        val discoveredList = discoveredByUri.values.toList()
        val existingStorageFolders = dao.getAllFolders().filter { it.treeUriString.startsWith(STORAGE_BUCKET_PREFIX) }
        val existingItemsByUri = existingStorageFolders
            .flatMap { dao.getMediaForFolder(it.treeUriString) }
            .associateBy { it.uriString }

        val total = discoveredList.size
        onProgress(LibraryScanProgress(scannedCount = 0, totalCount = total, currentFileName = "Internal Storage"))

        val now = System.currentTimeMillis()
        val activeUris = HashSet<String>(total)
        val countByFolder = linkedMapOf<String, Int>()
        val displayByFolder = linkedMapOf<String, String>()
        val batchBuffer = mutableListOf<LibraryMediaEntity>()

        discoveredList.forEachIndexed { index, entry ->
            val uriStr = entry.uri.toString()
            activeUris.add(uriStr)
            countByFolder[entry.folderBucketKey] = (countByFolder[entry.folderBucketKey] ?: 0) + 1
            displayByFolder.putIfAbsent(entry.folderBucketKey, entry.folderDisplayName)

            onProgress(
                LibraryScanProgress(
                    scannedCount = index,
                    totalCount = total,
                    currentFileName = entry.title
                )
            )

            val prev = existingItemsByUri[uriStr]
            val thumbExists = prev?.thumbnailPath?.let { File(it).exists() } == true
            val needsAudioTagEnrichment = entry.kind == MediaKind.AUDIO &&
                prev != null &&
                !prev.hasUserTagEdits &&
                prev.artist.isBlank() &&
                prev.album.isBlank() &&
                prev.mimeType.isBlank()
            val entity = if (prev != null &&
                prev.sizeBytes == entry.sizeBytes &&
                prev.dateModifiedMs == entry.dateModifiedMs &&
                !needsAudioTagEnrichment &&
                (entry.kind == MediaKind.AUDIO || thumbExists)
            ) {
                prev.copy(
                    folderTreeUri = entry.folderBucketKey,
                    title = if (prev.hasUserTagEdits) prev.title else entry.title,
                    mediaKind = entry.kind.name,
                    artist = if (prev.hasUserTagEdits) prev.artist else entry.artist.ifBlank { prev.artist },
                    album = if (prev.hasUserTagEdits) prev.album else entry.album.ifBlank { prev.album },
                    albumArtist = if (prev.hasUserTagEdits) prev.albumArtist else entry.albumArtist.ifBlank { prev.albumArtist },
                    genre = if (prev.hasUserTagEdits) prev.genre else entry.genre.ifBlank { prev.genre },
                    year = if (prev.hasUserTagEdits) prev.year else if (entry.year > 0) entry.year else prev.year,
                    trackNumber = if (entry.trackNumber > 0) entry.trackNumber else prev.trackNumber,
                    discNumber = if (entry.discNumber > 0) entry.discNumber else prev.discNumber,
                    bitrateKbps = if (entry.bitrateKbps > 0) entry.bitrateKbps else prev.bitrateKbps,
                    mimeType = entry.mimeType.ifBlank { prev.mimeType },
                    dateAddedMs = if (prev.dateAddedMs > 0L) prev.dateAddedMs else entry.dateAddedMs.takeIf { it > 0L } ?: now
                )
            } else {
                extractMetadataAndThumbnail(
                    uri = entry.uri,
                    folderTreeUri = entry.folderBucketKey,
                    title = entry.title,
                    kind = entry.kind,
                    sizeBytes = entry.sizeBytes,
                    dateModifiedMs = entry.dateModifiedMs,
                    knownDurationMs = entry.durationMs,
                    knownWidth = entry.width,
                    knownHeight = entry.height,
                    knownArtist = entry.artist,
                    knownAlbum = entry.album,
                    knownAlbumArtist = entry.albumArtist,
                    knownGenre = entry.genre,
                    knownYear = entry.year,
                    knownTrackNumber = entry.trackNumber,
                    knownDiscNumber = entry.discNumber,
                    knownBitrateKbps = entry.bitrateKbps,
                    knownMimeType = entry.mimeType,
                    knownDateAddedMs = entry.dateAddedMs.takeIf { it > 0L } ?: now,
                    existing = prev
                )
            }

            batchBuffer.add(entity)
            if (batchBuffer.size >= INCREMENTAL_UPSERT_BATCH) {
                dao.upsertMediaItems(batchBuffer.toList())
                batchBuffer.clear()
            }
        }

        if (batchBuffer.isNotEmpty()) {
            dao.upsertMediaItems(batchBuffer.toList())
            batchBuffer.clear()
        }

        // Clean up stale storage-scanned items & empty stale storage folders
        existingItemsByUri.values
            .filterNot { it.uriString in activeUris }
            .forEach { stale ->
                stale.thumbnailPath?.let { runCatching { File(it).delete() } }
                dao.deleteMediaByUri(stale.uriString)
            }

        val activeFolderKeys = countByFolder.keys
        existingStorageFolders
            .filterNot { it.treeUriString in activeFolderKeys }
            .forEach { staleFolder -> dao.deleteFolder(staleFolder.treeUriString) }

        val existingFolderByKey = existingStorageFolders.associateBy { it.treeUriString }
        countByFolder.forEach { (bucketKey, itemCount) ->
            val existingFolder = existingFolderByKey[bucketKey]
            dao.upsertFolder(
                LibraryFolderEntity(
                    treeUriString = bucketKey,
                    displayName = displayByFolder[bucketKey] ?: "Internal Storage",
                    addedAtMs = existingFolder?.addedAtMs ?: now,
                    lastScannedAtMs = now,
                    itemCount = itemCount,
                    isHidden = existingFolder?.isHidden ?: false
                )
            )
        }

        onProgress(LibraryScanProgress(scannedCount = total, totalCount = total, currentFileName = ""))
        return AutoScanResult(
            foundItems = total,
            folderCount = countByFolder.size,
            scopedStorageLimited = total == 0 && (hitRestriction || !hasMediaReadPermission())
        )
    }

    suspend fun removeFolder(treeUriString: String) = withContext(Dispatchers.IO) {
        val existing = dao.getMediaForFolder(treeUriString)
        existing.forEach { item ->
            item.thumbnailPath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
        dao.deleteMediaForFolder(treeUriString)
        dao.deleteFolder(treeUriString)
    }

    /**
     * Removes a single media item from Vesper's Library index and cached thumbnail store.
     * Optionally attempts to delete the underlying SAF document when explicitly confirmed.
     */
    suspend fun deleteMediaItem(
        item: LibraryMediaEntity,
        deleteUnderlyingFile: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        var fileDeleted = true
        if (deleteUnderlyingFile) {
            fileDeleted = try {
                val doc = DocumentFile.fromSingleUri(appContext, Uri.parse(item.uriString))
                doc?.delete() == true
            } catch (_: Exception) {
                false
            }
        }

        item.thumbnailPath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteMediaByUri(item.uriString)

        // Update parent folder count cleanly
        val folder = dao.getAllFolders().firstOrNull { it.treeUriString == item.folderTreeUri }
        if (folder != null) {
            val remainingCount = dao.getMediaForFolder(item.folderTreeUri).size
            dao.upsertFolder(folder.copy(itemCount = remainingCount))
        }
        fileDeleted
    }

    private suspend fun scanFolderInternal(
        treeUri: Uri,
        displayName: String,
        addedAtMs: Long,
        onProgress: (LibraryScanProgress) -> Unit
    ): Int {
        val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return 0
        val treeKey = treeUri.toString()
        val existingMap = dao.getMediaForFolder(treeKey).associateBy { it.uriString }
        val discovered = mutableListOf<DocumentFile>()

        fun traverse(dir: DocumentFile, dirPath: String, depth: Int) {
            if (depth > MAX_SCAN_DEPTH || discovered.size >= MAX_ITEMS_PER_FOLDER) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                emptyArray()
            }
            for (child in children) {
                if (discovered.size >= MAX_ITEMS_PER_FOLDER) break
                val childName = child.name.orEmpty()
                if (child.isDirectory) {
                    val nextPath = if (dirPath.isEmpty()) childName else "$dirPath/$childName"
                    traverse(child, nextPath, depth + 1)
                } else if (child.isFile) {
                    val kind = classifyDocumentFile(child)
                    if (kind != MediaKind.UNKNOWN) {
                        if (kind == MediaKind.AUDIO && LibraryLogic.isVoiceNoteOrSystemAudio(
                                folderPath = dirPath,
                                fileName = childName
                            )
                        ) {
                            continue
                        }
                        discovered.add(child)
                    }
                }
            }
        }

        traverse(root, displayName, 0)

        val total = discovered.size
        onProgress(LibraryScanProgress(scannedCount = 0, totalCount = total, currentFileName = displayName))

        val indexedItems = mutableListOf<LibraryMediaEntity>()
        val batchBuffer = mutableListOf<LibraryMediaEntity>()
        val activeUris = HashSet<String>(total)

        discovered.forEachIndexed { index, doc ->
            val uriStr = doc.uri.toString()
            activeUris.add(uriStr)
            val kind = classifyDocumentFile(doc)
            val title = doc.name?.takeIf { it.isNotBlank() } ?: "Local Media"
            val sizeBytes = doc.length().coerceAtLeast(0L)
            val modifiedMs = doc.lastModified().coerceAtLeast(0L)

            onProgress(
                LibraryScanProgress(
                    scannedCount = index,
                    totalCount = total,
                    currentFileName = title
                )
            )

            val prev = existingMap[uriStr]
            val thumbExists = prev?.thumbnailPath?.let { File(it).exists() } == true
            val needsAudioTagEnrichment = kind == MediaKind.AUDIO &&
                prev != null &&
                !prev.hasUserTagEdits &&
                prev.artist.isBlank() &&
                prev.album.isBlank() &&
                prev.mimeType.isBlank()
            val entity = if (prev != null &&
                prev.sizeBytes == sizeBytes &&
                prev.dateModifiedMs == modifiedMs &&
                !needsAudioTagEnrichment &&
                (kind == MediaKind.AUDIO || thumbExists)
            ) {
                prev.copy(
                    title = if (prev.hasUserTagEdits) prev.title else title,
                    mediaKind = kind.name
                )
            } else {
                extractMetadataAndThumbnail(
                    uri = doc.uri,
                    folderTreeUri = treeKey,
                    title = title,
                    kind = kind,
                    sizeBytes = sizeBytes,
                    dateModifiedMs = modifiedMs,
                    knownMimeType = doc.type.orEmpty(),
                    knownDateAddedMs = System.currentTimeMillis(),
                    existing = prev
                )
            }
            indexedItems.add(entity)
            batchBuffer.add(entity)

            if (batchBuffer.size >= INCREMENTAL_UPSERT_BATCH) {
                dao.upsertMediaItems(batchBuffer.toList())
                batchBuffer.clear()
            }
        }

        if (batchBuffer.isNotEmpty()) {
            dao.upsertMediaItems(batchBuffer.toList())
            batchBuffer.clear()
        }

        // Remove deleted/moved files from Room and clean up their cached thumbnails
        existingMap.values
            .filterNot { it.uriString in activeUris }
            .forEach { stale ->
                stale.thumbnailPath?.let { runCatching { File(it).delete() } }
                dao.deleteMediaByUri(stale.uriString)
            }

        val existingFolder = dao.getAllFolders().firstOrNull { it.treeUriString == treeKey }
        dao.upsertFolder(
            LibraryFolderEntity(
                treeUriString = treeKey,
                displayName = displayName,
                addedAtMs = addedAtMs,
                lastScannedAtMs = System.currentTimeMillis(),
                itemCount = indexedItems.size,
                isHidden = existingFolder?.isHidden ?: false
            )
        )

        onProgress(LibraryScanProgress(scannedCount = total, totalCount = total, currentFileName = ""))
        return indexedItems.size
    }

    private fun extractMetadataAndThumbnail(
        uri: Uri,
        folderTreeUri: String,
        title: String,
        kind: MediaKind,
        sizeBytes: Long,
        dateModifiedMs: Long,
        knownDurationMs: Long = 0L,
        knownWidth: Int = 0,
        knownHeight: Int = 0,
        knownArtist: String = "",
        knownAlbum: String = "",
        knownAlbumArtist: String = "",
        knownGenre: String = "",
        knownYear: Int = 0,
        knownTrackNumber: Int = 0,
        knownDiscNumber: Int = 1,
        knownBitrateKbps: Int = 0,
        knownMimeType: String = "",
        knownDateAddedMs: Long = 0L,
        existing: LibraryMediaEntity? = null
    ): LibraryMediaEntity {
        var resolvedTitle = title
        var durationMs = knownDurationMs
        var width = knownWidth
        var height = knownHeight
        var artist = knownArtist
        var album = knownAlbum
        var albumArtist = knownAlbumArtist
        var genre = knownGenre
        var year = knownYear
        var trackNumber = knownTrackNumber
        var discNumber = knownDiscNumber.coerceAtLeast(1)
        var bitrateKbps = knownBitrateKbps
        var sampleRateHz = existing?.sampleRateHz ?: 0
        var mimeType = knownMimeType
        var thumbPath: String? = existing?.thumbnailPath?.takeIf { File(it).exists() }

        // Fast path on Android 10+: use OS media thumbnail cache before spinning up MediaMetadataRetriever
        if (thumbPath == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.scheme == "content") {
            runCatching {
                val quickThumb = appContext.contentResolver.loadThumbnail(uri, Size(360, 202), null)
                thumbPath = saveScaledThumbnail(uri.toString(), quickThumb)
                quickThumb.recycle()
            }
        }

        val needsAudioMeta = kind == MediaKind.AUDIO && (
            artist.isBlank() || album.isBlank() || genre.isBlank() || bitrateKbps <= 0 || mimeType.isBlank()
            )
        val needsRetriever = thumbPath == null ||
            durationMs <= 0L ||
            needsAudioMeta ||
            (kind == MediaKind.VIDEO && (width <= 0 || height <= 0))

        if (needsRetriever) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, uri)
                if (durationMs <= 0L) {
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?.coerceAtLeast(0L) ?: 0L
                }
                if (mimeType.isBlank()) {
                    mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
                }

                if (kind == MediaKind.VIDEO) {
                    if (width <= 0) {
                        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                            ?.toIntOrNull() ?: 0
                    }
                    if (height <= 0) {
                        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                            ?.toIntOrNull() ?: 0
                    }

                    if (thumbPath == null) {
                        val sampleTimeUs = if (durationMs > 4_000L) {
                            (durationMs * 1000L / 8L).coerceAtMost(12_000_000L)
                        } else {
                            0L
                        }
                        val rawFrame = retriever.getFrameAtTime(
                            sampleTimeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                        ) ?: retriever.frameAtTime

                        if (rawFrame != null) {
                            thumbPath = saveScaledThumbnail(uri.toString(), rawFrame)
                            rawFrame.recycle()
                        }
                    }
                } else if (kind == MediaKind.AUDIO) {
                    val embeddedTitle = cleanTagValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE))
                    if (embeddedTitle.isNotBlank() && resolvedTitle.contains('.')) {
                        resolvedTitle = embeddedTitle
                    }
                    if (artist.isBlank()) {
                        artist = cleanTagValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
                    }
                    if (album.isBlank()) {
                        album = cleanTagValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM))
                    }
                    if (albumArtist.isBlank()) {
                        albumArtist = cleanTagValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))
                    }
                    if (genre.isBlank()) {
                        genre = cleanTagValue(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE))
                    }
                    if (year <= 0) {
                        year = parseYear(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR))
                            .takeIf { it > 0 }
                            ?: parseYear(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE))
                    }
                    if (trackNumber <= 0) {
                        trackNumber = parseLeadingInt(
                            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                        )
                    }
                    if (discNumber <= 1) {
                        val parsedDisc = parseLeadingInt(
                            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                        )
                        if (parsedDisc > 0) discNumber = parsedDisc
                    }
                    if (bitrateKbps <= 0) {
                        val bps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                            ?.toIntOrNull()
                            ?.coerceAtLeast(0) ?: 0
                        bitrateKbps = if (bps > 20_000) bps / 1_000 else bps
                    }
                    if (sampleRateHz <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                            ?.toIntOrNull()
                            ?.coerceAtLeast(0) ?: 0
                    }
                    if (thumbPath == null) {
                        val artBytes = retriever.embeddedPicture
                        if (artBytes != null && artBytes.isNotEmpty()) {
                            val bmp = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                            if (bmp != null) {
                                thumbPath = saveScaledThumbnail(uri.toString(), bmp)
                                bmp.recycle()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Corrupt/unsupported container metadata still indexes gracefully
            } finally {
                runCatching { retriever.release() }
            }
        }

        val existingItem = existing
        val preserveUserTags = existingItem?.hasUserTagEdits == true
        return LibraryMediaEntity(
            uriString = uri.toString(),
            folderTreeUri = folderTreeUri,
            title = if (preserveUserTags) existingItem.title else resolvedTitle,
            mediaKind = kind.name,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateModifiedMs = dateModifiedMs,
            width = width,
            height = height,
            thumbnailPath = if (preserveUserTags && !existingItem.thumbnailPath.isNullOrBlank()) existingItem.thumbnailPath else thumbPath,
            artist = if (preserveUserTags) existingItem.artist else artist,
            album = if (preserveUserTags) existingItem.album else album,
            albumArtist = if (preserveUserTags) existingItem.albumArtist else albumArtist,
            genre = if (preserveUserTags) existingItem.genre else genre,
            year = if (preserveUserTags) existingItem.year else year,
            trackNumber = trackNumber,
            discNumber = discNumber,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            mimeType = mimeType,
            playCount = existing?.playCount ?: 0,
            lastPlayedAtMs = existing?.lastPlayedAtMs ?: 0L,
            dateAddedMs = existing?.dateAddedMs?.takeIf { it > 0L }
                ?: knownDateAddedMs.takeIf { it > 0L }
                ?: dateModifiedMs.takeIf { it > 0L }
                ?: System.currentTimeMillis(),
            rating = existing?.rating ?: 0,
            customTags = existing?.customTags.orEmpty(),
            isPinned = existing?.isPinned ?: false,
            isPrivate = existing?.isPrivate ?: false,
            hasUserTagEdits = preserveUserTags
        )
    }

    private fun cleanTagValue(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned.equals("<unknown>", ignoreCase = true) || cleaned.equals("unknown", ignoreCase = true)) {
            return ""
        }
        return cleaned
    }

    private fun parseLeadingInt(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val token = raw.trim().substringBefore('/').substringBefore(' ')
        return token.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }

    private fun parseYear(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val digits = raw.trim().take(4).toIntOrNull() ?: return 0
        return if (digits in 1900..2100) digits else 0
    }

    private fun saveScaledThumbnail(uriKey: String, source: Bitmap): String? {
        return try {
            val targetMaxW = 360
            val scale = (targetMaxW.toFloat() / source.width.coerceAtLeast(1)).coerceAtMost(1f)
            val dstW = (source.width * scale).toInt().coerceAtLeast(1)
            val dstH = (source.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(source, dstW, dstH, true)
            } else {
                source
            }

            val outFile = File(thumbDir, "${sha256Short(uriKey)}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== source) scaled.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun calculateThumbnailCacheBytes(): Long = withContext(Dispatchers.IO) {
        if (!thumbDir.exists()) return@withContext 0L
        thumbDir.listFiles()?.sumOf { file -> if (file.isFile) file.length().coerceAtLeast(0L) else 0L } ?: 0L
    }

    suspend fun clearThumbnailCache(): Long = withContext(Dispatchers.IO) {
        memoryThumbCache.evictAll()
        var reclaimed = 0L
        if (thumbDir.exists()) {
            thumbDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    val size = file.length().coerceAtLeast(0L)
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        reclaimed += size
                    }
                }
            }
        }
        reclaimed
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun classifyDocumentFile(file: DocumentFile): MediaKind {
        val type = file.type?.lowercase(Locale.US)
        if (type != null) {
            if (type.startsWith("video/")) return MediaKind.VIDEO
            if (type.startsWith("audio/")) return MediaKind.AUDIO
        }
        val name = file.name ?: return MediaKind.UNKNOWN
        return classifyFileName(name)
    }

    private fun classifyFileName(rawName: String): MediaKind {
        val name = rawName.lowercase(Locale.US)
        if (VIDEO_EXTENSIONS.any { name.endsWith(it) }) return MediaKind.VIDEO
        if (AUDIO_EXTENSIONS.any { name.endsWith(it) }) return MediaKind.AUDIO
        return MediaKind.UNKNOWN
    }

    companion object {
        const val STORAGE_BUCKET_PREFIX = "storage::"
        private const val MAX_SCAN_DEPTH = 6
        private const val MAX_ITEMS_PER_FOLDER = 2500
        private const val MAX_DEVICE_SCAN_ITEMS = 5000
        private const val INCREMENTAL_UPSERT_BATCH = 12

        private val VIDEO_EXTENSIONS = listOf(
            ".mp4", ".mkv", ".webm", ".mov", ".m4v", ".avi", ".ts", ".m2ts", ".mts",
            ".flv", ".f4v", ".wmv", ".mpg", ".mpeg", ".vob", ".ogv", ".3gp", ".3g2",
            ".rmvb", ".asf"
        )
        private val AUDIO_EXTENSIONS = listOf(
            ".mp3", ".flac", ".wav", ".aac", ".ogg", ".m4a", ".opus", ".wma",
            ".alac", ".aiff", ".aif", ".ape", ".wv", ".mka", ".ac3", ".eac3", ".dts",
            ".mid", ".midi"
        )

        private val memoryThumbCache = object : LruCache<String, Bitmap>(180) {}

        /**
         * Synchronous in-memory cache lookup so Compose cards render thumbnails on frame 1
         * without flicker or disk reload when navigating back from folders or the player.
         */
        fun getCachedThumbnailSync(path: String?): Bitmap? {
            if (path.isNullOrBlank()) return null
            return memoryThumbCache.get(path)
        }

        fun getCachedArtworkSync(uri: Uri?, cachedPath: String?): Bitmap? {
            getCachedThumbnailSync(cachedPath)?.let { return it }
            if (uri == null) return null
            return memoryThumbCache.get("art::$uri")
        }

        suspend fun loadThumbnailBitmap(path: String?): Bitmap? {
            if (path.isNullOrBlank()) return null
            memoryThumbCache.get(path)?.let { return it }
            return withContext(Dispatchers.IO) {
                try {
                    val file = File(path)
                    if (!file.exists()) return@withContext null
                    val bmp = BitmapFactory.decodeFile(path) ?: return@withContext null
                    memoryThumbCache.put(path, bmp)
                    bmp
                } catch (_: Exception) {
                    null
                }
            }
        }

        /**
         * Loads cached thumbnail or extracts embedded cover art for Now-Playing & Mini Player.
         */
        suspend fun loadArtworkForUri(
            context: Context,
            uri: Uri?,
            cachedPath: String?
        ): Bitmap? {
            loadThumbnailBitmap(cachedPath)?.let { return it }
            if (uri == null) return null
            val scheme = uri.scheme?.lowercase(Locale.US)
            if (scheme == "http" || scheme == "https" || scheme == "rtsp" || scheme == "rtmps") return null
            val cacheKey = "art::${uri}"
            memoryThumbCache.get(cacheKey)?.let { return it }
            return withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context.applicationContext, uri)
                    val artBytes = retriever.embeddedPicture ?: return@withContext null
                    if (artBytes.isEmpty()) return@withContext null
                    val bmp = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                        ?: return@withContext null
                    memoryThumbCache.put(cacheKey, bmp)
                    bmp
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }

        /**
         * Returns compressed PNG/JPEG bytes for Android's MediaStyle lock-screen & notification card
         * background: embedded album art -> video frame -> sculpted vinyl record fallback bitmap.
         */
        suspend fun extractNotificationArtworkBytes(
            context: Context,
            uri: Uri?,
            kind: MediaKind
        ): ByteArray? = withContext(Dispatchers.IO) {
            if (uri != null) {
                val scheme = uri.scheme?.lowercase(Locale.US)
                if (scheme != "http" && scheme != "https" && scheme != "rtsp" && scheme != "rtmps") {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context.applicationContext, uri)
                        val embedded = retriever.embeddedPicture
                        if (embedded != null && embedded.isNotEmpty()) {
                            return@withContext embedded
                        }
                        if (kind == MediaKind.VIDEO) {
                            val frame = retriever.getFrameAtTime(
                                2_000_000L,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                            ) ?: retriever.frameAtTime
                            if (frame != null) {
                                val out = java.io.ByteArrayOutputStream()
                                frame.compress(Bitmap.CompressFormat.JPEG, 85, out)
                                frame.recycle()
                                return@withContext out.toByteArray()
                            }
                        }
                    } catch (_: Exception) {
                        // Fall through to sculpted vinyl cover artwork
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
            }
            renderVinylFallbackNotificationArtwork()
        }

        /**
         * Renders a high-contrast 320x320 studio vinyl cover bitmap so Android's media notification
         * always displays a rich background card even for songs/streams without embedded cover art.
         */
        internal fun renderVinylFallbackNotificationArtwork(): ByteArray? {
            return runCatching {
                val size = 320
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

                // Dark studio backdrop
                paint.shader = android.graphics.RadialGradient(
                    size * 0.5f,
                    size * 0.44f,
                    size * 0.72f,
                    intArrayOf(0xFF23252E.toInt(), 0xFF101116.toInt(), 0xFF070709.toInt()),
                    floatArrayOf(0f, 0.58f, 1f),
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
                paint.shader = null

                val cx = size * 0.5f
                val cy = size * 0.48f
                val discR = size * 0.39f

                // Black vinyl disc
                paint.color = 0xFF0C0D11.toInt()
                canvas.drawCircle(cx, cy, discR, paint)

                // Subtle concentric grooves
                paint.style = android.graphics.Paint.Style.STROKE
                paint.strokeWidth = 1.4f
                for (rStep in 1..14) {
                    val r = discR * (0.38f + rStep * 0.042f)
                    paint.color = if (rStep % 4 == 0) 0x24FFFFFF else 0x10FFFFFF
                    canvas.drawCircle(cx, cy, r, paint)
                }

                // Metallic brushed silver label
                paint.style = android.graphics.Paint.Style.FILL
                paint.shader = android.graphics.LinearGradient(
                    cx - discR * 0.34f,
                    cy - discR * 0.34f,
                    cx + discR * 0.34f,
                    cy + discR * 0.34f,
                    intArrayOf(0xFFE7ECF3.toInt(), 0xFFA2A9B7.toInt(), 0xFFD9C7E8.toInt(), 0xFFEAEFF6.toInt()),
                    null,
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, discR * 0.34f, paint)
                paint.shader = null

                // Dark collar + white spindle hole
                paint.color = 0xFF111217.toInt()
                canvas.drawCircle(cx, cy, discR * 0.14f, paint)
                paint.color = 0xFFF5F6FA.toInt()
                canvas.drawCircle(cx, cy, discR * 0.055f, paint)

                val out = java.io.ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                bmp.recycle()
                out.toByteArray()
            }.getOrNull()
        }
    }
}
