package com.example.media

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build

/**
 * Streaming local audio decoder built on [MediaExtractor] + [MediaCodec].
 * Outputs mono 16-bit PCM resampled to [StereoPcmMixer.TARGET_SAMPLE_RATE] (44.1 kHz).
 * Designed to be safely read from a single mixer thread per channel.
 */
class DualChannelDecoder(
    private val context: Context,
    private val targetSampleRate: Int = StereoPcmMixer.TARGET_SAMPLE_RATE,
) {
    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private var inputDone = false
    private var outputDone = false
    private var sampleRate = targetSampleRate
    private var channelCount = 1
    private var encodingBits = 16
    private var isFloatPcm = false
    private var durationMs: Long = 0L
    private var positionMs: Long = 0L
    private var loadedUri: Uri? = null

    private var pendingMono = ShortArray(0)
    private var pendingOffset = 0
    private val bufferInfo = MediaCodec.BufferInfo()
    private val lock = Any()

    val isLoaded: Boolean get() = synchronized(lock) { loadedUri != null && codec != null }
    val isEnded: Boolean get() = synchronized(lock) { outputDone && pendingOffset >= pendingMono.size }

    fun getPositionMs(): Long = synchronized(lock) { positionMs }
    fun getDurationMs(): Long = synchronized(lock) { durationMs }

    fun load(uri: Uri, fallbackDurationMs: Long = 0L): Boolean = synchronized(lock) {
        releaseLocked()
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            loadedUri = uri
            durationMs = fallbackDurationMs
            positionMs = 0L
            return false
        }
        return runCatching {
            val ext = MediaExtractor()
            ext.setDataSource(context, uri, null)
            val trackIndex = (0 until ext.trackCount).firstOrNull { idx ->
                val mime = ext.getTrackFormat(idx).getString(MediaFormat.KEY_MIME).orEmpty()
                mime.startsWith("audio/")
            } ?: run {
                ext.release()
                return false
            }
            ext.selectTrack(trackIndex)
            val format = ext.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: run {
                ext.release()
                return false
            }
            sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else targetSampleRate
            channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1
            durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION) / 1000L
            } else fallbackDurationMs

            val mc = MediaCodec.createDecoderByType(mime)
            mc.configure(format, null, null, 0)
            mc.start()
            updateOutputEncodingLocked(mc.outputFormat)

            extractor = ext
            codec = mc
            loadedUri = uri
            inputDone = false
            outputDone = false
            pendingMono = ShortArray(0)
            pendingOffset = 0
            positionMs = 0L
            true
        }.getOrElse {
            releaseLocked()
            false
        }
    }

    fun seekToMs(targetMs: Long) {
        synchronized(lock) {
            val ext = extractor ?: return
            val mc = codec ?: return
            val clampedMs = targetMs.coerceIn(0L, durationMs.takeIf { it > 0L } ?: targetMs.coerceAtLeast(0L))
            runCatching {
                ext.seekTo(clampedMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                mc.flush()
                pendingMono = ShortArray(0)
                pendingOffset = 0
                inputDone = false
                outputDone = false
                positionMs = clampedMs
            }
        }
    }

    /**
     * Reads up to [framesNeeded] mono 44.1 kHz samples into [dest], zero-padding the remainder
     * on EOF or decode stall. Returns true if audio reached EOF.
     */
    fun readMonoFrames(dest: ShortArray, framesNeeded: Int): Boolean = synchronized(lock) {
        var filled = 0
        val mc = codec
        val ext = extractor
        if (mc == null || ext == null) {
            dest.fill(0, 0, framesNeeded.coerceAtMost(dest.size))
            return false
        }

        var spinGuard = 0
        while (filled < framesNeeded && spinGuard < 24) {
            val available = pendingMono.size - pendingOffset
            if (available > 0) {
                val copy = minOf(available, framesNeeded - filled)
                System.arraycopy(pendingMono, pendingOffset, dest, filled, copy)
                pendingOffset += copy
                filled += copy
                continue
            }
            if (outputDone) break
            spinGuard++
            pumpCodecLocked(ext, mc)
        }

        if (filled < framesNeeded) {
            dest.fill(0, filled, framesNeeded.coerceAtMost(dest.size))
        }
        return outputDone && pendingOffset >= pendingMono.size
    }

    private fun pumpCodecLocked(ext: MediaExtractor, mc: MediaCodec) {
        runCatching {
            if (!inputDone) {
                val inIdx = mc.dequeueInputBuffer(4_000L)
                if (inIdx >= 0) {
                    val inBuf = mc.getInputBuffer(inIdx)
                    if (inBuf != null) {
                        val size = ext.readSampleData(inBuf, 0)
                        if (size < 0) {
                            mc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val pts = ext.sampleTime.coerceAtLeast(0L)
                            mc.queueInputBuffer(inIdx, 0, size, pts, 0)
                            ext.advance()
                        }
                    }
                }
            }

            val outIdx = mc.dequeueOutputBuffer(bufferInfo, 4_000L)
            when {
                outIdx >= 0 -> {
                    val outBuf = mc.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        val bytes = ByteArray(bufferInfo.size)
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        outBuf.get(bytes)
                        val mono = StereoPcmMixer.downmixToMono(
                            rawBytes = bytes,
                            length = bytes.size,
                            channelCount = channelCount,
                            encodingBits = encodingBits,
                            isFloat = isFloatPcm,
                        )
                        pendingMono = StereoPcmMixer.resampleLinear(mono, sampleRate, targetSampleRate)
                        pendingOffset = 0
                        if (bufferInfo.presentationTimeUs >= 0L) {
                            positionMs = bufferInfo.presentationTimeUs / 1000L
                        }
                    }
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                    mc.releaseOutputBuffer(outIdx, false)
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    updateOutputEncodingLocked(mc.outputFormat)
                }
            }
        }.onFailure {
            outputDone = true
        }
    }

    private fun updateOutputEncodingLocked(format: MediaFormat) {
        if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        }
        if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        }
        if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            when (format.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                AudioFormat.ENCODING_PCM_8BIT -> {
                    encodingBits = 8
                    isFloatPcm = false
                }
                AudioFormat.ENCODING_PCM_FLOAT -> {
                    encodingBits = 32
                    isFloatPcm = true
                }
                else -> {
                    encodingBits = 16
                    isFloatPcm = false
                }
            }
        }
    }

    fun release() = synchronized(lock) {
        releaseLocked()
    }

    private fun releaseLocked() {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { extractor?.release() }
        codec = null
        extractor = null
        loadedUri = null
        pendingMono = ShortArray(0)
        pendingOffset = 0
        inputDone = false
        outputDone = false
        positionMs = 0L
        durationMs = 0L
    }
}
