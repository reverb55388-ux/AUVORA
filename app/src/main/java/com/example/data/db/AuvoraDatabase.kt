package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        FavoriteMediaEntity::class,
        PlaybackHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AuvoraDatabase : RoomDatabase() {
    abstract fun auvoraDao(): AuvoraDao

    companion object {
        @Volatile
        private var instance: AuvoraDatabase? = null

        fun getInstance(context: Context): AuvoraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuvoraDatabase::class.java,
                    "auvora_media.db",
                ).build().also { instance = it }
            }
        }
    }
}
