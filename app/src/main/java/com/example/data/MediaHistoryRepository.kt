package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository abstracting local Room persistence for recently played media,
 * resume positions, and safe file accessibility checks for moved/deleted files.
 */
class MediaHistoryRepository(
    private val appContext: Context,
    private val dao: RecentMediaDao
) {
    val recentMedia: Flow<List<RecentMediaEntity>> = dao.observeRecentMedia()

    suspend fun getSavedPositionMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val record = dao.getByUri(uri.toString()) ?: return@withContext 0L
        com.example.playback.PlaylistQueueLogic.computeEffectiveResumePositionMs(
            savedPositionMs = record.lastPositionMs,
            durationMs = record.durationMs
        )
    }

    suspend fun recordOpened(
        uri: Uri,
        title: String,
        mediaKindName: String,
        positionMs: Long,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getByUri(uri.toString())
        val effectivePos = if (positionMs > 0L) positionMs else (existing?.lastPositionMs ?: 0L)
        val effectiveDur = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L)
        dao.upsert(
            RecentMediaEntity(
                uriString = uri.toString(),
                title = title,
                mediaKind = mediaKindName,
                lastPositionMs = effectivePos,
                durationMs = effectiveDur,
                lastPlayedAtMs = System.currentTimeMillis(),
                isMissing = false
            )
        )
    }

    suspend fun saveProgress(
        uri: Uri,
        title: String,
        mediaKindName: String,
        positionMs: Long,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        val uriKey = uri.toString()
        val existing = dao.getByUri(uriKey)
        if (existing == null) {
            dao.upsert(
                RecentMediaEntity(
                    uriString = uriKey,
                    title = title,
                    mediaKind = mediaKindName,
                    lastPositionMs = positionMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L),
                    lastPlayedAtMs = System.currentTimeMillis(),
                    isMissing = false
                )
            )
        } else {
            dao.updateProgress(
                uriString = uriKey,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                playedAtMs = System.currentTimeMillis()
            )
        }
    }

    suspend fun markMissing(uri: Uri, isMissing: Boolean) = withContext(Dispatchers.IO) {
        dao.setMissingStatus(uri.toString(), isMissing)
    }

    suspend fun removeRecent(uriString: String) = withContext(Dispatchers.IO) {
        dao.deleteByUri(uriString)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    /**
     * Verifies whether a persisted SAF or file URI is still readable on this device.
     * Returns false when the file has been moved, deleted, or its permission revoked.
     */
    suspend fun isUriAccessible(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun refreshAvailability(items: List<RecentMediaEntity>) = withContext(Dispatchers.IO) {
        for (item in items) {
            val accessible = isUriAccessible(Uri.parse(item.uriString))
            val shouldBeMissing = !accessible
            if (item.isMissing != shouldBeMissing) {
                dao.setMissingStatus(item.uriString, shouldBeMissing)
            }
        }
    }
}
