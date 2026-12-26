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
        FavoriteMediaEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class VesperDatabase : RoomDatabase() {
    abstract fun recentMediaDao(): RecentMediaDao
    abstract fun streamUrlDao(): StreamUrlDao
    abstract fun libraryDao(): LibraryDao
    abstract fun favoriteMediaDao(): FavoriteMediaDao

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

        @Volatile
        private var instance: VesperDatabase? = null

        fun getInstance(context: Context): VesperDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VesperDatabase::class.java,
                    "vesper_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
