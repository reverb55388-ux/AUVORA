package com.example.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.Album
import com.example.model.Artist
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.MediaKind
import com.example.model.PodcastEpisode
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.util.Locale

data class LocalAudioScanResult(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val podcastEpisodes: List<PodcastEpisode> = emptyList(),
)

class LocalAudioRepository(private val context: Context) {

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val resolver = context.contentResolver
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }
        awaitClose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    suspend fun scanLocalAudio(pickedUris: Set<String>): LocalAudioScanResult = withContext(Dispatchers.IO) {
        val discoveredTracks = mutableListOf<Track>()
        val discoveredPodcasts = mutableListOf<PodcastEpisode>()
        val seenUris = HashSet<String>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.IS_PODCAST)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf("5000")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val isMusicCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val isPodcastCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val uriString = contentUri.toString()
                    if (!seenUris.add(uriString)) continue

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val title = rawTitle.ifEmpty { "Local Track $id" }
                    val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                    val artistName = if (rawArtist.isEmpty() || rawArtist.equals("<unknown>", true)) "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol).orEmpty().trim()
                    val albumTitle = if (rawAlbum.isEmpty() || rawAlbum.equals("<unknown>", true)) "Device Music" else rawAlbum
                    val albumIdNum = cursor.getLong(albumIdCol)
                    val durationSec = ((cursor.getLong(durationCol)).coerceAtLeast(1000L) / 1000L).toInt()
                    val trackNo = (cursor.getInt(trackCol) % 1000).coerceAtLeast(1)
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    val isMusic = cursor.getInt(isMusicCol) != 0
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val isPodcastFlag = isPodcastCol >= 0 && cursor.getInt(isPodcastCol) != 0

                    val artUri = if (albumIdNum > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumIdNum,
                        ).toString()
                    } else null

                    val preset = ArtworkPreset.entries[kotlin.math.abs(id.toInt()) % ArtworkPreset.entries.size]
                    val artistId = "local_artist_${artistName.lowercase(Locale.US).hashCode()}"
                    val albumId = "local_album_${albumIdNum}_${albumTitle.lowercase(Locale.US).hashCode()}"

                    val looksLikePodcast = isPodcastFlag ||
                        relPath.contains("podcast", ignoreCase = true) ||
                        relPath.contains("audiobook", ignoreCase = true) ||
                        (!isMusic && durationSec >= 900)

                    val formatTag = mime.substringAfter("/", "AUDIO").uppercase(Locale.US)
                    if (looksLikePodcast) {
                        val epId = "local_ep_$id"
                        discoveredPodcasts += PodcastEpisode(
                            id = epId,
                            showId = "show_local_podcasts",
                            showTitle = albumTitle.ifEmpty { "Device Podcasts" },
                            episodeNumber = trackNo,
                            title = title,
                            description = "Local podcast audio stored on your device ($formatTag).",
                            durationMinutes = (durationSec / 60).coerceAtLeast(1),
                            durationSeconds = durationSec,
                            publishedLabel = "On Device",
                            artwork = ArtworkRef(null, preset, 0xFF8B35FF, artUri),
                            chapters = emptyList(),
                            mediaUriString = uriString,
                            isLocalFile = true,
                        )
                    } else {
                        discoveredTracks += Track(
                            id = "local_tr_$id",
                            title = title,
                            artistId = artistId,
                            artistName = artistName,
                            albumId = albumId,
                            albumTitle = albumTitle,
                            trackNumber = trackNo,
                            durationSeconds = durationSec,
                            artwork = ArtworkRef(null, preset, 0xFF8B35FF, artUri),
                            genre = "Local $formatTag",
                            bitrateLabel = "Local $formatTag • On Device",
                            kind = MediaKind.TRACK,
                            mediaUriString = uriString,
                            isLocalFile = true,
                        )
                    }
                }
            }
        }

        // Also include SAF-picked audio files
        pickedUris.forEach { uriString ->
            if (!seenUris.add(uriString)) return@forEach
            resolvePickedAudio(Uri.parse(uriString))?.let {
                discoveredTracks += it
            }
        }

        val albums = discoveredTracks.groupBy { it.albumId }.map { (albId, trs) ->
            val first = trs.first()
            Album(
                id = albId,
                title = first.albumTitle,
                artistId = first.artistId,
                artistName = first.artistName,
                year = 2025,
                genre = first.genre,
                trackCount = trs.size,
                totalMinutes = (trs.sumOf { it.durationSeconds } / 60).coerceAtLeast(1),
                artwork = first.artwork,
                description = "${trs.size} local track(s) stored on your phone.",
                isHiRes = false,
            )
        }

        val artists = discoveredTracks.groupBy { it.artistId }.map { (artId, trs) ->
            val first = trs.first()
            Artist(
                id = artId,
                name = first.artistName,
                genre = first.genre,
                monthlyListeners = "${trs.size} local track${if (trs.size == 1) "" else "s"}",
                bio = "Discovered in local device storage.",
                artwork = first.artwork,
                isVerified = false,
            )
        }

        LocalAudioScanResult(
            tracks = discoveredTracks,
            albums = albums,
            artists = artists,
            podcastEpisodes = discoveredPodcasts,
        )
    }

    private fun resolvePickedAudio(uri: Uri): Track? {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx).orEmpty()
                }
            }
        }
        val retriever = MediaMetadataRetriever()
        var title = displayName.substringBeforeLast(".").ifEmpty { "Local Audio File" }
        var artist = "Local Library"
        var album = "Picked Audio"
        var durationSec = 180
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 180_000L
            durationSec = (ms / 1000L).toInt().coerceAtLeast(1)
        }
        runCatching { retriever.release() }

        val hash = uri.toString().hashCode()
        return Track(
            id = "picked_tr_$hash",
            title = title,
            artistId = "local_artist_${artist.hashCode()}",
            artistName = artist,
            albumId = "local_album_${album.hashCode()}",
            albumTitle = album,
            trackNumber = 1,
            durationSeconds = durationSec,
            artwork = ArtworkRef(null, ArtworkPreset.AURORA_WAVE, 0xFF8B35FF),
            genre = "Local File",
            bitrateLabel = "Local Audio • On Device",
            kind = MediaKind.TRACK,
            mediaUriString = uri.toString(),
            isLocalFile = true,
        )
    }
}
