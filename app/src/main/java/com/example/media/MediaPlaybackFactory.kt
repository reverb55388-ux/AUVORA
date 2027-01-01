package com.example.media

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.AdtsExtractor
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import java.util.Locale

@OptIn(UnstableApi::class)
object MediaPlaybackFactory {

    val SUPPORTED_VIDEO_CONTAINERS = setOf(
        "mkv", "mp4", "m4v", "avi", "mov", "webm", "ts", "m2ts", "flv", "3gp", "3gpp",
    )

    val SUPPORTED_AUDIO_CONTAINERS = setOf(
        "mp3", "aac", "m4a", "flac", "ogg", "oga", "opus", "wav",
    )

    val SUPPORTED_VIDEO_CODEC_MIMES = listOf(
        MimeTypes.VIDEO_H264,
        MimeTypes.VIDEO_H265, // HEVC / H.265
        MimeTypes.VIDEO_AV1,
        MimeTypes.VIDEO_VP9,
        MimeTypes.VIDEO_VP8,
        MimeTypes.VIDEO_MP4V,
        MimeTypes.VIDEO_H263,
    )

    fun createDataSourceFactory(context: Context): DataSource.Factory {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("AUVORA/2.4 (Android)")
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(true)
        val defaultFactory = DefaultDataSource.Factory(context, httpFactory)
        return DataSource.Factory {
            val defaultDs = defaultFactory.createDataSource()
            object : DataSource {
                private var delegate: DataSource = defaultDs
                override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
                    defaultDs.addTransferListener(transferListener)
                }

                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    val scheme = dataSpec.uri.scheme?.lowercase(Locale.US)
                    delegate = if (scheme == "ftp" || scheme == "ftps") FtpUrlDataSource() else defaultDs
                    return delegate.open(dataSpec)
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                    delegate.read(buffer, offset, length)

                override fun getUri(): Uri? = delegate.uri

                override fun close() = delegate.close()
            }
        }
    }

    fun createExtractorsFactory(): DefaultExtractorsFactory {
        return DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
            .setAdtsExtractorFlags(AdtsExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            .setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
            .setTsExtractorFlags(
                DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                    DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS,
            )
    }

    fun createRenderersFactory(context: Context): DefaultRenderersFactory {
        return DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)
    }

    fun createExoPlayer(
        context: Context,
        audioUsage: Int = C.USAGE_MEDIA,
        audioContentType: Int = C.AUDIO_CONTENT_TYPE_MOVIE,
        handleAudioFocus: Boolean = true,
        handleAudioBecomingNoisy: Boolean = true,
    ): ExoPlayer {
        val extractorsFactory = createExtractorsFactory()
        val dataSourceFactory = createDataSourceFactory(context)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
        val renderersFactory = createRenderersFactory(context)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(audioUsage)
            .setContentType(audioContentType)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioBecomingNoisy)
            .build()
    }

    fun inferPlayableMimeType(declaredMimeType: String?, fileNameOrUri: String?): String? {
        val cleaned = declaredMimeType?.trim()?.lowercase(Locale.US)
        if (!cleaned.isNullOrBlank() &&
            cleaned != "*/*" &&
            cleaned != "video/*" &&
            cleaned != "audio/*" &&
            cleaned != "application/octet-stream"
        ) {
            return when (cleaned) {
                "video/x-matroska", "video/mkv" -> MimeTypes.VIDEO_MATROSKA
                "video/avi", "video/msvideo", "video/x-msvideo" -> MimeTypes.VIDEO_AVI
                "video/quicktime" -> MimeTypes.VIDEO_MP4
                "video/mp2t", "video/ts" -> MimeTypes.VIDEO_MP2T
                "video/x-flv", "video/flv" -> MimeTypes.VIDEO_FLV
                "video/3gpp", "video/3gp" -> MimeTypes.VIDEO_H263
                "audio/x-flac" -> MimeTypes.AUDIO_FLAC
                "audio/x-wav", "audio/wave" -> MimeTypes.AUDIO_WAV
                "audio/vorbis", "application/ogg" -> MimeTypes.AUDIO_OGG
                else -> declaredMimeType.trim()
            }
        }
        val ext = fileNameOrUri
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.US)
            .orEmpty()
        return when (ext) {
            "mkv" -> MimeTypes.VIDEO_MATROSKA
            "webm" -> MimeTypes.VIDEO_WEBM
            "mp4", "m4v" -> MimeTypes.VIDEO_MP4
            "mov" -> MimeTypes.VIDEO_MP4
            "avi" -> MimeTypes.VIDEO_AVI
            "ts", "m2ts" -> MimeTypes.VIDEO_MP2T
            "flv" -> MimeTypes.VIDEO_FLV
            "3gp", "3gpp" -> MimeTypes.VIDEO_H263
            "mp3" -> MimeTypes.AUDIO_MPEG
            "aac" -> MimeTypes.AUDIO_AAC
            "m4a" -> MimeTypes.AUDIO_MP4
            "flac" -> MimeTypes.AUDIO_FLAC
            "ogg", "oga", "opus" -> MimeTypes.AUDIO_OGG
            "wav" -> MimeTypes.AUDIO_WAV
            else -> null
        }
    }

    fun normalizeAudioFormatLabel(declaredMime: String?, displayName: String?): String {
        val ext = displayName?.substringAfterLast('.', "")?.uppercase(Locale.US).orEmpty()
        val mime = declaredMime.orEmpty().lowercase(Locale.US)
        return when {
            mime == MimeTypes.AUDIO_MPEG || mime == "audio/mp3" || ext == "MP3" -> "MP3"
            mime == MimeTypes.AUDIO_AAC || mime == "audio/aac-adts" || mime == MimeTypes.AUDIO_MP4 || ext == "AAC" || ext == "M4A" -> "AAC"
            mime.contains("flac") || ext == "FLAC" -> "FLAC"
            mime.contains("ogg") || mime.contains("vorbis") || mime.contains("opus") || ext == "OGG" || ext == "OPUS" -> "OGG"
            mime.contains("wav") || ext == "WAV" -> "WAV"
            ext.isNotBlank() && ext.length <= 5 -> ext
            mime.contains('/') -> mime.substringAfter('/').substringAfter("x-").uppercase(Locale.US)
            else -> "AUDIO"
        }
    }

    fun friendlyPlaybackErrorMessage(
        error: PlaybackException,
        mediaLabel: String,
        isVideo: Boolean,
    ): String {
        val safeName = mediaLabel.trim().ifBlank { if (isVideo) "this video" else "this audio file" }
        val ext = safeName.substringAfterLast('.', "").uppercase(Locale.US)
            .takeIf { it.isNotBlank() && it != safeName.uppercase(Locale.US) && it.length <= 5 }
        val extPhrase = if (ext != null) "$ext format " else "format "
        val causeMessage = generateSequence<Throwable>(error) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase(Locale.US)
        val codecHint = when {
            "hevc" in causeMessage || "h265" in causeMessage -> "the HEVC / H.265 video stream "
            "av1" in causeMessage || "av01" in causeMessage -> "the AV1 video stream "
            "vp9" in causeMessage -> "the VP9 video stream "
            "flac" in causeMessage -> "the FLAC audio stream "
            "opus" in causeMessage || "vorbis" in causeMessage -> "the OGG audio stream "
            else -> "this "
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "Could not open \"$safeName\". The file may have been moved or deleted."
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                "Storage permission is needed to play \"$safeName\"."
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
                "Could not connect to \"$safeName\". Check your internet or local network connection."
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_TIMEOUT ->
                "Timed out connecting to \"$safeName\". The server or share did not respond."
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                "Could not play \"$safeName\". The link returned an HTTP error or is no longer available."
            PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ->
                "The link \"$safeName\" did not point to a playable audio or video stream."
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED ->
                "Could not open unencrypted HTTP stream \"$safeName\"."
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                "Unable to stream \"$safeName\". Check the link or network connection and try again."
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
                "Cannot play \"$safeName\" because the ${extPhrase}isn't supported on this device."
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
                "Cannot play \"$safeName\" because the file appears incomplete or damaged."
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                "This device cannot decode ${codecHint}in \"$safeName\"."
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ->
                "Unable to start audio output for \"$safeName\". Check your volume or audio device and try again."
            else ->
                "Unable to play \"$safeName\". This ${if (isVideo) "video" else "audio"} format isn't supported on your device or the link cannot play."
        }
    }

    /**
     * Checks that [DefaultExtractorsFactory] resolves at least one container extractor
     * for each extension. Used both for runtime confidence checks and unit tests.
     */
    fun canResolveExtractorsForExtension(extension: String): Boolean {
        val normalized = extension.trim().trimStart('.').lowercase(Locale.US)
        if (normalized.isEmpty()) return false
        val uri = Uri.parse("file:///auvora_probe.$normalized")
        val mime = inferPlayableMimeType(null, "probe.$normalized")
        val headers: Map<String, List<String>> = if (mime != null) {
            mapOf("Content-Type" to listOf(mime))
        } else {
            emptyMap()
        }
        val extractors = createExtractorsFactory().createExtractors(uri, headers)
        return extractors.isNotEmpty()
    }
}
