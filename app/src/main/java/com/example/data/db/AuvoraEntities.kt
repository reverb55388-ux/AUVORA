package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object PlaylistKind {
    const val MUSIC = "MUSIC"
    const val VIDEO = "VIDEO"
}

object MediaEntityType {
    const val TRACK = "TRACK"
    const val ALBUM = "ALBUM"
    const val EPISODE = "EPISODE"
    const val VIDEO = "VIDEO"
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val kind: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
)
data class PlaylistItemEntity(
    val playlistId: String,
    val mediaId: String,
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorites")
data class FavoriteMediaEntity(
    @PrimaryKey val mediaId: String,
    val mediaType: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey val mediaId: String,
    val mediaType: String,
    val playedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "hidden_artists")
data class HiddenArtistEntity(
    @PrimaryKey val artistId: String,
    val artistName: String,
    val hiddenAtMs: Long = System.currentTimeMillis(),
)
