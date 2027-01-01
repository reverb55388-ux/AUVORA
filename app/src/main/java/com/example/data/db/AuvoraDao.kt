package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AuvoraDao {

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY addedAtMs ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun deletePlaylistItems(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun deletePlaylistItem(playlistId: String, mediaId: String)

    @Query("SELECT * FROM favorites ORDER BY createdAtMs DESC")
    fun observeFavorites(): Flow<List<FavoriteMediaEntity>>

    @Query("SELECT COUNT(*) FROM favorites WHERE mediaId = :mediaId")
    suspend fun countFavorite(mediaId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteMediaEntity)

    @Query("DELETE FROM favorites WHERE mediaId = :mediaId")
    suspend fun deleteFavorite(mediaId: String)

    @Query("SELECT * FROM playback_history ORDER BY playedAtMs DESC")
    fun observeHistory(): Flow<List<PlaybackHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: PlaybackHistoryEntity)

    @Query("DELETE FROM playback_history WHERE mediaType = :mediaType")
    suspend fun clearHistoryByType(mediaType: String)

    @Query("SELECT * FROM hidden_artists ORDER BY hiddenAtMs DESC")
    fun observeHiddenArtists(): Flow<List<HiddenArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHiddenArtist(artist: HiddenArtistEntity)

    @Query("DELETE FROM hidden_artists WHERE artistId = :artistId")
    suspend fun deleteHiddenArtist(artistId: String)

    @Query("DELETE FROM hidden_artists")
    suspend fun clearHiddenArtists()

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_items ORDER BY addedAtMs ASC")
    suspend fun getAllPlaylistItemsOnce(): List<PlaylistItemEntity>

    @Query("SELECT * FROM favorites ORDER BY createdAtMs DESC")
    suspend fun getAllFavoritesOnce(): List<FavoriteMediaEntity>

    @Query("SELECT * FROM playback_history ORDER BY playedAtMs DESC")
    suspend fun getAllHistoryOnce(): List<PlaybackHistoryEntity>

    @Query("SELECT * FROM hidden_artists ORDER BY hiddenAtMs DESC")
    suspend fun getAllHiddenArtistsOnce(): List<HiddenArtistEntity>
}
