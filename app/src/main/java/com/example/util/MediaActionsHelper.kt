package com.example.util

import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.model.LocalVideo
import com.example.model.Track

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

sealed class TagWriteResult {
    data object UpdatedInMediaStore : TagWriteResult()
    data class UpdatedMediaStoreOnly(val reason: String) : TagWriteResult()
    data class NeedsPermission(val intentSender: IntentSender) : TagWriteResult()
    data class SavedAppSideOnly(val reason: String) : TagWriteResult()
}

data class DeleteBatchResult(
    val deletedUris: List<String>,
    val failedUris: List<String>,
)

/**
 * Play-policy compliant helper for sharing media via native Android Sharesheet,
 * deleting files via official MediaStore consent APIs, and attempting safe metadata writes.
 */
object MediaActionsHelper {

    fun buildShareIntent(
        uris: List<Uri>,
        mimeTypes: List<String>,
        subject: String? = null,
    ): Intent? {
        val validUris = uris.distinct()
        if (validUris.isEmpty()) return null

        val distinctTypes = mimeTypes.filter { it.isNotBlank() }.distinct()
        val resolvedMime = when {
            distinctTypes.isEmpty() -> "*/*"
            distinctTypes.size == 1 -> distinctTypes.first()
            distinctTypes.all { it.startsWith("audio/") } -> "audio/*"
            distinctTypes.all { it.startsWith("video/") } -> "video/*"
            else -> "*/*"
        }

        val intent = if (validUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = resolvedMime
                putExtra(Intent.EXTRA_STREAM, validUris.first())
                if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, subject)
                clipData = ClipData.newRawUri("media", validUris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val clip = ClipData.newRawUri("media", validUris.first())
            for (i in 1 until validUris.size) {
                clip.addItem(ClipData.Item(validUris[i]))
            }
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = resolvedMime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(validUris))
                if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, subject)
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return intent
    }

    fun shareAudioTracks(context: Context, tracks: List<Track>): Boolean {
        val uris = tracks.mapNotNull { it.mediaUriString?.let(Uri::parse) }
        if (uris.isEmpty()) return false
        val mimes = tracks.mapNotNull { tr ->
            tr.mediaUriString?.let { context.contentResolver.getType(Uri.parse(it)) } ?: "audio/*"
        }
        val subject = if (tracks.size == 1) "${tracks.first().title} — ${tracks.first().artistName}" else "${tracks.size} audio tracks"
        val shareIntent = buildShareIntent(uris, mimes, subject) ?: return false
        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "Share audio").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun shareVideos(context: Context, videos: List<LocalVideo>): Boolean {
        val uris = videos.map { Uri.parse(it.uriString) }
        if (uris.isEmpty()) return false
        val mimes = videos.map { it.mimeType.ifBlank { "video/*" } }
        val subject = if (videos.size == 1) videos.first().title else "${videos.size} videos"
        val shareIntent = buildShareIntent(uris, mimes, subject) ?: return false
        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "Share video").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    /**
     * Builds the official Android 11+ system delete confirmation [IntentSender].
     * Returns null on API < 30 or if no valid MediaStore URIs were provided.
     */
    fun createDeleteIntentSender(context: Context, uris: List<Uri>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uris.isEmpty()) return null
        return runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
        }.getOrNull()
    }

    /**
     * Checks whether a MediaStore URI still resolves to an existing entry on the device.
     */
    fun uriExists(context: Context, uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns._ID),
                null,
                null,
                null,
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    /**
     * Verifies post-consent deletion against ContentResolver so only actually deleted URIs
     * are removed from UI state.
     */
    fun verifyDeletedUris(context: Context, candidateUris: List<String>): DeleteBatchResult {
        val deleted = mutableListOf<String>()
        val failed = mutableListOf<String>()
        candidateUris.forEach { raw ->
            if (!uriExists(context, raw)) deleted.add(raw) else failed.add(raw)
        }
        return DeleteBatchResult(deleted, failed)
    }

    /**
     * Attempts deletion on API < 30 (or after consent) and reports per-URI success/failure honestly.
     */
    fun deleteUrisDirect(context: Context, uriStrings: List<String>): DeleteBatchResult {
        val deleted = mutableListOf<String>()
        val failed = mutableListOf<String>()
        uriStrings.forEach { raw ->
            val ok = runCatching {
                val uri = Uri.parse(raw)
                context.contentResolver.delete(uri, null, null) > 0
            }.getOrDefault(false)
            if (ok) deleted.add(raw) else failed.add(raw)
        }
        return DeleteBatchResult(deleted, failed)
    }

    suspend fun attemptAudioTagUpdateAsync(
        context: Context,
        uriString: String?,
        title: String,
        artist: String,
        album: String,
        coverUriString: String? = null,
    ): TagWriteResult {
        val ctx = currentCoroutineContext()
        return withContext(Dispatchers.IO) {
            attemptAudioTagUpdate(
                context = context,
                uriString = uriString,
                title = title,
                artist = artist,
                album = album,
                coverUriString = coverUriString,
                onCheckActive = { ctx.ensureActive() },
            )
        }
    }

    suspend fun attemptVideoTitleUpdateAsync(
        context: Context,
        uriString: String,
        title: String,
    ): TagWriteResult = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        attemptVideoTitleUpdate(context, uriString, title)
    }

    /**
     * Attempts to write audio TITLE/ARTIST/ALBUM back into MediaStore and MP3 ID3v2 tags when writable.
     * Falls back honestly to [TagWriteResult.SavedAppSideOnly] or [TagWriteResult.UpdatedMediaStoreOnly]
     * so AUVORA never claims original embedded file metadata changed when it did not.
     */
    fun attemptAudioTagUpdate(
        context: Context,
        uriString: String?,
        title: String,
        artist: String,
        album: String,
        coverUriString: String? = null,
        onCheckActive: () -> Unit = {},
    ): TagWriteResult {
        if (uriString.isNullOrBlank()) {
            return TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (no device file URI)")
        }
        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
            ?: return TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (invalid URI)")

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.ARTIST, artist)
            put(MediaStore.Audio.Media.ALBUM, album)
        }

        return try {
            onCheckActive()
            val updated = context.contentResolver.update(uri, values, null, null)
            onCheckActive()
            val id3Outcome = runCatching {
                Id3v2TagWriter.attemptWriteToUri(
                    context = context,
                    uri = uri,
                    title = title,
                    artist = artist,
                    album = album,
                    coverUriString = coverUriString,
                    onCheckActive = onCheckActive,
                )
            }.getOrElse { err ->
                if (err is SecurityException || err is CancellationException) throw err
                Id3WriteOutcome.FAILED
            }
            when {
                id3Outcome == Id3WriteOutcome.WRITTEN -> TagWriteResult.UpdatedInMediaStore
                updated > 0 && id3Outcome == Id3WriteOutcome.FILE_TOO_LARGE ->
                    TagWriteResult.UpdatedMediaStoreOnly("Updated MediaStore & AUVORA (file too large for safe ID3 rewrite)")
                updated > 0 && id3Outcome == Id3WriteOutcome.UNSUPPORTED_FORMAT ->
                    TagWriteResult.UpdatedMediaStoreOnly("Updated MediaStore & AUVORA (original file tags unchanged for this format)")
                updated > 0 ->
                    TagWriteResult.UpdatedMediaStoreOnly("Updated MediaStore & AUVORA (embedded file tags could not be rewritten)")
                else ->
                    TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (original file unchanged)")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (sec: SecurityException) {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val sender = runCatching {
                        MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
                    }.getOrNull()
                    if (sender != null) TagWriteResult.NeedsPermission(sender)
                    else TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (scoped storage blocked device edit)")
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException -> {
                    TagWriteResult.NeedsPermission(sec.userAction.actionIntent.intentSender)
                }
                else -> TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (storage permission denied)")
            }
        } catch (t: Throwable) {
            TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (${t.message ?: "write failed"})")
        }
    }

    /**
     * Attempts to write video TITLE back into MediaStore (no audio-only Artist/Album fields).
     */
    fun attemptVideoTitleUpdate(
        context: Context,
        uriString: String,
        title: String,
    ): TagWriteResult {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
            ?: return TagWriteResult.SavedAppSideOnly("Saved in AUVORA only (invalid URI)")
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.TITLE, title)
        }
        return try {
            val updated = context.contentResolver.update(uri, values, null, null)
            if (updated > 0) TagWriteResult.UpdatedMediaStoreOnly("Updated video title in MediaStore & AUVORA")
            else TagWriteResult.SavedAppSideOnly("Title saved in AUVORA only (original file unchanged)")
        } catch (sec: SecurityException) {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val sender = runCatching {
                        MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
                    }.getOrNull()
                    if (sender != null) TagWriteResult.NeedsPermission(sender)
                    else TagWriteResult.SavedAppSideOnly("Title saved in AUVORA only (scoped storage blocked edit)")
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException -> {
                    TagWriteResult.NeedsPermission(sec.userAction.actionIntent.intentSender)
                }
                else -> TagWriteResult.SavedAppSideOnly("Title saved in AUVORA only (permission denied)")
            }
        } catch (t: Throwable) {
            TagWriteResult.SavedAppSideOnly("Title saved in AUVORA only (${t.message ?: "write failed"})")
        }
    }
}
