package com.example.media

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.LocalVideo
import com.example.model.VideoAudioQuality
import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

enum class VideoCropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_1_1("1:1", 1f),
    RATIO_9_16("9:16", 9f / 16f),
}

data class MediaExportProgress(
    val fraction: Float,
    val statusLabel: String,
)

sealed class MediaExportResult {
    data class Success(
        val outputUri: Uri,
        val outputName: String,
        val formatLabel: String,
        val outputFolderLabel: String,
        val outputSizeBytes: Long = 0L,
        val usedLosslessCopy: Boolean = false,
    ) : MediaExportResult()

    data object Cancelled : MediaExportResult()
    data class Error(val message: String) : MediaExportResult()
}

data class VideoEditSpec(
    val title: String,
    val description: String,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val rotationDegrees: Int,
    val cropAspect: VideoCropAspect,
    val outputFileName: String,
)

data class CropBoundsNdc(
    val left: Float,
    val right: Float,
    val bottom: Float,
    val top: Float,
)

/**
 * Real offline media exporter for AUVORA:
 * - Video-to-Audio: extracts AAC audio directly via MediaExtractor/MediaMuxer into M4A, or transcodes
 *   non-AAC audio tracks to AAC M4A via Media3 Transformer. (Never fakes MP3 encoding without an encoder.)
 * - Video Editor: exports a NEW edited video copy via Media3 Transformer (trim, rotate, crop) and
 *   saves it to Movies/AUVORA without modifying or deleting the original video.
 */
object VideoMediaProcessor {

    const val AUDIO_OUTPUT_FOLDER = "Music/AUVORA"
    const val VIDEO_OUTPUT_FOLDER = "Movies/AUVORA"
    private const val MIN_STORAGE_MARGIN_BYTES = 8L * 1024L * 1024L
    private const val EXPORT_CHANNEL_ID = "auvora_media_exports"
    private const val EXPORT_NOTIFICATION_ID = 4201

