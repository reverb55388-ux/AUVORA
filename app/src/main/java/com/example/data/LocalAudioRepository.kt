package com.example.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.model.Album
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioPermissionStatus
import com.example.model.MediaKind
import com.example.model.MusicCategory
import com.example.model.PodcastEpisode
import com.example.model.Track
import com.example.util.ArtworkCache
import com.example.util.MediaPermissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.util.Locale

data class LocalAudioScanResult(
    val tracks: List<Track> = emptyList(),
    val hiddenTracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val podcastEpisodes: List<PodcastEpisode> = emptyList(),
    val categories: List<MusicCategory> = emptyList(),
)

class LocalAudioRepository(private val context: Context) {

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val resolver = context.contentResolver
        try {
            resolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        } catch (_: SecurityException) {
            // Permission may not be granted yet; caller re-subscribes when granted.
        }
        awaitClose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    suspend fun scanLocalAudio(hiddenAudioIds: Set<String> = emptySet()): LocalAudioScanResult = withContext(Dispatchers.IO) {
        if (MediaPermissions.evaluateAudioStatus(context) != AudioPermissionStatus.GRANTED) {
            return@withContext LocalAudioScanResult()
        }

        val discoveredTracks = mutableListOf<Track>()
        val discoveredPodcasts = mutableListOf<PodcastEpisode>()
        val seenUris = HashSet<String>()
        val albumArtValidityCache = HashMap<Long, Boolean>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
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
        val selectionArgs = arrayOf("1000")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val queryCollections = buildList {
            add(collection)
            if (collection != MediaStore.Audio.Media.EXTERNAL_CONTENT_URI) {
                add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            }
        }

        for (targetUri in queryCollections) {
            runCatching {
                context.contentResolver.query(
                    targetUri,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                    val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                    val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                    val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                    val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                    val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                    val isMusicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                    val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else -1
                    val isPodcastCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
                    } else -1

                    if (idCol < 0) return@use

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        val uriString = contentUri.toString()
                        if (!seenUris.add(uriString)) continue

                        val displayName = if (displayNameCol >= 0) cursor.getString(displayNameCol).orEmpty().trim() else ""
                        val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().trim() else ""
                        val title = rawTitle.ifEmpty { displayName.substringBeforeLast('.').ifEmpty { "Audio $id" } }
                        val rawArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty().trim() else ""
                        val artistName = if (rawArtist.isEmpty() || rawArtist.equals("<unknown>", true)) {
                            "Unknown Artist"
                        } else {
                            rawArtist
                        }
                        val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol).orEmpty().trim() else ""
                        val albumTitle = if (rawAlbum.isEmpty() || rawAlbum.equals("<unknown>", true)) {
                            "Unknown Album"
                        } else {
                            rawAlbum
                        }
                        val albumIdNum = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                        val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                        val durationSec = (durationMs.coerceAtLeast(1000L) / 1000L).toInt()
                        val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        val dateAddedSeconds = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol).coerceAtLeast(0L) else 0L
                        val trackNo = if (trackCol >= 0) (cursor.getInt(trackCol) % 1000).coerceAtLeast(1) else 1
                        val year = if (yearCol >= 0) cursor.getInt(yearCol).coerceAtLeast(0) else 0
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "audio/mpeg" else "audio/mpeg"
                        val isMusic = if (isMusicCol >= 0) cursor.getInt(isMusicCol) != 0 else true
                        val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                        val isPodcastFlag = isPodcastCol >= 0 && cursor.getInt(isPodcastCol) != 0

                        val artUri = ArtworkCache.resolveAudioArtworkUri(
                            context = context,
                            audioId = id,
                            mediaUriString = uriString,
                            albumIdNum = albumIdNum,
                            albumArtCache = albumArtValidityCache,
                        )

                        val artistId = "local_artist_${artistName.lowercase(Locale.US).hashCode()}"
                        val albumId = "local_album_${albumIdNum}_${albumTitle.lowercase(Locale.US).hashCode()}"

                        val looksLikePodcast = isPodcastFlag ||
                            relPath.contains("podcast", ignoreCase = true) ||
                            relPath.contains("audiobook", ignoreCase = true) ||
                            (!isMusic && durationSec >= 900)

                        val formatTag = com.example.media.MediaPlaybackFactory.normalizeAudioFormatLabel(mime, displayName)
                        if (looksLikePodcast) {
                            discoveredPodcasts += PodcastEpisode(
                                id = "local_ep_$id",
                                showId = "show_local_podcasts",
                                showTitle = albumTitle,
                                episodeNumber = trackNo,
                                title = title,
                                description = "Stored on your device ($formatTag).",
                                durationMinutes = (durationSec / 60).coerceAtLeast(1),
                                durationSeconds = durationSec,
                                publishedLabel = "On Device",
                                artwork = ArtworkRef(null, ArtworkPreset.PODCAST_ORBIT, 0xFF8B35FF, artUri, ArtworkFallbackType.MUSIC),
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
                                artwork = ArtworkRef(null, ArtworkPreset.VELVET_PETALS, 0xFF8B35FF, artUri, ArtworkFallbackType.MUSIC),
                                genre = formatTag,
                                bitrateLabel = "$formatTag • Local Device",
                                kind = MediaKind.TRACK,
                                mediaUriString = uriString,
                                isLocalFile = true,
                                displayName = displayName.ifEmpty { title },
                                relativePath = relPath.trimEnd('/'),
                                sizeBytes = sizeBytes,
                                dateAddedSeconds = dateAddedSeconds,
                            )
                        }
                    }
                }
            }
            if (discoveredTracks.isNotEmpty() || discoveredPodcasts.isNotEmpty()) break
        }

        val (hiddenTracks, visibleTracks) = discoveredTracks.partition { track ->
            track.id in hiddenAudioIds || (track.mediaUriString != null && track.mediaUriString in hiddenAudioIds)
        }

        val albums = visibleTracks.groupBy { it.albumId }.map { (albId, trs) ->
            val first = trs.first()
            val realAlbumArtUri = trs.firstNotNullOfOrNull { it.artwork.artworkUriString }
            Album(
                id = albId,
                title = first.albumTitle,
                artistId = first.artistId,
                artistName = first.artistName,
                year = 0,
                genre = first.genre,
                trackCount = trs.size,
                totalMinutes = (trs.sumOf { it.durationSeconds } / 60).coerceAtLeast(1),
                artwork = ArtworkRef(null, ArtworkPreset.VELVET_PETALS, 0xFF8B35FF, realAlbumArtUri, ArtworkFallbackType.ALBUM),
                description = "${trs.size} track${if (trs.size == 1) "" else "s"} stored on your phone.",
                isHiRes = false,
            )
        }.sortedBy { it.title.lowercase(Locale.US) }

        val artists = visibleTracks.groupBy { it.artistId }.map { (artId, trs) ->
            val first = trs.first()
            val realArtistArtUri = trs.firstNotNullOfOrNull { it.artwork.artworkUriString }
            Artist(
                id = artId,
                name = first.artistName,
                genre = first.genre,
                monthlyListeners = "${trs.size} track${if (trs.size == 1) "" else "s"}",
                bio = "Discovered on this device.",
                artwork = ArtworkRef(null, ArtworkPreset.GLASS_ORB, 0xFF8B35FF, realArtistArtUri, ArtworkFallbackType.ARTIST),
                isVerified = false,
            )
        }.sortedBy { it.name.lowercase(Locale.US) }

        val categories = visibleTracks.groupBy { it.genre }.entries.mapIndexed { idx, (format, trs) ->
            MusicCategory(
                id = "cat_${format.lowercase(Locale.US)}",
                title = format,
                subtitle = "Local $format audio files",
                trackCountLabel = "${trs.size} track${if (trs.size == 1) "" else "s"}",
                artwork = trs.first().artwork,
                primaryHex = if (idx % 2 == 0) 0xFF8B35FF else 0xFF6024B8,
                secondaryHex = 0xFF15101F,
            )
        }

        LocalAudioScanResult(
            tracks = visibleTracks,
            hiddenTracks = hiddenTracks,
            albums = albums,
            artists = artists,
            podcastEpisodes = discoveredPodcasts,
            categories = categories,
        )
    }
}
