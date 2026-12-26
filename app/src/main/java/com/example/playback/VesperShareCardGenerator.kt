package com.example.playback

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Generates high-resolution 1080x1350 branded Vesper PNG cards for sharing a song
 * or selected lyric quote lines via Android's native share sheet (FileProvider).
 */
object VesperShareCardGenerator {

    const val CARD_WIDTH: Int = 1080
    const val CARD_HEIGHT: Int = 1350

    fun renderShareCardBitmap(
        title: String,
        artist: String,
        album: String = "",
        lyricLines: List<String> = emptyList(),
        artworkBitmap: Bitmap? = null,
        accentArgb: Int = 0xFFD8B986.toInt(),
        backgroundArgb: Int = 0xFF141418.toInt()
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeTitle = title.trim().ifBlank { "Untitled Track" }
        val safeArtist = artist.trim().ifBlank { "Unknown Artist" }
        val cleanLyrics = lyricLines.map { it.trim() }.filter { it.isNotEmpty() }.take(4)

        // 1. Studio solid-to-deep editorial background gradient (no glass blur)
        val topBg = blendColor(backgroundArgb, accentArgb, 0.22f)
        val bottomBg = darkenColor(backgroundArgb, 0.72f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                CARD_WIDTH.toFloat(),
                CARD_HEIGHT.toFloat(),
                intArrayOf(topBg, backgroundArgb, bottomBg),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Outer editorial frame card
        val frameRect = RectF(56f, 56f, CARD_WIDTH - 56f, CARD_HEIGHT - 56f)
        val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blendColor(backgroundArgb, Color.WHITE, 0.04f)
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(frameRect, 44f, 44f, frameFill)
        canvas.drawRoundRect(frameRect, 44f, 44f, frameStroke)

        val hasLyrics = cleanLyrics.isNotEmpty()
        val contentLeft = 108f
        val contentRight = CARD_WIDTH - 108f
        val contentWidth = (contentRight - contentLeft).toInt()

        if (hasLyrics) {
            // Lyric Quote Card Layout: compact artwork + track header at top, large lyric quote in center
            val artSize = 156f
            val artRect = RectF(contentLeft, 118f, contentLeft + artSize, 118f + artSize)
            drawArtwork(canvas, artRect, artworkBitmap, accentArgb, cornerRadius = 24f)

            val metaLeft = artRect.right + 32f
            val metaWidth = (contentRight - metaLeft).toInt().coerceAtLeast(240)
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 255, 255, 255)
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            drawWrappedText(canvas, safeTitle, titlePaint, metaLeft, 134f, metaWidth, maxLines = 2)
            drawWrappedText(
                canvas,
                listOf(safeArtist, album.trim()).filter { it.isNotBlank() }.joinToString(" • "),
                artistPaint,
                metaLeft,
                224f,
                metaWidth,
                maxLines = 1
            )

            // Accent quote bar
            val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            canvas.drawRoundRect(RectF(contentLeft, 336f, contentLeft + 76f, 344f), 4f, 4f, accentBarPaint)

            // Large bold lyric quote block
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (cleanLyrics.size <= 2) 64f else 52f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val quoteText = cleanLyrics.joinToString("\n\n")
            drawWrappedText(canvas, quoteText, quotePaint, contentLeft, 392f, contentWidth, maxLines = 10)
        } else {
            // Song Card Layout: large centerpiece artwork + track & artist footer
            val artSize = min(contentWidth.toFloat(), 740f)
            val artLeft = (CARD_WIDTH - artSize) / 2f
            val artTop = 128f
            val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
            drawArtwork(canvas, artRect, artworkBitmap, accentArgb, cornerRadius = 36f)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 56f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentArgb
                textSize = 38f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val albumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 255, 255, 255)
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            drawWrappedText(canvas, safeTitle, titlePaint, contentLeft, artRect.bottom + 64f, contentWidth, maxLines = 2)
            drawWrappedText(canvas, safeArtist, artistPaint, contentLeft, artRect.bottom + 188f, contentWidth, maxLines = 1)
            if (album.isNotBlank()) {
                drawWrappedText(canvas, album.trim(), albumPaint, contentLeft, artRect.bottom + 242f, contentWidth, maxLines = 1)
            }
        }

