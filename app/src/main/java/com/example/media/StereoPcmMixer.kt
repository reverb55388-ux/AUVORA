package com.example.media

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Pure Kotlin PCM DSP helpers for Dual Earbud Player.
 * Guarantees 100% strict Left/Right stereo channel isolation with zero cross-bleed,
 * independent volume scaling, independent pause silence, linear resampling, and soft limiting.
 */
object StereoPcmMixer {

    const val TARGET_SAMPLE_RATE = 44100

    /**
     * Converts raw PCM bytes (8-bit unsigned, 16-bit signed LE, or 32-bit float LE)
     * with [channelCount] channels into a mono 16-bit signed [ShortArray].
     */
    fun downmixToMono(
        rawBytes: ByteArray,
        length: Int,
        channelCount: Int,
        encodingBits: Int,
        isFloat: Boolean = false,
    ): ShortArray {
        if (length <= 0 || channelCount <= 0) return ShortArray(0)
        val safeChannels = channelCount.coerceAtLeast(1)

        return when {
            isFloat -> {
                val sampleCount = length / 4
                val frameCount = sampleCount / safeChannels
                if (frameCount <= 0) return ShortArray(0)
                val buf = ByteBuffer.wrap(rawBytes, 0, length).order(ByteOrder.LITTLE_ENDIAN)
                val out = ShortArray(frameCount)
                for (f in 0 until frameCount) {
                    var sum = 0f
                    for (c in 0 until safeChannels) {
                        sum += buf.float
                    }
                    val mono = (sum / safeChannels).coerceIn(-1f, 1f)
                    out[f] = (mono * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                out
            }
            encodingBits == 8 -> {
                val frameCount = length / safeChannels
                if (frameCount <= 0) return ShortArray(0)
                val out = ShortArray(frameCount)
                var idx = 0
                for (f in 0 until frameCount) {
                    var sum = 0
                    for (c in 0 until safeChannels) {
                        val unsigned = rawBytes[idx++].toInt() and 0xFF
                        sum += (unsigned - 128) shl 8
                    }
                    out[f] = (sum / safeChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                out
            }
            else -> { // 16-bit signed LE
                val sampleCount = length / 2
                val frameCount = sampleCount / safeChannels
                if (frameCount <= 0) return ShortArray(0)
                val buf = ByteBuffer.wrap(rawBytes, 0, length).order(ByteOrder.LITTLE_ENDIAN)
                val out = ShortArray(frameCount)
                for (f in 0 until frameCount) {
                    var sum = 0
                    for (c in 0 until safeChannels) {
                        sum += buf.short.toInt()
                    }
                    out[f] = (sum / safeChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                out
            }
        }
    }

    /**
     * Linearly resamples mono 16-bit PCM from [srcRate] to [dstRate].
     */
    fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate <= 0 || dstRate <= 0 || srcRate == dstRate) {
            return input
        }
        val outLen = ((input.size.toLong() * dstRate.toLong()) / srcRate.toLong()).toInt().coerceAtLeast(1)
        val out = ShortArray(outLen)
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceAtMost(input.lastIndex)
            val frac = srcPos - idx0
            val s0 = input[idx0].toDouble()
            val s1 = input[idx1].toDouble()
            out[i] = (s0 + (s1 - s0) * frac).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    /**
     * Interleaves independent mono Left and Right buffers into one stereo PCM 16-bit buffer:
     *   output[2 * i]     = LEFT ONLY (0 if paused)
     *   output[2 * i + 1] = RIGHT ONLY (0 if paused)
     * Applies per-channel gain independently and soft-limits to avoid digital clipping.
     */
    fun mixStereoPcm(
        left: ShortArray,
        right: ShortArray,
        leftGain: Float,
        rightGain: Float,
        leftPlaying: Boolean,
        rightPlaying: Boolean,
        frameCount: Int = maxOf(left.size, right.size),
    ): ShortArray {
        val safeFrames = frameCount.coerceAtLeast(0)
        val out = ShortArray(safeFrames * 2)
        val lGain = if (leftPlaying) leftGain.coerceIn(0f, 1.5f) else 0f
        val rGain = if (rightPlaying) rightGain.coerceIn(0f, 1.5f) else 0f

        for (i in 0 until safeFrames) {
            val rawL = if (leftPlaying && i < left.size) left[i].toFloat() * lGain else 0f
            val rawR = if (rightPlaying && i < right.size) right[i].toFloat() * rGain else 0f
            out[i * 2] = limitSample(rawL)
            out[i * 2 + 1] = limitSample(rawR)
        }
        return out
    }

    /**
     * Clamps samples cleanly inside [-32768, 32767] with gentle soft limiting above 90% full scale.
     */
    fun limitSample(value: Float): Short {
        val normalized = value / 32767f
        val limited = if (kotlin.math.abs(normalized) <= 0.9f) {
            normalized
        } else {
            val excess = kotlin.math.abs(normalized) - 0.9f
            val compressed = 0.9f + 0.1f * tanh(excess * 5.0).toFloat()
            if (normalized >= 0f) compressed else -compressed
        }
        return (limited * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}
