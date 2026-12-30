package com.example.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.example.model.DiscoveredSourceRecord
import com.example.model.LocalVideo
import com.example.model.VideoPermissionStatus
import com.example.model.VideoSourceAttribution
import com.example.util.ArtworkCache
import com.example.util.MediaPermissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

data class LocalVideoScanResult(
    val videos: List<LocalVideo> = emptyList(),
    val hiddenVideos: List<LocalVideo> = emptyList(),
    val discoveredUnregisteredSources: List<DiscoveredSourceRecord> = emptyList(),
)

class LocalVideoRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    private val thumbnailCache = object : LruCache<String, Bitmap>(64) {}
    private val missingThumbnails = java.util.Collections.synchronizedSet(HashSet<String>())

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        try {
            contentResolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        } catch (_: SecurityException) {
            // Permission may not yet be granted; caller re-subscribes when granted.
        }
        awaitClose {
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    suspend fun scanLocalVideos(
        hiddenUris: Set<String>,
        recordedAttributions: Map<String, VideoSourceAttribution> = emptyMap(),
    ): List<LocalVideo> =
        scanVideosWithHidden(
            hiddenUris = hiddenUris,
            recordedAttributions = recordedAttributions,
        ).videos

    suspend fun scanVideosWithHidden(
        hiddenUris: Set<String>,
        recordedAttributions: Map<String, VideoSourceAttribution> = emptyMap(),
    ): LocalVideoScanResult = withContext(Dispatchers.IO) {
        val permStatus = MediaPermissions.evaluateVideoStatus(context)
        if (permStatus != VideoPermissionStatus.GRANTED && permStatus != VideoPermissionStatus.PARTIAL) {
            return@withContext LocalVideoScanResult()
        }

        val discovered = mutableListOf<LocalVideo>()
        val hiddenDiscovered = mutableListOf<LocalVideo>()
        val discoveredUnregistered = LinkedHashMap<String, DiscoveredSourceRecord>()
        val seenUris = HashSet<String>()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.BUCKET_ID)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            add(MediaStore.Video.VideoColumns.DESCRIPTION)
            add(MediaStore.Video.VideoColumns.ARTIST)
            add(MediaStore.Video.VideoColumns.ALBUM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
                add(MediaStore.Video.Media.VOLUME_NAME)
                add(MediaStore.Video.Media.OWNER_PACKAGE_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val folderAttributionCache = HashMap<String, VideoSourceAttribution>()
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val queryCollections = buildList {
            add(collection)
            if (collection != MediaStore.Video.Media.EXTERNAL_CONTENT_URI) {
                add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            }
        }

        for (targetUri in queryCollections) {
            runCatching {
                contentResolver.query(
                    targetUri,
                    projection,
                    null,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                    val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                    val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                    val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                    val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                    val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                    val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                    val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    val descCol = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DESCRIPTION)
                    val artistCol = cursor.getColumnIndex(MediaStore.Video.VideoColumns.ARTIST)
                    val albumCol = cursor.getColumnIndex(MediaStore.Video.VideoColumns.ALBUM)
                    val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                    } else {
                        -1
                    }
                    val volumeCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.VOLUME_NAME)
                    } else {
                        -1
                    }
                    val ownerPkgCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.OWNER_PACKAGE_NAME)
                    } else {
                        -1
                    }
                    @Suppress("DEPRECATION")
                    val legacyDataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    } else {
                        -1
                    }

                    if (idCol < 0) return@use

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ).toString()

                        if (!seenUris.add(contentUri)) continue
                        val isHidden = contentUri in hiddenUris

                        val displayName = if (nameCol >= 0) cursor.getString(nameCol) ?: "Video_$id" else "Video_$id"
                        val rawTitle = (if (titleCol >= 0) cursor.getString(titleCol) else null)
                            ?.takeIf { it.isNotBlank() }
                            ?: displayName.substringBeforeLast('.')
                        val durationMs = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                        val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        val width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                        val height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                        val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol).coerceAtLeast(0L) else 0L
                        val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: "video/mp4"
                        val folderId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol) ?: "root" else "root"
                        val rawBucketName = if (bucketNameCol >= 0) {
                            cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() }
                        } else {
                            null
                        }
                        val rawDescription = if (descCol >= 0) cursor.getString(descCol) else null
                        val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                        val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                        val volumeName = if (volumeCol >= 0) cursor.getString(volumeCol).orEmpty() else ""
                        val ownerPackageName = if (ownerPkgCol >= 0) cursor.getString(ownerPkgCol) else null
                        val rawRelPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                        val rawLegacyPath = if (legacyDataCol >= 0) cursor.getString(legacyDataCol) else null
                        val normalizedDir = MediaSourceDetector.normalizeDirectoryPath(rawRelPath)
                            .ifEmpty { MediaSourceDetector.sanitizeLegacyFilePathToDirectory(rawLegacyPath) }

                        val recorded = recordedAttributions[contentUri]
                        val hasPerFileMetadata = recorded != null ||
                            !rawDescription.isNullOrBlank() ||
                            !rawArtist.isNullOrBlank() ||
                            !rawAlbum.isNullOrBlank()

                        val rawAttribution = if (hasPerFileMetadata) {
                            MediaSourceDetector.resolveAttribution(
                                videoUriString = contentUri,
                                relativeDirectoryPath = normalizedDir,
                                bucketDisplayName = rawBucketName,
                                volumeName = volumeName,
                                legacyFilePath = rawLegacyPath,
                                ownerPackageName = ownerPackageName,
                                recordedSourceUrl = recorded?.sourceUrl,
                                recordedDownloadedByApp = recorded?.downloadedByApp,
                                metadataFields = listOf(rawDescription, rawArtist, rawAlbum),
                            )
                        } else {
                            val cacheKey = "$folderId|$normalizedDir|${rawBucketName.orEmpty()}|$volumeName|${ownerPackageName.orEmpty()}"
                            folderAttributionCache.getOrPut(cacheKey) {
                                MediaSourceDetector.resolveAttribution(
                                    videoUriString = "",
                                    relativeDirectoryPath = normalizedDir,
                                    bucketDisplayName = rawBucketName,
                                    volumeName = volumeName,
                                    legacyFilePath = rawLegacyPath,
                                    ownerPackageName = ownerPackageName,
                                )
                            }.copy(videoUriString = contentUri)
                        }

                        val attribution = if (recorded != null &&
                            rawAttribution.sourceWebsite == null &&
                            recorded.sourceWebsite != null
                        ) {
                            rawAttribution.copy(
                                sourceWebsite = recorded.sourceWebsite,
                                matchedLogoId = SourceLogoLibrary.findBySourceType(recorded.sourceWebsite).logoId,
                            )
                        } else {
                            rawAttribution
                        }

                        attribution.discoveredUnverifiedSourceKey?.let { key ->
                            if (!discoveredUnregistered.containsKey(key)) {
                                discoveredUnregistered[key] = DiscoveredSourceRecord(
                                    sourceKey = key,
                                    displayHint = attribution.sourceDomain ?: key,
                                    evidenceType = if (attribution.sourceDomain != null) "URL_DOMAIN" else "OWNER_PACKAGE",
                                    matchedLogoId = null,
                                    status = "UNREGISTERED_NEEDS_OFFICIAL_ASSET",
                                )
                            }
                        }

                        val sourceType = MediaSourceDetector.primarySourceType(attribution)

                        val folderName = when {
                            rawBucketName != null && rawBucketName != "0" -> rawBucketName
                            sourceType == com.example.model.MediaSourceType.INTERNAL_STORAGE -> "Internal Storage"
                            normalizedDir.isNotEmpty() -> normalizedDir.substringAfterLast('/')
                            else -> "Unknown Folder"
                        }
                        val resolution = if (width > 0 && height > 0) "${width}×${height}" else "Video"

                        val videoItem = LocalVideo(
                            id = id,
                            uriString = contentUri,
                            title = rawTitle,
                            displayName = displayName,
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            width = width,
                            height = height,
                            resolutionLabel = resolution,
                            dateAddedSeconds = dateAdded,
                            mimeType = mime,
                            folderId = folderId,
                            folderName = folderName,
                            relativePath = normalizedDir.ifBlank { folderName },
                            isPickedExternally = false,
                            description = rawDescription.orEmpty(),
                            sourceType = sourceType,
                            volumeName = volumeName,
                            sourceAttribution = attribution,
                        )
                        if (isHidden) {
                            hiddenDiscovered.add(videoItem)
                        } else {
                            discovered.add(videoItem)
                        }
                    }
                }
            }
            if (discovered.isNotEmpty() || hiddenDiscovered.isNotEmpty()) break
        }

        LocalVideoScanResult(
            videos = discovered,
            hiddenVideos = hiddenDiscovered,
            discoveredUnregisteredSources = discoveredUnregistered.values.toList(),
        )
    }

    suspend fun loadThumbnail(video: LocalVideo): Bitmap? {
        thumbnailCache.get(video.uriString)?.let { return it }
        if (video.uriString in missingThumbnails) return null
        return withContext(Dispatchers.IO) {
            ArtworkCache.getCachedVideoThumbnail(context, video.id)?.let { cached ->
                thumbnailCache.put(video.uriString, cached)
                return@withContext cached
            }

            val uri = Uri.parse(video.uriString)
            val bitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentResolver.loadThumbnail(uri, Size(480, 270), null)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Video.Thumbnails.getThumbnail(
                        contentResolver,
                        video.id,
                        MediaStore.Video.Thumbnails.MINI_KIND,
                        null,
                    )
                }
            }.getOrNull() ?: runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()

            if (bitmap != null) {
                thumbnailCache.put(video.uriString, bitmap)
                ArtworkCache.saveVideoThumbnail(context, video.id, bitmap)
            } else {
                missingThumbnails.add(video.uriString)
            }
            bitmap
        }
    }

    fun openOriginalLocation(video: LocalVideo): String {
        val uri = Uri.parse(video.uriString)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, video.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            val chooser = Intent.createChooser(viewIntent, "Open video location / player")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            "Opened location: ${video.relativePath}"
        } catch (_: Exception) {
            "Stored in: ${video.relativePath}/${video.displayName}"
        }
    }
}