        // Bottom Vesper signature badge
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, CARD_HEIGHT - 168f, contentRight, CARD_HEIGHT - 168f, dividerPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        canvas.drawCircle(contentLeft + 14f, CARD_HEIGHT - 118f, 10f, dotPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 30f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("VESPER", contentLeft + 40f, CARD_HEIGHT - 108f, brandPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 255, 255, 255)
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            if (hasLyrics) "LYRIC CARD" else "NOW PLAYING",
            contentRight,
            CARD_HEIGHT - 108f,
            tagPaint
        )

        return bitmap
    }

    fun shareSongOrLyricCard(
        context: Context,
        title: String,
        artist: String,
        album: String = "",
        lyricLines: List<String> = emptyList(),
        artworkBitmap: Bitmap? = null,
        accentArgb: Int = 0xFFD8B986.toInt(),
        backgroundArgb: Int = 0xFF141418.toInt()
    ): Boolean {
        return runCatching {
            val bitmap = renderShareCardBitmap(
                title = title,
                artist = artist,
                album = album,
                lyricLines = lyricLines,
                artworkBitmap = artworkBitmap,
                accentArgb = accentArgb,
                backgroundArgb = backgroundArgb
            )
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "vesper_card_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Vesper Card").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun renderYearlyRecapBitmap(
        stats: com.example.data.MusicStatsSummary,
        yearLabel: String,
        accentArgb: Int = 0xFFD8B986.toInt(),
        backgroundArgb: Int = 0xFF141418.toInt()
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val topBg = blendColor(backgroundArgb, accentArgb, 0.28f)
        val bottomBg = darkenColor(backgroundArgb, 0.68f)
        canvas.drawRect(
            0f,
            0f,
            CARD_WIDTH.toFloat(),
            CARD_HEIGHT.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                    intArrayOf(topBg, backgroundArgb, bottomBg),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val frameRect = RectF(56f, 56f, CARD_WIDTH - 56f, CARD_HEIGHT - 56f)
        canvas.drawRoundRect(
            frameRect,
            44f,
            44f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blendColor(backgroundArgb, Color.WHITE, 0.04f) }
        )
        canvas.drawRoundRect(
            frameRect,
            44f,
            44f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = Color.argb(52, 255, 255, 255)
            }
        )

        val left = 108f
        val contentWidth = (CARD_WIDTH - 216)

        val eyebrowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        canvas.drawText("VESPER RECAP $yearLabel", left, 162f, eyebrowPaint)

        val hours = stats.totalListenedMs / 3_600_000.0
        val minutes = (stats.totalListenedMs / 60_000L).coerceAtLeast(0L)
        val heroValue = if (hours >= 1.0) String.format(java.util.Locale.US, "%.1f hrs", hours) else "${minutes}m"

        val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 96f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(heroValue, left, 286f, heroPaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 235, 232, 224)
            textSize = 34f
        }
        canvas.drawText(
            "${stats.totalPlays} plays  •  ${stats.longestStreakDays}-day best streak",
            left,
            344f,
            subPaint
        )

        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 230, 228, 220)
            textSize = 28f
        }

        // Top Artist
        canvas.drawText("TOP ARTIST", left, 456f, sectionPaint)
        val topArtist = stats.topArtists.firstOrNull()
        drawWrappedText(
            canvas = canvas,
            text = topArtist?.first?.name ?: "Build your listening history",
            paint = itemPaint,
            x = left,
            y = 478f,
            width = contentWidth,
            maxLines = 1
        )
        if (topArtist != null) {
            canvas.drawText("${topArtist.second} plays", left, 566f, metaPaint)
        }

        // Top Tracks
        canvas.drawText("TOP SONGS", left, 658f, sectionPaint)
        val topTracks = stats.topTracks.take(4)
        if (topTracks.isEmpty()) {
            canvas.drawText("Play tracks in Vesper to unlock your top songs.", left, 712f, metaPaint)
        } else {
            topTracks.forEachIndexed { idx, (track, plays) ->
                val y = 716f + idx * 82f
                drawWrappedText(
                    canvas = canvas,
                    text = "${idx + 1}. ${track.title}",
                    paint = itemPaint.apply { textSize = 34f },
                    x = left,
                    y = y - 34f,
                    width = contentWidth,
                    maxLines = 1
                )
                canvas.drawText("${track.artistName} • $plays plays", left + 36f, y + 26f, metaPaint)
            }
        }

        // Top Genres
        canvas.drawText("TOP GENRES", left, 1084f, sectionPaint)
        val genreSummary = stats.topGenres.take(3).joinToString("  •  ") { it.first }
            .ifBlank { "Your local music tastes" }
        drawWrappedText(
            canvas = canvas,
            text = genreSummary,
            paint = subPaint,
            x = left,
            y = 1106f,
            width = contentWidth,
            maxLines = 2
        )

        // Brand footer
        canvas.drawText("LISTENING PRIVATE ON-DEVICE • VESPER", left, CARD_HEIGHT - 102f, eyebrowPaint.apply { textSize = 24f })
        return bitmap
    }

    fun shareYearlyRecapCard(
        context: Context,
        stats: com.example.data.MusicStatsSummary,
        yearLabel: String,
        accentArgb: Int = 0xFFD8B986.toInt(),
        backgroundArgb: Int = 0xFF141418.toInt()
    ): Boolean {
        return runCatching {
            val bitmap = renderYearlyRecapBitmap(
                stats = stats,
                yearLabel = yearLabel,
                accentArgb = accentArgb,
                backgroundArgb = backgroundArgb
            )
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "vesper_recap_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Vesper $yearLabel Recap")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Vesper Recap").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun drawArtwork(
        canvas: Canvas,
        rect: RectF,
        artworkBitmap: Bitmap?,
        accentArgb: Int,
        cornerRadius: Float
    ) {
        val saveCount = canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        if (artworkBitmap != null && !artworkBitmap.isRecycled) {
            val scale = maxOf(
                rect.width() / artworkBitmap.width.coerceAtLeast(1),
                rect.height() / artworkBitmap.height.coerceAtLeast(1)
            )
            val drawW = artworkBitmap.width * scale
            val drawH = artworkBitmap.height * scale
            val dx = rect.centerX() - drawW / 2f
            val dy = rect.centerY() - drawH / 2f
            val dst = RectF(dx, dy, dx + drawW, dy + drawH)
            canvas.drawBitmap(artworkBitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left,
                    rect.top,
                    rect.right,
                    rect.bottom,
                    blendColor(0xFF1D1D24.toInt(), accentArgb, 0.35f),
                    0xFF111116.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, fallbackPaint)
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.argb(120, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb))
            }
            canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.28f, ringPaint)
            canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.08f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentArgb
            })
        }
        canvas.restoreToCount(saveCount)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(55, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        maxLines: Int
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(60))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setLineSpacing(6f, 1.08f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun blendColor(base: Int, overlay: Int, ratio: Float): Int {
        val clamped = ratio.coerceIn(0f, 1f)
        val inv = 1f - clamped
        val r = (Color.red(base) * inv + Color.red(overlay) * clamped).toInt().coerceIn(0, 255)
        val g = (Color.green(base) * inv + Color.green(overlay) * clamped).toInt().coerceIn(0, 255)
        val b = (Color.blue(base) * inv + Color.blue(overlay) * clamped).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
