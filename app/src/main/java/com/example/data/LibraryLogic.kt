package com.example.data

import com.example.playback.MediaKind
import java.text.DateFormat
import java.util.Date
import java.util.Locale

enum class LibraryTab {
    VIDEOS,
    AUDIO,
    FOLDERS
}

enum class LibraryViewMode {
    GRID,
    LIST
}

enum class LibraryQualityFilter {
    ALL,
    ULTRA_HD,
    HD,
    LONG
}

enum class LibrarySortOrder {
    NAME_ASC,
    NAME_DESC,
    DATE_NEWEST,
    DURATION_DESC,
    SIZE_DESC
}

enum class LibraryMediaFilter {
    ALL,
    VIDEO,
    AUDIO
}

data class LibraryFolderGroup(
    val bucketKey: String,
    val rootTreeUri: String,
    val displayName: String,
    val parentLabel: String?,
    val itemCount: Int,
    val coverThumbnailPath: String?
)

/**
 * Pure, deterministic Media Library filtering, sorting, folder-wise grouping,
 * resolution classification, and file size formatting helpers.
 */
object LibraryLogic {

    private const val LONG_VIDEO_THRESHOLD_MS = 10L * 60L * 1000L // 10 minutes
    private const val LONG_AUDIO_THRESHOLD_MS = 5L * 60L * 1000L  // 5 minutes
    const val SUBFOLDER_PREFIX = "sub::"

    private val EXCLUDED_AUDIO_FOLDER_TOKENS = listOf(
        "whatsapp voice notes",
        "whatsapp audio",
        "telegram audio",
        "telegram voice",
        "voice notes",
        "voicenotes",
        "voice_notes",
        "voice recorder",
        "voicerecorder",
        "voice_recorder",
        "sound_recorder",
        "soundrecorder",
        "call recordings",
        "call recording",
        "callrecording",
        "call_recordings",
        "call_rec",
        "callrec",
        "recordings",
        "record",
        "ringtones",
        "notifications",
        "alarms",
        "dictaphone",
        "audio_notes",
        "audionotes",
        "voicemail",
        "whatsapp/media/whatsapp voice notes",
        "whatsapp/media/whatsapp audio"
    )

    private val VOICE_NOTE_EXTENSIONS = listOf(
        ".amr", ".3gpp", ".awb", ".qcp", ".spx"
    )

    private val VOICE_NOTE_FILENAME_PREFIXES = listOf(
        "ptt-",
        "aud-20",
        "voice_",
        "voice-",
        "voice ",
        "vn_",
        "vn-",
        "recording_",
        "recording-",
        "recording ",
        "rec_",
        "call_",
        "call-",
        "call ",
        "memo_",
        "memo-"
    )

    /**
     * Returns true when an audio file is a messaging voice note, call recording,
     * voice recorder clip, or Android system tone (ringtone/alarm/notification)
     * that should NOT clutter the user's media library.
     */
    fun isVoiceNoteOrSystemAudio(
        folderPath: String?,
        fileName: String,
        durationMs: Long = 0L,
        isRingtone: Boolean = false,
        isAlarm: Boolean = false,
        isNotification: Boolean = false,
        isRecording: Boolean = false
    ): Boolean {
        if (isRingtone || isAlarm || isNotification || isRecording) return true

        val lowerName = fileName.trim().lowercase(Locale.US)
        if (VOICE_NOTE_EXTENSIONS.any { lowerName.endsWith(it) }) return true
        if (VOICE_NOTE_FILENAME_PREFIXES.any { lowerName.startsWith(it) }) return true
        if (lowerName.contains("wa0") && (lowerName.endsWith(".opus") || lowerName.endsWith(".ogg") || lowerName.endsWith(".m4a"))) {
            return true
        }

        val normalizedPath = folderPath
            ?.replace('\\', '/')
            ?.trim('/')
            ?.lowercase(Locale.US)
            .orEmpty()

        if (normalizedPath.isNotEmpty()) {
            val segments = normalizedPath.split('/').filter { it.isNotBlank() }
            if (segments.any { seg ->
                    seg in setOf(
                        "ringtones", "notifications", "alarms", "recordings", "record",
                        "call", "calls", "callrecording", "callrecordings", "call_rec",
                        "voicenotes", "voice_notes", "voicerecorder", "voice_recorder",
                        "sound_recorder", "soundrecorder", "voicemail", "dictaphone"
                    )
                }
            ) {
                return true
            }
            if (EXCLUDED_AUDIO_FOLDER_TOKENS.any { token -> normalizedPath.contains(token) }) {
                return true
            }
        }

        // Short .opus / .ogg clips (< 30s) outside dedicated Music/Podcasts folders are typically voice notes or UI sounds
        if ((lowerName.endsWith(".opus") || lowerName.endsWith(".ogg")) &&
            durationMs in 1L..29_999L &&
            !normalizedPath.contains("music") &&
            !normalizedPath.contains("podcast") &&
            !normalizedPath.contains("audiobook")
        ) {
            return true
        }

        return false
    }

