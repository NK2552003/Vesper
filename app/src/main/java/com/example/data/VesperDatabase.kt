package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RecentMediaEntity::class,
        StreamUrlEntity::class,
        LibraryFolderEntity::class,
        LibraryMediaEntity::class,
        FavoriteMediaEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        FollowedArtistEntity::class,
        ListeningEventEntity::class,
        RecentSearchEntity::class,
        PodcastShowEntity::class,
        PodcastEpisodeEntity::class,
        RadioStationEntity::class,
        AudiobookBookmarkEntity::class,
        TrackLyricsCacheEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class VesperDatabase : RoomDatabase() {
    abstract fun recentMediaDao(): RecentMediaDao
    abstract fun streamUrlDao(): StreamUrlDao
    abstract fun libraryDao(): LibraryDao
    abstract fun favoriteMediaDao(): FavoriteMediaDao
    abstract fun musicDao(): MusicDao
    abstract fun moreContentDao(): MoreContentDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stream_urls` (
                        `url` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `protocol` TEXT NOT NULL,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`url`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `library_folders` (
                        `treeUriString` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        `lastScannedAtMs` INTEGER NOT NULL,
                        `itemCount` INTEGER NOT NULL,
                        PRIMARY KEY(`treeUriString`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `library_media` (
                        `uriString` TEXT NOT NULL,
                        `folderTreeUri` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `mediaKind` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `dateModifiedMs` INTEGER NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `thumbnailPath` TEXT,
                        PRIMARY KEY(`uriString`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_folderTreeUri` ON `library_media` (`folderTreeUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_title` ON `library_media` (`title`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_dateModifiedMs` ON `library_media` (`dateModifiedMs`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_media` (
                        `uriString` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `mediaKind` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `thumbnailPath` TEXT,
                        `addedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`uriString`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive column additions on existing library tables
                db.execSQL("ALTER TABLE `library_folders` ADD COLUMN `isHidden` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `artist` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `album` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `albumArtist` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `genre` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `year` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `trackNumber` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `discNumber` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `bitrateKbps` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `sampleRateHz` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `mimeType` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `playCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `lastPlayedAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `dateAddedMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `rating` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `customTags` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `isPrivate` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library_media` ADD COLUMN `hasUserTagEdits` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_artist` ON `library_media` (`artist`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_album` ON `library_media` (`album`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_genre` ON `library_media` (`genre`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_media_playCount` ON `library_media` (`playCount`)")

                // Relational music tables
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlists` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `coverPath` TEXT,
                        `isSmart` INTEGER NOT NULL,
                        `smartRuleSpec` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlist_tracks` (
                        `playlistId` TEXT NOT NULL,
                        `trackUri` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`playlistId`, `trackUri`, `position`),
                        FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_playlistId` ON `playlist_tracks` (`playlistId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_trackUri` ON `playlist_tracks` (`trackUri`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `followed_artists` (
                        `artistId` TEXT NOT NULL,
                        `artistName` TEXT NOT NULL,
                        `followedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`artistId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listening_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackUri` TEXT NOT NULL,
                        `trackTitle` TEXT NOT NULL,
                        `artistId` TEXT NOT NULL,
                        `artistName` TEXT NOT NULL,
                        `albumId` TEXT NOT NULL,
                        `albumName` TEXT NOT NULL,
                        `genreName` TEXT NOT NULL,
                        `playedAtMs` INTEGER NOT NULL,
                        `listenedMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_events_playedAtMs` ON `listening_events` (`playedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_events_trackUri` ON `listening_events` (`trackUri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_events_artistId` ON `listening_events` (`artistId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recent_searches` (
                        `query` TEXT NOT NULL,
                        `searchedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`query`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_shows` (
                        `feedUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `lastRefreshedAtMs` INTEGER NOT NULL,
                        `subscribedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`feedUrl`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_episodes` (
                        `guid` TEXT NOT NULL,
                        `feedUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `publishedAtMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `isPlayed` INTEGER NOT NULL,
                        `localFilePath` TEXT,
                        `downloadedBytes` INTEGER NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        PRIMARY KEY(`guid`),
                        FOREIGN KEY(`feedUrl`) REFERENCES `podcast_shows`(`feedUrl`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_feedUrl` ON `podcast_episodes` (`feedUrl`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_publishedAtMs` ON `podcast_episodes` (`publishedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `radio_stations` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `country` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audiobook_bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackUri` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audiobook_bookmarks_trackUri` ON `audiobook_bookmarks` (`trackUri`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_lyrics_cache` (
                        `trackUri` TEXT NOT NULL,
                        `plainText` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`trackUri`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: VesperDatabase? = null

        fun getInstance(context: Context): VesperDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VesperDatabase::class.java,
                    "vesper_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
