package com.example.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ParsedPodcastEpisode(
    val guid: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val publishedAtMs: Long,
    val durationMs: Long
)

data class ParsedPodcastFeed(
    val feedUrl: String,
    val title: String,
    val author: String,
    val description: String,
    val artworkUrl: String?,
    val episodes: List<ParsedPodcastEpisode>
)

/**
 * Pure RSS 2.0 + iTunes namespace + Atom XML podcast feed parser using Android's built-in
 * XmlPullParser. Extracts show metadata, artwork URL, and audio enclosure episodes with
 * normalized timestamps and durations.
 */
object RssPodcastParser {

    private val datePatterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "dd MMM yyyy HH:mm:ss Z",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd"
    )

    fun parse(feedUrl: String, xmlContent: String): ParsedPodcastFeed? = runCatching {
        val trimmed = xmlContent.trim()
        if (trimmed.isEmpty()) return null

        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(trimmed))

        var showTitle = ""
        var showAuthor = ""
        var showDescription = ""
        var showArtwork: String? = null

        var inItem = false
        var inChannelImage = false
        var currentTag = ""

        var itemGuid = ""
        var itemTitle = ""
        var itemDesc = ""
        var itemAudioUrl = ""
        var itemPubDate = ""
        var itemDuration = ""

        val episodes = mutableListOf<ParsedPodcastEpisode>()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.US)
                    currentTag = tag
                    when (tag) {
                        "item", "entry" -> {
                            inItem = true
                            itemGuid = ""
                            itemTitle = ""
                            itemDesc = ""
                            itemAudioUrl = ""
                            itemPubDate = ""
                            itemDuration = ""
                        }
                        "image" -> {
                            if (!inItem) inChannelImage = true
                        }
                        "itunes:image" -> {
                            val href = parser.getAttributeValue(null, "href")?.trim()
                            if (!inItem && !href.isNullOrBlank() && showArtwork.isNullOrBlank()) {
                                showArtwork = href
                            }
                        }
                        "enclosure", "media:content" -> {
                            if (inItem) {
                                val url = parser.getAttributeValue(null, "url")?.trim().orEmpty()
                                val type = parser.getAttributeValue(null, "type")?.lowercase(Locale.US).orEmpty()
                                if (url.isNotBlank() && (itemAudioUrl.isBlank() || type.startsWith("audio/"))) {
                                    itemAudioUrl = url
                                }
                            }
                        }
                        "link" -> {
                            if (inItem) {
                                val rel = parser.getAttributeValue(null, "rel")?.lowercase(Locale.US).orEmpty()
                                val href = parser.getAttributeValue(null, "href")?.trim().orEmpty()
                                val type = parser.getAttributeValue(null, "type")?.lowercase(Locale.US).orEmpty()
                                if (rel == "enclosure" && href.isNotBlank() && (type.isEmpty() || type.startsWith("audio/"))) {
                                    itemAudioUrl = href
                                }
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        if (inItem) {
                            when (currentTag) {
                                "title" -> if (itemTitle.isBlank()) itemTitle = text
                                "guid", "id" -> if (itemGuid.isBlank()) itemGuid = text
                                "description", "summary", "itunes:summary", "content:encoded" -> {
                                    if (itemDesc.isBlank()) itemDesc = stripHtml(text)
                                }
                                "pubdate", "published", "updated" -> if (itemPubDate.isBlank()) itemPubDate = text
                                "itunes:duration" -> if (itemDuration.isBlank()) itemDuration = text
                            }
                        } else if (inChannelImage) {
                            if (currentTag == "url" && showArtwork.isNullOrBlank()) {
                                showArtwork = text
                            }
                        } else {
                            when (currentTag) {
                                "title" -> if (showTitle.isBlank()) showTitle = text
                                "itunes:author", "author", "managingeditor", "dc:creator" -> {
                                    if (showAuthor.isBlank()) showAuthor = text
                                }
                                "description", "subtitle", "itunes:summary" -> {
                                    if (showDescription.isBlank()) showDescription = stripHtml(text)
                                }
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.US)
                    if (tag == "item" || tag == "entry") {
                        if (itemAudioUrl.isNotBlank()) {
                            val stableGuid = itemGuid.ifBlank { "${feedUrl}::${itemAudioUrl}" }
                            episodes.add(
                                ParsedPodcastEpisode(
                                    guid = stableGuid,
                                    title = itemTitle.ifBlank { "Untitled Episode" },
                                    description = itemDesc,
                                    audioUrl = itemAudioUrl,
                                    publishedAtMs = parseDateMs(itemPubDate),
                                    durationMs = parseDurationMs(itemDuration)
                                )
                            )
                        }
                        inItem = false
                    } else if (tag == "image") {
                        inChannelImage = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        if (episodes.isEmpty()) return null

        ParsedPodcastFeed(
            feedUrl = feedUrl.trim(),
            title = showTitle.ifBlank { "Podcast Feed" },
            author = showAuthor,
            description = showDescription,
            artworkUrl = showArtwork,
            episodes = episodes
        )
    }.getOrNull()

    internal fun parseDurationMs(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        clean.toLongOrNull()?.let { secs ->
            return (secs * 1_000L).coerceAtLeast(0L)
        }
        val parts = clean.split(':').mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> ((parts[0] * 3600L) + (parts[1] * 60L) + parts[2]) * 1_000L
            2 -> ((parts[0] * 60L) + parts[1]) * 1_000L
            else -> 0L
        }.coerceAtLeast(0L)
    }

    internal fun parseDateMs(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        for (pattern in datePatterns) {
            runCatching {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = true
                }
                val parsed = fmt.parse(clean)
                if (parsed != null) return parsed.time
            }
        }
        return 0L
    }

    private fun stripHtml(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