    /**
     * Resolves a media item's folder bucket key and display name.
     * When a user grants a parent directory containing nested subfolders via SAF,
     * each subfolder automatically gets its own folder bucket so Home and Library
     * present media organized folder-wise.
     */
    fun resolveFolderBucket(
        item: LibraryMediaEntity,
        rootFolderName: String
    ): Triple<String, String, String?> {
        val decodedDocPath = extractDecodedSafDocumentPath(item.uriString)
        val decodedTreePath = extractDecodedSafTreePath(item.folderTreeUri)
        if (decodedDocPath != null) {
            val lastSlash = decodedDocPath.lastIndexOf('/')
            if (lastSlash > 0) {
                val parentDir = decodedDocPath.substring(0, lastSlash)
                val isSameAsRoot = decodedTreePath != null &&
                    parentDir.equals(decodedTreePath, ignoreCase = true)
                if (!isSameAsRoot) {
                    val folderName = parentDir.substringAfterLast('/').substringAfterLast(':')
                    if (folderName.isNotBlank()) {
                        val grandParent = parentDir.substringBeforeLast('/', "")
                            .substringAfterLast('/')
                            .substringAfterLast(':')
                            .takeIf { it.isNotBlank() && !it.equals(folderName, ignoreCase = true) }
                        return Triple("$SUBFOLDER_PREFIX$parentDir", folderName, grandParent)
                    }
                }
            }
        }
        if (item.folderTreeUri.startsWith(LibraryRepository.STORAGE_BUCKET_PREFIX)) {
            val relPath = item.folderTreeUri
                .removePrefix(LibraryRepository.STORAGE_BUCKET_PREFIX)
                .trim('/')
            if (relPath.isNotBlank()) {
                val folderName = relPath.substringAfterLast('/').ifBlank { rootFolderName }
                val grandParent = relPath.substringBeforeLast('/', "")
                    .substringAfterLast('/')
                    .takeIf { it.isNotBlank() && !it.equals(folderName, ignoreCase = true) }
                return Triple(item.folderTreeUri, folderName, grandParent)
            }
        }
        return Triple(item.folderTreeUri, rootFolderName, null)
    }

    /**
     * Organizes indexed media and granted roots into sorted folder cards for Home & Library.
     */
    fun buildFolderGroups(
        folders: List<LibraryFolderEntity>,
        mediaItems: List<LibraryMediaEntity>
    ): List<LibraryFolderGroup> {
        val rootNamesByUri = folders.associate { it.treeUriString to it.displayName }
        val grouped = linkedMapOf<String, MutableList<LibraryMediaEntity>>()
        val metaByKey = linkedMapOf<String, Triple<String, String, String?>>() // rootTreeUri, displayName, parentLabel

        for (item in mediaItems) {
            val rootName = rootNamesByUri[item.folderTreeUri] ?: "Media Folder"
            val (bucketKey, name, parentLabel) = resolveFolderBucket(item, rootName)
            grouped.getOrPut(bucketKey) { mutableListOf() }.add(item)
            metaByKey.putIfAbsent(bucketKey, Triple(item.folderTreeUri, name, parentLabel))
        }

        // Preserve granted folders that currently have zero media so users still see them
        for (folder in folders) {
            val hasRootOrSubItems = metaByKey.values.any { it.first == folder.treeUriString }
            if (!hasRootOrSubItems) {
                grouped.putIfAbsent(folder.treeUriString, mutableListOf())
                metaByKey.putIfAbsent(
                    folder.treeUriString,
                    Triple(folder.treeUriString, folder.displayName, null)
                )
            }
        }

        return grouped.map { (key, items) ->
            val (rootUri, name, parentLabel) = metaByKey.getValue(key)
            val cover = items.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
            LibraryFolderGroup(
                bucketKey = key,
                rootTreeUri = rootUri,
                displayName = name,
                parentLabel = parentLabel,
                itemCount = items.size,
                coverThumbnailPath = cover
            )
        }.sortedWith(
            compareByDescending<LibraryFolderGroup> { it.itemCount > 0 }
                .thenBy { it.displayName.lowercase(Locale.US) }
        )
    }

    fun filterAndSort(
        items: List<LibraryMediaEntity>,
        query: String,
        filter: LibraryMediaFilter,
        sortOrder: LibrarySortOrder
    ): List<LibraryMediaEntity> {
        val trimmedQuery = query.trim().lowercase(Locale.US)

        val filtered = items.filter { item ->
            val matchesFilter = when (filter) {
                LibraryMediaFilter.ALL -> true
                LibraryMediaFilter.VIDEO -> item.mediaKind == MediaKind.VIDEO.name
                LibraryMediaFilter.AUDIO -> item.mediaKind == MediaKind.AUDIO.name
            }
            if (!matchesFilter) return@filter false
            if (trimmedQuery.isEmpty()) true
            else item.title.lowercase(Locale.US).contains(trimmedQuery)
        }

        return sortItems(filtered, sortOrder)
    }

