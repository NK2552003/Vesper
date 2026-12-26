package com.example.playback

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.util.Locale

/**
 * Universal, format-agnostic Android share helper for Vesper.
 * Supports any local video or audio format (MP4, MKV, WEBM, AVI, MOV, TS, MP3, FLAC, M4A,
 * WAV, OGG, OPUS, AAC, etc.) from MediaStore, SAF DocumentTree, or direct file:// paths
 * via FileProvider, as well as network stream URLs (HTTP, HLS, RTSP).
 */
object VesperMediaShare {

    private val extensionMimeOverrides = mapOf(
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "avi" to "video/x-msvideo",
        "mov" to "video/quicktime",
        "ts" to "video/mp2t",
        "m2ts" to "video/mp2t",
        "3gp" to "video/3gpp",
        "flv" to "video/x-flv",
        "wmv" to "video/x-ms-wmv",
        "mp3" to "audio/mpeg",
        "flac" to "audio/flac",
        "wav" to "audio/wav",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "ogg" to "audio/ogg",
        "oga" to "audio/ogg",
        "opus" to "audio/opus",
        "wma" to "audio/x-ms-wma",
        "aiff" to "audio/aiff",
        "alac" to "audio/mp4"
    )

    fun resolveMimeType(
        context: Context,
        uri: Uri,
        title: String,
        mediaKind: MediaKind
    ): String {
        val resolverType = runCatching { context.contentResolver.getType(uri) }
            .getOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != "application/octet-stream" }
        if (resolverType != null) return resolverType

        val candidates = listOfNotNull(
            uri.lastPathSegment,
            title
        )
        for (candidate in candidates) {
            val dot = candidate.lastIndexOf('.')
            if (dot in 1 until candidate.length - 1) {
                val ext = candidate.substring(dot + 1).lowercase(Locale.ROOT)
                extensionMimeOverrides[ext]?.let { return it }
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
            }
        }

        return when (mediaKind) {
            MediaKind.VIDEO -> "video/*"
            MediaKind.AUDIO -> "audio/*"
            MediaKind.UNKNOWN -> "*/*"
        }
    }

    fun buildShareIntent(
        context: Context,
        uri: Uri,
        title: String,
        mediaKind: MediaKind,
        isNetworkStream: Boolean = isNetworkUri(uri)
    ): Intent {
        val cleanTitle = title.ifBlank { context.getString(R.string.app_name) }

        if (isNetworkStream || isNetworkUri(uri)) {
            return Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, cleanTitle)
                putExtra(Intent.EXTRA_TITLE, cleanTitle)
                putExtra(Intent.EXTRA_TEXT, uri.toString())
            }
        }

        val shareUri: Uri = if (uri.scheme.equals("file", ignoreCase = true)) {
            val filePath = uri.path
            if (!filePath.isNullOrBlank()) {
                runCatching {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(filePath)
                    )
                }.getOrElse { uri }
            } else {
                uri
            }
        } else {
            uri
        }

        val mimeType = resolveMimeType(
            context = context,
            uri = shareUri,
            title = cleanTitle,
            mediaKind = mediaKind
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_SUBJECT, cleanTitle)
            putExtra(Intent.EXTRA_TITLE, cleanTitle)
            // Attach ClipData so Android 10+ share sheets propagate FLAG_GRANT_READ_URI_PERMISSION reliably
            clipData = runCatching {
                ClipData.newUri(context.contentResolver, cleanTitle, shareUri)
            }.getOrElse {
                ClipData.newRawUri(cleanTitle, shareUri)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareMedia(
        context: Context,
        uri: Uri?,
        title: String,
        mediaKind: MediaKind,
        isNetworkStream: Boolean = false
    ): Boolean {
        if (uri == null) return false
        val baseIntent = buildShareIntent(
            context = context,
            uri = uri,
            title = title,
            mediaKind = mediaKind,
            isNetworkStream = isNetworkStream
        )
        val chooserTitle = context.getString(R.string.share_media_chooser_title)
        val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
