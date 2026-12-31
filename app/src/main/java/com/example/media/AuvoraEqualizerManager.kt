package com.example.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.media3.common.C
import com.example.model.AudioEqualizerSettings
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Shared 5-band Equalizer + BassBoost AudioEffect engine across BOTH audio playback
 * (AuvoraPlaybackService) and video playback (VideoPlayerScreen / ExoPlayer).
 * Safely guards hardware AudioEffect calls so Robolectric / unsupported DSPs never crash.
 */
object AuvoraEqualizerManager {

    private data class AttachedEffects(
        val equalizer: Equalizer?,
        val bassBoost: BassBoost?,
    )

    private val attachedBySession = ConcurrentHashMap<Int, AttachedEffects>()
    @Volatile
    private var currentSettings: AudioEqualizerSettings = AudioEqualizerSettings()

    fun getCurrentSettings(): AudioEqualizerSettings = currentSettings

    fun attachSession(audioSessionId: Int, settings: AudioEqualizerSettings = currentSettings) {
        currentSettings = settings
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return

        val existing = attachedBySession[audioSessionId]
        if (existing != null) {
            applyToEffects(existing, settings)
            return
        }

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        val bb = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        if (eq != null || bb != null) {
            val bundle = AttachedEffects(eq, bb)
            attachedBySession[audioSessionId] = bundle
            applyToEffects(bundle, settings)
        }
    }

    fun applySettings(settings: AudioEqualizerSettings) {
        currentSettings = settings
        attachedBySession.values.forEach { bundle ->
            applyToEffects(bundle, settings)
        }
    }

    fun detachSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        val removed = attachedBySession.remove(audioSessionId) ?: return
        runCatching { removed.equalizer?.release() }
        runCatching { removed.bassBoost?.release() }
    }

    private fun applyToEffects(bundle: AttachedEffects, settings: AudioEqualizerSettings) {
        val normalizedBands = settings.bands.take(5).let { list ->
            if (list.size == 5) list else list + List(5 - list.size) { 0.5f }
        }
        bundle.equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.enabled
                val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
                val range = eq.bandLevelRange
                val minMb = range.getOrNull(0)?.toFloat() ?: -1500f
                val maxMb = range.getOrNull(1)?.toFloat() ?: 1500f
                for (bandIdx in 0 until bandCount) {
                    val mappedNorm = if (bandCount == 1) {
                        normalizedBands[2]
                    } else {
                        val pos = bandIdx.toFloat() * 4f / (bandCount - 1).toFloat()
                        val lo = pos.toInt().coerceIn(0, 4)
                        val hi = (lo + 1).coerceIn(0, 4)
                        val frac = pos - lo
                        normalizedBands[lo] * (1f - frac) + normalizedBands[hi] * frac
                    }.coerceIn(0f, 1f)
                    val targetMb = (minMb + (maxMb - minMb) * mappedNorm)
                        .roundToInt()
                        .coerceIn(minMb.toInt(), maxMb.toInt())
                        .toShort()
                    eq.setBandLevel(bandIdx.toShort(), targetMb)
                }
            }
        }
        bundle.bassBoost?.let { bb ->
            runCatching {
                val strengthNorm = settings.bassBoost.coerceIn(0f, 1f)
                val strength = (strengthNorm * 1000f).roundToInt().coerceIn(0, 1000).toShort()
                bb.enabled = settings.enabled && strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        }
    }
}
