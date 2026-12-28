package com.example.data.db

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class PlaylistWithItems(
    val playlist: PlaylistEntity,
    val mediaIds: List<String>,
)

class AuvoraLibraryRepository(private val dao: AuvoraDao) {

    val playlistsWithItemsFlow: Flow<List<PlaylistWithItems>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistItems(),
    ) { playlists, items ->
        val itemsByPlaylist = items.groupBy { it.playlistId }
        playlists.map { playlist ->
            PlaylistWithItems(
                playlist = playlist,
                mediaIds = itemsByPlaylist[playlist.id].orEmpty().map { it.mediaId },
            )
        }
    }

    val musicPlaylistsFlow: Flow<List<PlaylistWithItems>> = playlistsWithItemsFlow.map { list ->
        list.filter { it.playlist.kind == PlaylistKind.MUSIC }
    }

    val videoPlaylistsFlow: Flow<List<PlaylistWithItems>> = playlistsWithItemsFlow.map { list ->
        list.filter { it.playlist.kind == PlaylistKind.VIDEO }
    }

    val favoritesFlow: Flow<List<FavoriteMediaEntity>> = dao.observeFavorites()

    val favoriteTrackIdsFlow: Flow<Set<String>> = favoritesFlow.map { list ->
        list.filter { it.mediaType == MediaEntityType.TRACK }.map { it.mediaId }.toSet()
    }

    val favoriteAlbumIdsFlow: Flow<Set<String>> = favoritesFlow.map { list ->
        list.filter { it.mediaType == MediaEntityType.ALBUM }.map { it.mediaId }.toSet()
    }

    val favoriteEpisodeIdsFlow: Flow<Set<String>> = favoritesFlow.map { list ->
        list.filter { it.mediaType == MediaEntityType.EPISODE }.map { it.mediaId }.toSet()
    }

    val favoriteVideoUrisFlow: Flow<Set<String>> = favoritesFlow.map { list ->
        list.filter { it.mediaType == MediaEntityType.VIDEO }.map { it.mediaId }.toSet()
    }

    val musicHistoryFlow: Flow<List<PlaybackHistoryEntity>> = dao.observeHistory().map { list ->
        list.filter { it.mediaType == MediaEntityType.TRACK }.take(40)
    }

    val videoHistoryFlow: Flow<List<PlaybackHistoryEntity>> = dao.observeHistory().map { list ->
        list.filter { it.mediaType == MediaEntityType.VIDEO }.take(40)
    }

    suspend fun createPlaylist(
        id: String,
        title: String,
        description: String,
        kind: String,
    ) {
        dao.insertPlaylist(
            PlaylistEntity(
                id = id,
                title = title,
                description = description,
                kind = kind,
            ),
        )
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylistItems(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addMediaToPlaylist(playlistId: String, mediaId: String) {
        dao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaId = mediaId,
            ),
        )
    }

    suspend fun removeMediaFromPlaylist(playlistId: String, mediaId: String) {
        dao.deletePlaylistItem(playlistId, mediaId)
    }

    suspend fun setFavorite(mediaId: String, mediaType: String, isFavorite: Boolean) {
        if (isFavorite) {
            dao.insertFavorite(FavoriteMediaEntity(mediaId = mediaId, mediaType = mediaType))
        } else {
            dao.deleteFavorite(mediaId)
        }
    }

    suspend fun toggleFavorite(mediaId: String, mediaType: String) {
        val exists = dao.countFavorite(mediaId) > 0
        setFavorite(mediaId, mediaType, !exists)
    }

    suspend fun recordHistory(mediaId: String, mediaType: String) {
        dao.upsertHistory(
            PlaybackHistoryEntity(
                mediaId = mediaId,
                mediaType = mediaType,
                playedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearHistory(mediaType: String) {
        dao.clearHistoryByType(mediaType)
    }

    val hiddenArtistsFlow: Flow<List<HiddenArtistEntity>> = dao.observeHiddenArtists()

    suspend fun hideArtist(artistId: String, artistName: String) {
        dao.insertHiddenArtist(
            HiddenArtistEntity(
                artistId = artistId,
                artistName = artistName,
                hiddenAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun restoreArtist(artistId: String) {
        dao.deleteHiddenArtist(artistId)
    }

    suspend fun restoreAllHiddenArtists() {
        dao.clearHiddenArtists()
    }
}
