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
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Size
import com.example.model.LocalVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class LocalVideoRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    private val thumbnailCache = object : LruCache<String, Bitmap>(48) {}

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
            // Permission may not yet be granted; caller refreshes once granted.
        }
        awaitClose {
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }

    suspend fun scanLocalVideos(
        pickedUris: Set<String>,
        hiddenUris: Set<String>,
    ): List<LocalVideo> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<LocalVideo>()
        val seenUris = HashSet<String>()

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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id,
                    ).toString()

                    if (contentUri in hiddenUris || !seenUris.add(contentUri)) continue

                    val displayName = cursor.getString(nameCol) ?: "Video_$id"
                    val rawTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: displayName.substringBeforeLast('.')
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val width = cursor.getInt(widthCol).coerceAtLeast(0)
                    val height = cursor.getInt(heightCol).coerceAtLeast(0)
                    val dateAdded = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol) ?: "video/mp4"
                    val folderId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol) ?: "root" else "root"
                    val folderName = if (bucketNameCol >= 0) {
                        cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Device Storage"
                    } else {
                        "Device Storage"
                    }
                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""
                    val relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        rawPath.trimEnd('/')
                    } else {
                        rawPath.substringBeforeLast('/', "")
                    }
                    val resolution = if (width > 0 && height > 0) "${width}×${height}" else "Standard"

                    discovered.add(
                        LocalVideo(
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
                            relativePath = relativePath.ifBlank { folderName },
                            isPickedExternally = false,
                        )
                    )
                }
            }
        }

        // Include any user-picked SAF documents (fallback / manual selection)
        pickedUris.forEach { uriStr ->
            if (uriStr in hiddenUris || !seenUris.add(uriStr)) return@forEach
            val parsed = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
            loadSafVideoMetadata(parsed)?.let { discovered.add(it) }
        }

        discovered
    }

    private fun loadSafVideoMetadata(uri: Uri): LocalVideo? {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Video"
        var sizeBytes = 0L

        runCatching {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    if (sizeIdx >= 0) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }

        var durationMs = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
        }.also {
            runCatching { retriever.release() }
        }

        val mime = contentResolver.getType(uri) ?: "video/mp4"
        val title = displayName.substringBeforeLast('.')
        val resolution = if (width > 0 && height > 0) "${width}×${height}" else "Local File"
        return LocalVideo(
            id = uri.toString().hashCode().toLong(),
            uriString = uri.toString(),
            title = title,
            displayName = displayName,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            resolutionLabel = resolution,
            dateAddedSeconds = System.currentTimeMillis() / 1000L,
            mimeType = mime,
            folderId = "picked_videos",
            folderName = "Imported Videos",
            relativePath = "Device Files",
            isPickedExternally = true,
        )
    }

    suspend fun loadThumbnail(video: LocalVideo): Bitmap? {
        thumbnailCache.get(video.uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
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