    fun postExportNotification(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NotificationManager::class.java)
                val channel = NotificationChannel(
                    EXPORT_CHANNEL_ID,
                    "AUVORA Media Exports",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Completion updates for video editing and video-to-audio conversions"
                }
                nm?.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(context, EXPORT_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(EXPORT_NOTIFICATION_ID, notification)
        }
    }

    fun sanitizeFileName(raw: String, fallback: String): String {
        val cleaned = raw.trim()
            .replace(Regex("""[\\/:*?"<>|]+"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim('.', ' ')
        return cleaned.ifBlank { fallback }.take(80)
    }

    fun availableStorageBytes(context: Context): Long = runCatching {
        val dir = context.getExternalFilesDir(null) ?: context.cacheDir
        val stat = StatFs(dir.absolutePath)
        if (stat.totalBytes > 0L) stat.availableBytes else dir.usableSpace.takeIf { it > 0L } ?: Long.MAX_VALUE
    }.getOrDefault(Long.MAX_VALUE)

    fun hasEnoughStorage(context: Context, estimatedBytes: Long): Boolean {
        val required = estimatedBytes.coerceAtLeast(1L) + MIN_STORAGE_MARGIN_BYTES
        return availableStorageBytes(context) >= required
    }

    fun validateEditSpec(spec: VideoEditSpec, sourceDurationMs: Long): String? {
        if (spec.title.trim().isEmpty()) return "Title cannot be empty."
        if (sourceDurationMs > 0L) {
            if (spec.trimStartMs < 0L) return "Start time must be 0 or greater."
            if (spec.trimEndMs <= spec.trimStartMs + 500L) return "Trim range must be at least 0.5 seconds."
            if (spec.trimEndMs > sourceDurationMs + 500L) return "End time exceeds video duration."
        }
        return null
    }

    /**
     * Computes normalized device coordinates [-1f, 1f] for Media3 [Crop] effect.
     * Accounts for 90/270 degree rotation swapping effective width and height.
     */
    fun computeCropBoundsNdc(
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
        targetAspect: VideoCropAspect,
    ): CropBoundsNdc? {
        val targetRatio = targetAspect.ratio ?: return null
        if (sourceWidth <= 0 || sourceHeight <= 0) return null
        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        val effectiveW = if (normalizedRot == 90 || normalizedRot == 270) sourceHeight.toFloat() else sourceWidth.toFloat()
        val effectiveH = if (normalizedRot == 90 || normalizedRot == 270) sourceWidth.toFloat() else sourceHeight.toFloat()
        val currentRatio = effectiveW / effectiveH
        if (abs(currentRatio - targetRatio) < 0.02f) return null

        return if (currentRatio > targetRatio) {
            // Crop horizontally
            val keepHalfWidth = (targetRatio / currentRatio).coerceIn(0.1f, 1f)
            CropBoundsNdc(left = -keepHalfWidth, right = keepHalfWidth, bottom = -1f, top = 1f)
        } else {
            // Crop vertically
            val keepHalfHeight = (currentRatio / targetRatio).coerceIn(0.1f, 1f)
            CropBoundsNdc(left = -1f, right = 1f, bottom = -keepHalfHeight, top = keepHalfHeight)
        }
    }

    suspend fun extractAudioToM4a(
        context: Context,
        video: LocalVideo,
        desiredBaseName: String,
        audioQuality: VideoAudioQuality = VideoAudioQuality.HIGH_192,
        preferLosslessCopy: Boolean = true,
        onProgress: (MediaExportProgress) -> Unit,
    ): MediaExportResult {
        val safeBase = sanitizeFileName(
            desiredBaseName.removeSuffix(".m4a").removeSuffix(".M4A").removeSuffix(".mp3"),
            fallback = "auvora_audio_${System.currentTimeMillis()}",
        )
        val outputFileName = "$safeBase.m4a"
        val estimatedBytes = (video.sizeBytes / 4L).coerceIn(1L * 1024L * 1024L, 128L * 1024L * 1024L)
        if (!hasEnoughStorage(context, estimatedBytes)) {
            return MediaExportResult.Error("Not enough free storage space to export audio.")
        }

        val tempOut = withContext(Dispatchers.IO) {
            File(context.cacheDir, "auvora_extract_${System.currentTimeMillis()}.m4a")
        }

        return try {
            val sourceUri = Uri.parse(video.uriString)
            val audioTrackMime = withContext(Dispatchers.IO) {
                inspectAudioTrackMime(context, sourceUri)
            }
            if (audioTrackMime == null) {
                return MediaExportResult.Error("This video does not contain an audio track.")
            }

            onProgress(MediaExportProgress(0.05f, "Preparing audio export…"))

            var usedCopy = false
            val exportedOk = if (preferLosslessCopy && audioTrackMime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                val fastOk = withContext(Dispatchers.IO) {
                    remuxAacTrack(
                        context = context,
                        sourceUri = sourceUri,
                        tempOutput = tempOut,
                        durationMs = video.durationMs.coerceAtLeast(1L),
                        onProgress = onProgress,
                    )
                }
                if (fastOk) {
                    usedCopy = true
                    true
                } else {
                    withContext(Dispatchers.IO) { tempOut.delete() }
                    runTransformerAudioExtract(context, sourceUri, tempOut, audioQuality, onProgress)
                }
            } else {
                runTransformerAudioExtract(context, sourceUri, tempOut, audioQuality, onProgress)
            }

            if (!exportedOk || !tempOut.exists() || tempOut.length() <= 0L) {
                return MediaExportResult.Error("Could not extract audio stream from this video.")
            }

            val exportedSizeBytes = tempOut.length()
            onProgress(MediaExportProgress(0.95f, "Saving to $AUDIO_OUTPUT_FOLDER…"))
            val savedUri = withContext(Dispatchers.IO) {
                publishAudioFileToMediaStore(
                    context = context,
                    tempFile = tempOut,
                    fileName = outputFileName,
                    title = safeBase,
                    durationMs = video.durationMs,
                )
            } ?: return MediaExportResult.Error("Failed to save exported audio to MediaStore.")

            val formatSummary = if (usedCopy) {
                "M4A / AAC (Lossless Copy)"
            } else {
                "M4A / AAC • ${audioQuality.label}"
            }
            onProgress(MediaExportProgress(1f, "Completed"))
            postExportNotification(
                context = context,
                title = "Audio Export Complete",
                body = "Saved $outputFileName ($formatSummary) to $AUDIO_OUTPUT_FOLDER",
            )
            MediaExportResult.Success(
                outputUri = savedUri,
                outputName = outputFileName,
                formatLabel = formatSummary,
                outputFolderLabel = AUDIO_OUTPUT_FOLDER,
                outputSizeBytes = exportedSizeBytes,
                usedLosslessCopy = usedCopy,
            )
        } catch (_: CancellationException) {
            MediaExportResult.Cancelled
        } catch (t: Throwable) {
            MediaExportResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "Audio extraction failed.")
        } finally {
            withContext(Dispatchers.IO) { runCatching { tempOut.delete() } }
        }
    }

    /**
     * Extracts and encodes a video's audio track directly to a real `.mp3` file saved in `Music/AUVORA`.
     * Uses Android [MediaExtractor] + [MediaCodec] for decoding and pure-Java LAME (`jump3r`) for MP3 encoding.
     */
    suspend fun extractAudioToMp3(
        context: Context,
        video: LocalVideo,
        desiredBaseName: String,
        audioQuality: VideoAudioQuality = VideoAudioQuality.HIGH_192,
        onProgress: (MediaExportProgress) -> Unit,
    ): MediaExportResult {
        val safeBase = sanitizeFileName(
            desiredBaseName
                .removeSuffix(".mp3")
                .removeSuffix(".MP3")
                .removeSuffix(".m4a")
                .removeSuffix(".M4A")
                .removeSuffix(".mp4"),
            fallback = "auvora_audio_${System.currentTimeMillis()}",
        )
        val outputFileName = "$safeBase.mp3"
        val sourceUri = Uri.parse(video.uriString)
        val audioTrackMime = withContext(Dispatchers.IO) {
            inspectAudioTrackMime(context, sourceUri)
        } ?: return MediaExportResult.Error("This video does not contain an audio track.")

        val estimatedBytes = (video.sizeBytes / 4L).coerceIn(1L * 1024L * 1024L, 128L * 1024L * 1024L)
        if (!hasEnoughStorage(context, estimatedBytes)) {
            return MediaExportResult.Error("Not enough free storage space to save MP3.")
        }

        val tempOut = withContext(Dispatchers.IO) {
            File(context.cacheDir, "auvora_mp3_${System.currentTimeMillis()}.mp3")
        }

        return try {
            onProgress(MediaExportProgress(0.05f, "Decoding audio stream…"))
            val encodedOk = withContext(Dispatchers.IO) {
                decodeAudioTrackToMp3File(
                    context = context,
                    sourceUri = sourceUri,
                    tempOutput = tempOut,
                    durationMs = video.durationMs.coerceAtLeast(1L),
                    bitrateKbps = (audioQuality.bitrateBps / 1000).coerceIn(96, 320),
                    onProgress = onProgress,
                )
            }

            if (!encodedOk || !tempOut.exists() || tempOut.length() <= 0L) {
                return MediaExportResult.Error("Could not convert this video's audio track to MP3.")
            }

            val exportedSizeBytes = tempOut.length()
            onProgress(MediaExportProgress(0.95f, "Saving to $AUDIO_OUTPUT_FOLDER…"))
            val savedUri = withContext(Dispatchers.IO) {
                publishAudioFileToMediaStore(
                    context = context,
                    tempFile = tempOut,
                    fileName = outputFileName,
                    title = safeBase,
                    durationMs = video.durationMs,
                    mimeType = "audio/mpeg",
                )
            } ?: return MediaExportResult.Error("Failed to save MP3 file to $AUDIO_OUTPUT_FOLDER.")

            onProgress(MediaExportProgress(1f, "Saved to $AUDIO_OUTPUT_FOLDER"))
            postExportNotification(
                context = context,
                title = "MP3 Saved",
                body = "Saved $outputFileName to $AUDIO_OUTPUT_FOLDER",
            )
            MediaExportResult.Success(
                outputUri = savedUri,
                outputName = outputFileName,
                formatLabel = "MP3 • ${audioQuality.bitrateBps / 1000} kbps",
                outputFolderLabel = AUDIO_OUTPUT_FOLDER,
                outputSizeBytes = exportedSizeBytes,
                usedLosslessCopy = false,
            )
        } catch (_: CancellationException) {
            MediaExportResult.Cancelled
        } catch (t: Throwable) {
            MediaExportResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "MP3 conversion failed.")
        } finally {
            withContext(Dispatchers.IO) { runCatching { tempOut.delete() } }
        }
    }

    /**
     * Encodes 16-bit interleaved PCM samples directly into valid MP3 frames using pure-Java LAME (`jump3r`).
     */
    fun encodePcm16ToMp3Bytes(
        pcm16Samples: ShortArray,
        sampleRate: Int,
        channels: Int,
        bitrateKbps: Int = 192,
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        LameMp3StreamEncoder(
            sampleRate = sampleRate,
            channels = channels,
            bitrateKbps = bitrateKbps,
            outputStream = baos,
        ).use { encoder ->
            encoder.encodeShortInterleaved(pcm16Samples, pcm16Samples.size)
            encoder.finish()
        }
        return baos.toByteArray()
    }

    @OptIn(UnstableApi::class)
    suspend fun exportEditedVideo(
        context: Context,
        video: LocalVideo,
        spec: VideoEditSpec,
        onProgress: (MediaExportProgress) -> Unit,
    ): MediaExportResult {
        validateEditSpec(spec, video.durationMs)?.let { err ->
            return MediaExportResult.Error(err)
        }

        val estimatedBytes = video.sizeBytes.coerceIn(4L * 1024L * 1024L, 512L * 1024L * 1024L)
        if (!hasEnoughStorage(context, estimatedBytes)) {
            return MediaExportResult.Error("Not enough free storage space to export edited video.")
        }

        val safeBase = sanitizeFileName(
            spec.outputFileName.removeSuffix(".mp4").removeSuffix(".MP4"),
            fallback = "${video.title}_edited",
        )
        val outputFileName = "$safeBase.mp4"
        val tempOut = withContext(Dispatchers.IO) {
            File(context.cacheDir, "auvora_edit_${System.currentTimeMillis()}.mp4")
        }

        return try {
            onProgress(MediaExportProgress(0.03f, "Preparing video editor export…"))
            val sourceUri = Uri.parse(video.uriString)
            val mediaBuilder = MediaItem.Builder().setUri(sourceUri)
            val shouldClip = video.durationMs > 0L &&
                (spec.trimStartMs > 200L || spec.trimEndMs < video.durationMs - 200L)
            if (shouldClip) {
                mediaBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(spec.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(spec.trimEndMs.coerceAtLeast(spec.trimStartMs + 500L))
                        .build()
                )
            }

            val videoEffects = mutableListOf<Effect>()
            val rot = ((spec.rotationDegrees % 360) + 360) % 360
            if (rot != 0) {
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(rot.toFloat())
                        .build()
                )
            }
            computeCropBoundsNdc(video.width, video.height, rot, spec.cropAspect)?.let { bounds ->
                videoEffects.add(Crop(bounds.left, bounds.right, bounds.bottom, bounds.top))
            }

            val editedItem = EditedMediaItem.Builder(mediaBuilder.build())
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val exportOk = runTransformerExport(
                context = context,
                editedItem = editedItem,
                outputPath = tempOut.absolutePath,
                audioMimeOverride = null,
                statusPrefix = "Exporting edited video",
                onProgress = onProgress,
            )

            if (!exportOk || !tempOut.exists() || tempOut.length() <= 0L) {
                return MediaExportResult.Error("Video export did not produce an output file.")
            }

            val exportedSizeBytes = tempOut.length()
            onProgress(MediaExportProgress(0.95f, "Saving copy to $VIDEO_OUTPUT_FOLDER…"))
            val outDurationMs = (spec.trimEndMs - spec.trimStartMs).coerceAtLeast(video.durationMs.coerceAtLeast(0L))
            val savedUri = withContext(Dispatchers.IO) {
                publishVideoFileToMediaStore(
                    context = context,
                    tempFile = tempOut,
                    fileName = outputFileName,
                    title = spec.title.trim(),
                    durationMs = outDurationMs,
                )
            } ?: return MediaExportResult.Error("Failed to save edited video copy to MediaStore.")

            onProgress(MediaExportProgress(1f, "Completed"))
            postExportNotification(
                context = context,
                title = "Video Export Complete",
                body = "Saved $outputFileName to $VIDEO_OUTPUT_FOLDER",
            )
            MediaExportResult.Success(
                outputUri = savedUri,
                outputName = outputFileName,
                formatLabel = "MP4",
                outputFolderLabel = VIDEO_OUTPUT_FOLDER,
                outputSizeBytes = exportedSizeBytes,
            )
        } catch (_: CancellationException) {
            MediaExportResult.Cancelled
        } catch (t: Throwable) {
            MediaExportResult.Error(t.message?.takeIf { it.isNotBlank() } ?: "Video export failed.")
        } finally {
            withContext(Dispatchers.IO) { runCatching { tempOut.delete() } }
        }
    }

    private fun inspectAudioTrackMime(context: Context, uri: Uri): String? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) return mime
            }
            null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    private suspend fun remuxAacTrack(
        context: Context,
        sourceUri: Uri,
        tempOutput: File,
        durationMs: Long,
        onProgress: (MediaExportProgress) -> Unit,
    ): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(tempOutput.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()

            val bufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()
            val durationUs = durationMs * 1000L
            var lastReported = 0f

            while (true) {
                kotlin.coroutines.coroutineContext.ensureActive()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = sampleTimeUs.coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(muxTrackIndex, buffer, info)
                extractor.advance()

                if (durationUs > 0L) {
                    val frac = (sampleTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0.05f, 0.9f)
                    if (frac - lastReported >= 0.03f) {
                        lastReported = frac
                        onProgress(MediaExportProgress(frac, "Extracting AAC audio…"))
                    }
                }
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerAudioExtract(
        context: Context,
        sourceUri: Uri,
        tempOutput: File,
        audioQuality: VideoAudioQuality,
        onProgress: (MediaExportProgress) -> Unit,
    ): Boolean {
        val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
            .setRemoveVideo(true)
            .build()
        return runTransformerExport(
            context = context,
            editedItem = editedItem,
            outputPath = tempOutput.absolutePath,
            audioMimeOverride = MimeTypes.AUDIO_AAC,
            audioBitrateBps = audioQuality.bitrateBps,
            statusPrefix = "Converting audio (${audioQuality.label})",
            onProgress = onProgress,
        )
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerExport(
        context: Context,
        editedItem: EditedMediaItem,
        outputPath: String,
        audioMimeOverride: String?,
        audioBitrateBps: Int? = null,
        statusPrefix: String,
        onProgress: (MediaExportProgress) -> Unit,
    ): Boolean = withContext(Dispatchers.Main) {
        val holder = ProgressHolder()
        var transformerRef: Transformer? = null
        var finished = false
        try {
            val result = suspendCancellableCoroutine<Boolean> { cont ->
                val builder = Transformer.Builder(context)
                if (audioMimeOverride != null) {
                    builder.setAudioMimeType(audioMimeOverride)
                }
                if (audioBitrateBps != null) {
                    val encoderFactory = DefaultEncoderFactory.Builder(context)
                        .setRequestedAudioEncoderSettings(
                            AudioEncoderSettings.Builder()
                                .setBitrate(audioBitrateBps)
                                .build(),
                        )
                        .build()
                    builder.setEncoderFactory(encoderFactory)
                }
                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                        finished = true
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onError(
                        composition: androidx.media3.transformer.Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        finished = true
                        if (cont.isActive) cont.resume(false)
                    }
                }
                val transformer = builder.addListener(listener).build()
                transformerRef = transformer
                cont.invokeOnCancellation {
                    runCatching { transformer.cancel() }
                }
                transformer.start(editedItem, outputPath)
                onProgress(MediaExportProgress(0.08f, "$statusPrefix…"))

                // Poll progress on Main while active
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                val poller = object : Runnable {
                    override fun run() {
                        if (finished || !cont.isActive) return
                        val state = runCatching { transformer.getProgress(holder) }.getOrDefault(Transformer.PROGRESS_STATE_UNAVAILABLE)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            val pct = (holder.progress / 100f).coerceIn(0.05f, 0.92f)
                            onProgress(MediaExportProgress(pct, "$statusPrefix (${holder.progress}%)…"))
                        }
                        handler.postDelayed(this, 220L)
                    }
                }
                handler.postDelayed(poller, 220L)
            }
            result
        } catch (ce: CancellationException) {
            runCatching { transformerRef?.cancel() }
            throw ce
        }
    }

    private suspend fun decodeAudioTrackToMp3File(
        context: Context,
        sourceUri: Uri,
        tempOutput: File,
        durationMs: Long,
        bitrateKbps: Int,
        onProgress: (MediaExportProgress) -> Unit,
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: LameMp3StreamEncoder? = null
        var fileStream: FileOutputStream? = null
        return try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) return false

            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return false
            var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 48000)
            } else 44100
            var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            } else 2
            var pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
            ) {
                inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else AudioFormat.ENCODING_PCM_16BIT

            extractor.selectTrack(audioTrackIndex)
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            fileStream = FileOutputStream(tempOutput)
            fun ensureEncoder(): LameMp3StreamEncoder {
                val existing = encoder
                if (existing != null) return existing
                return LameMp3StreamEncoder(
                    sampleRate = sampleRate,
                    channels = channelCount,
                    bitrateKbps = bitrateKbps,
                    outputStream = fileStream,
                ).also { encoder = it }
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val durationUs = durationMs * 1000L
            var lastReported = 0.05f

            while (!outputDone) {
                kotlin.coroutines.coroutineContext.ensureActive()
                if (!inputDone) {
                    val inIndex = decoder.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inBuffer = decoder.getInputBuffer(inIndex)
                        if (inBuffer != null) {
                            val sampleSize = extractor.readSampleData(inBuffer, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(
                                    inIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime.coerceAtLeast(0L)
                                decoder.queueInputBuffer(inIndex, 0, sampleSize, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = decoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = decoder.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 48000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuffer = decoder.getOutputBuffer(outIndex)
                        if (outBuffer != null && bufferInfo.size > 0) {
                            outBuffer.position(bufferInfo.offset)
                            outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val activeEncoder = ensureEncoder()
                            if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                val floatBuf = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                                val count = floatBuf.remaining()
                                val floats = FloatArray(count)
                                floatBuf.get(floats)
                                activeEncoder.encodeFloatInterleaved(floats, count)
                            } else {
                                val shortBuf = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val count = shortBuf.remaining()
                                val shorts = ShortArray(count)
                                shortBuf.get(shorts)
                                activeEncoder.encodeShortInterleaved(shorts, count)
                            }
                        }
                        val eos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        decoder.releaseOutputBuffer(outIndex, false)
                        if (durationUs > 0L && bufferInfo.presentationTimeUs > 0L) {
                            val frac = (bufferInfo.presentationTimeUs.toFloat() / durationUs.toFloat())
                                .coerceIn(0.08f, 0.92f)
                            if (frac - lastReported >= 0.03f) {
                                lastReported = frac
                                onProgress(MediaExportProgress(frac, "Converting to MP3…"))
                            }
                        }
                        if (eos) {
                            outputDone = true
                        }
                    }
                }
            }

            encoder?.finish()
            fileStream.flush()
            tempOutput.exists() && tempOutput.length() > 0L
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { encoder?.close() }
            runCatching { fileStream?.close() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private class LameMp3StreamEncoder(
        sampleRate: Int,
        private val channels: Int,
        bitrateKbps: Int,
        private val outputStream: OutputStream,
    ) : AutoCloseable {
        private val lame = Lame()
        private val gfp: LameGlobalFlags
        private val ch = channels.coerceIn(1, 2)
        private var closed = false
        private var finished = false

        init {
            val ga = GainAnalysis()
            val bs = BitStream()
            val p = Presets()
            val qupvt = QuantizePVT()
            val qu = Quantize()
            val vbr = VBRTag()
            val ver = Version()
            val id3 = ID3Tag()
            val rv = Reservoir()
            val tak = Takehiro()
            val mpg = MPGLib()
            val intf = Interface()
            val common = Common()

            lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
            bs.setModules(ga, mpg, ver, vbr)
            id3.setModules(bs, ver)
            p.setModules(lame)
            qu.setModules(bs, rv, qupvt, tak)
            qupvt.setModules(tak, rv, lame.enc.psy)
            rv.setModules(bs)
            tak.setModules(qupvt)
            vbr.setModules(lame, bs, ver)
            mpg.setModules(intf, common)
            intf.setModules(vbr, common)

            val flags = lame.lame_init()
            flags.num_channels = ch
            flags.in_samplerate = sampleRate.coerceIn(8000, 48000)
            flags.out_samplerate = flags.in_samplerate
            flags.brate = bitrateKbps.coerceIn(64, 320)
            flags.quality = 2
            flags.mode = if (ch == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO
            flags.write_id3tag_automatic = false
            lame.lame_init_params(flags)
            gfp = flags
        }

        fun encodeShortInterleaved(samples: ShortArray, count: Int) {
            if (closed || count <= 0) return
            val frames = count / ch
            if (frames <= 0) return
            val left = IntArray(frames)
            val right = IntArray(frames)
            if (ch == 1) {
                for (i in 0 until frames) {
                    val v = samples[i].toInt() shl 16
                    left[i] = v
                    right[i] = v
                }
            } else {
                var idx = 0
                for (i in 0 until frames) {
                    left[i] = samples[idx++].toInt() shl 16
                    right[i] = samples[idx++].toInt() shl 16
                }
            }
            val mp3Buf = ByteArray((1.25 * frames + 7200).toInt().coerceAtLeast(8192))
            val encoded = lame.lame_encode_buffer_int(gfp, left, right, frames, mp3Buf, 0, mp3Buf.size)
            if (encoded > 0) {
                outputStream.write(mp3Buf, 0, encoded)
            }
        }

        fun encodeFloatInterleaved(samples: FloatArray, count: Int) {
            if (closed || count <= 0) return
            val frames = count / ch
            if (frames <= 0) return
            val left = IntArray(frames)
            val right = IntArray(frames)
            if (ch == 1) {
                for (i in 0 until frames) {
                    val s = (samples[i] * 32767f).roundToInt().coerceIn(-32768, 32767) shl 16
                    left[i] = s
                    right[i] = s
                }
            } else {
                var idx = 0
                for (i in 0 until frames) {
                    left[i] = (samples[idx++] * 32767f).roundToInt().coerceIn(-32768, 32767) shl 16
                    right[i] = (samples[idx++] * 32767f).roundToInt().coerceIn(-32768, 32767) shl 16
                }
            }
            val mp3Buf = ByteArray((1.25 * frames + 7200).toInt().coerceAtLeast(8192))
            val encoded = lame.lame_encode_buffer_int(gfp, left, right, frames, mp3Buf, 0, mp3Buf.size)
            if (encoded > 0) {
                outputStream.write(mp3Buf, 0, encoded)
            }
        }

        fun finish() {
            if (closed || finished) return
            finished = true
            val flushBuf = ByteArray(8192)
            val flushed = lame.lame_encode_flush(gfp, flushBuf, 0, flushBuf.size)
            if (flushed > 0) {
                outputStream.write(flushBuf, 0, flushed)
            }
        }

        override fun close() {
            if (closed) return
            if (!finished) {
                runCatching { finish() }
            }
            closed = true
            runCatching { lame.lame_close(gfp) }
        }
    }

    private fun publishAudioFileToMediaStore(
        context: Context,
        tempFile: File,
        fileName: String,
        title: String,
        durationMs: Long,
        mimeType: String = "audio/mp4",
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, AUDIO_OUTPUT_FOLDER)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.DURATION, durationMs.coerceAtLeast(0L))
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input -> input.copyTo(out, 16 * 1024) }
                } ?: error("Null output stream")
                val finalize = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(uri, finalize, null, null)
                uri
            }.onFailure {
                runCatching { resolver.delete(uri, null, null) }
            }.getOrNull()
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
            val outDir = File(baseDir, "AUVORA").apply { mkdirs() }
            val dest = File(outDir, fileName)
            runCatching {
                FileInputStream(tempFile).use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out, 16 * 1024) }
                }
                MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
                Uri.fromFile(dest)
            }.getOrNull()
        }
    }

    private fun publishVideoFileToMediaStore(
        context: Context,
        tempFile: File,
        fileName: String,
        title: String,
        durationMs: Long,
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.TITLE, title)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, VIDEO_OUTPUT_FOLDER)
                put(MediaStore.Video.Media.DURATION, durationMs.coerceAtLeast(0L))
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input -> input.copyTo(out, 16 * 1024) }
                } ?: error("Null output stream")
                val finalize = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, finalize, null, null)
                uri
            }.onFailure {
                runCatching { resolver.delete(uri, null, null) }
            }.getOrNull()
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            val outDir = File(baseDir, "AUVORA").apply { mkdirs() }
            val dest = File(outDir, fileName)
            runCatching {
                FileInputStream(tempFile).use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out, 16 * 1024) }
                }
                MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("video/mp4"), null)
                Uri.fromFile(dest)
            }.getOrNull()
        }
    }
}