    fun filterAndSortForTab(
        items: List<LibraryMediaEntity>,
        tab: LibraryTab,
        selectedFolderUri: String?,
        query: String,
        qualityFilter: LibraryQualityFilter,
        sortOrder: LibrarySortOrder
    ): List<LibraryMediaEntity> {
        val trimmedQuery = query.trim().lowercase(Locale.US)

        val filtered = items.filter { item ->
            val matchesTab = when (tab) {
                LibraryTab.VIDEOS -> item.mediaKind == MediaKind.VIDEO.name
                LibraryTab.AUDIO -> item.mediaKind == MediaKind.AUDIO.name
                LibraryTab.FOLDERS -> when {
                    selectedFolderUri == null -> true
                    selectedFolderUri.startsWith(SUBFOLDER_PREFIX) -> {
                        val expectedDir = selectedFolderUri.removePrefix(SUBFOLDER_PREFIX)
                        val decodedDoc = extractDecodedSafDocumentPath(item.uriString)
                        val parentDir = decodedDoc?.substringBeforeLast('/', "")
                        parentDir != null && parentDir.equals(expectedDir, ignoreCase = true)
                    }
                    else -> item.folderTreeUri == selectedFolderUri
                }
            }
            if (!matchesTab) return@filter false

            val matchesQuality = when (qualityFilter) {
                LibraryQualityFilter.ALL -> true
                LibraryQualityFilter.ULTRA_HD -> maxOf(item.width, item.height) >= 3600 || minOf(item.width, item.height) >= 2000
                LibraryQualityFilter.HD -> maxOf(item.width, item.height) in 1200..3599
                LibraryQualityFilter.LONG -> {
                    val threshold = if (item.mediaKind == MediaKind.AUDIO.name) {
                        LONG_AUDIO_THRESHOLD_MS
                    } else {
                        LONG_VIDEO_THRESHOLD_MS
                    }
                    item.durationMs >= threshold
                }
            }
            if (!matchesQuality) return@filter false

            if (trimmedQuery.isEmpty()) true
            else item.title.lowercase(Locale.US).contains(trimmedQuery)
        }

        return sortItems(filtered, sortOrder)
    }

    private fun extractDecodedSafDocumentPath(uriString: String): String? {
        val marker = "/document/"
        val idx = uriString.indexOf(marker)
        if (idx < 0) return null
        val encoded = uriString.substring(idx + marker.length).substringBefore('?')
        return decodePercentPath(encoded).takeIf { it.isNotBlank() }
    }

    private fun extractDecodedSafTreePath(treeUriString: String): String? {
        val marker = "/tree/"
        val idx = treeUriString.indexOf(marker)
        if (idx < 0) return null
        val encoded = treeUriString.substring(idx + marker.length).substringBefore('/').substringBefore('?')
        return decodePercentPath(encoded).takeIf { it.isNotBlank() }
    }

    private fun decodePercentPath(raw: String): String {
        return try {
            java.net.URLDecoder.decode(raw, "UTF-8")
        } catch (_: Exception) {
            raw
        }
    }

    private fun sortItems(
        items: List<LibraryMediaEntity>,
        sortOrder: LibrarySortOrder
    ): List<LibraryMediaEntity> {
        return when (sortOrder) {
            LibrarySortOrder.NAME_ASC -> items.sortedBy { it.title.lowercase(Locale.US) }
            LibrarySortOrder.NAME_DESC -> items.sortedByDescending { it.title.lowercase(Locale.US) }
            LibrarySortOrder.DATE_NEWEST -> items.sortedWith(
                compareByDescending<LibraryMediaEntity> { it.dateModifiedMs }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
            LibrarySortOrder.DURATION_DESC -> items.sortedWith(
                compareByDescending<LibraryMediaEntity> { it.durationMs }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
            LibrarySortOrder.SIZE_DESC -> items.sortedWith(
                compareByDescending<LibraryMediaEntity> { it.sizeBytes }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
        }
    }

    /**
     * Classifies video dimensions into a concise display quality tag (8K, 4K, 2K, 1080p, 720p, SD),
     * optionally appending HDR when 10-bit HDR transfer metadata is present.
     */
    fun classifyVideoResolution(width: Int, height: Int, isHdr: Boolean = false): String? {
        val longest = maxOf(width, height)
        val shortest = minOf(width, height)
        if (longest <= 0 || shortest <= 0) return null

        val tier = when {
            longest >= 7200 || shortest >= 4000 -> "8K"
            longest >= 3600 || shortest >= 2000 -> "4K"
            longest >= 2400 || shortest >= 1350 -> "2K"
            longest >= 1800 || shortest >= 1000 -> "1080p"
            longest >= 1200 || shortest >= 680 -> "720p"
            else -> "${shortest}p"
        }
        return if (isHdr) "$tier HDR" else tier
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatModifiedDate(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
            .format(Date(epochMs))
    }
}
