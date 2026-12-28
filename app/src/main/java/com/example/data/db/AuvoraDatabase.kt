package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        FavoriteMediaEntity::class,
        PlaybackHistoryEntity::class,
        HiddenArtistEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AuvoraDatabase : RoomDatabase() {
    abstract fun auvoraDao(): AuvoraDao

    companion object {
        @Volatile
        private var instance: AuvoraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hidden_artists` (
                        `artistId` TEXT NOT NULL,
                        `artistName` TEXT NOT NULL,
                        `hiddenAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`artistId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AuvoraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuvoraDatabase::class.java,
                    "auvora_media.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
