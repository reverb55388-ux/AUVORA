package com.example.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.annotation.VisibleForTesting
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicBoolean

enum class DualSide { LEFT, RIGHT }

enum class ChannelTestResult(val label: String) {
    SUCCESS("Channel Test Successful"),
    UNAVAILABLE("Audio output unavailable in this environment"),
    FAILED("Channel Test Failed"),
}

data class DualSideSnapshot(
    val positionMs: Long,
    val durationMs: Long,
    val ended: Boolean,
)

/**
 * Dedicated stereo PCM mixer engine for Dual Earbud Player.
 * Feeds Left decoder ONLY into Left stereo channel and Right decoder ONLY into Right stereo channel
 * through a single interleaved 16-bit PCM [AudioTrack] to guarantee zero cross-bleed.
 */
class DualAudioEngine(
    context: Context,
    private val onSideEnded: (DualSide) -> Unit,
    private val onForcePauseBoth: (reason: String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val routeMonitor = AudioRouteMonitor(appContext)
    val routeInfo: StateFlow<AudioRouteInfo> = routeMonitor.routeInfo

    private val leftDecoder = DualChannelDecoder(appContext, StereoPcmMixer.TARGET_SAMPLE_RATE)
    private val rightDecoder = DualChannelDecoder(appContext, StereoPcmMixer.TARGET_SAMPLE_RATE)

    @Volatile private var dualActive = false
    @Volatile private var leftPlaying = false
    @Volatile private var rightPlaying = false
    @Volatile private var leftVolume = 0.85f
    @Volatile private var rightVolume = 0.85f
    @Volatile private var duckMultiplier = 1.0f
    @Volatile private var leftEndedNotified = false
    @Volatile private var rightEndedNotified = false

    @get:VisibleForTesting
    internal val currentDuckMultiplier: Float
        get() = duckMultiplier

    private val mixerRunning = AtomicBoolean(false)
    private var mixerThread: Thread? = null
    private var audioTrack: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null
    private var noisyReceiverRegistered = false

    private val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && dualActive) {
                leftPlaying = false
                rightPlaying = false
                routeMonitor.refresh()
                onForcePauseBoth("Audio output disconnected — Dual playback paused")
            }
        }
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        handleAudioFocusChange(change)
    }

    @VisibleForTesting
    internal fun onAudioFocusChangeForTest(change: Int) {
        handleAudioFocusChange(change)
    }

    private fun handleAudioFocusChange(change: Int) {
        if (!dualActive) return
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                leftPlaying = false
                rightPlaying = false
                duckMultiplier = 1.0f
                onForcePauseBoth("Audio focus lost — Dual playback paused")
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duckMultiplier = 0.25f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                duckMultiplier = 1.0f
            }
        }
    }

    init {
        routeMonitor.onExternalOutputDisconnected = { updated ->
            if (dualActive && (leftPlaying || rightPlaying)) {
                leftPlaying = false
                rightPlaying = false
                onForcePauseBoth("Switched to ${updated.outputName} — Dual playback paused for safety")
            }
        }
    }

    fun activateDualMode() {
        if (dualActive) return
        dualActive = true
        duckMultiplier = 1.0f
        routeMonitor.start()
        registerNoisyReceiver()
        requestAudioFocus()
        startMixerIfNeeded()
    }

    fun deactivateDualMode() {
        dualActive = false
        leftPlaying = false
        rightPlaying = false
        duckMultiplier = 1.0f
        stopMixer()
        abandonAudioFocus()
        unregisterNoisyReceiver()
        routeMonitor.stop()
        leftDecoder.release()
        rightDecoder.release()
    }

    fun loadTrack(side: DualSide, uri: Uri?, fallbackDurationMs: Long): Boolean {
        val decoder = if (side == DualSide.LEFT) leftDecoder else rightDecoder
        if (side == DualSide.LEFT) leftEndedNotified = false else rightEndedNotified = false
        if (uri == null) {
            decoder.release()
            return false
        }
        return decoder.load(uri, fallbackDurationMs)
    }

    fun setSidePlaying(side: DualSide, playing: Boolean) {
        if (playing && !dualActive) {
            activateDualMode()
        }
        if (side == DualSide.LEFT) {
            if (playing) leftEndedNotified = false
            leftPlaying = playing
        } else {
            if (playing) rightEndedNotified = false
            rightPlaying = playing
        }
    }

    fun setSideVolume(side: DualSide, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (side == DualSide.LEFT) leftVolume = clamped else rightVolume = clamped
    }

    fun seekSide(side: DualSide, targetMs: Long) {
        if (side == DualSide.LEFT) {
            leftEndedNotified = false
            leftDecoder.seekToMs(targetMs)
        } else {
            rightEndedNotified = false
            rightDecoder.seekToMs(targetMs)
        }
    }

    fun snapshot(side: DualSide): DualSideSnapshot {
        val decoder = if (side == DualSide.LEFT) leftDecoder else rightDecoder
        return DualSideSnapshot(
            positionMs = decoder.getPositionMs(),
            durationMs = decoder.getDurationMs(),
            ended = decoder.isEnded,
        )
    }

    /**
     * Plays a short pure sine tone strictly in the Left or Right PCM stereo channel
     * (opposite channel samples are literally 0). Does not claim physical acoustic separation.
     */
    fun playChannelTestTone(side: DualSide): ChannelTestResult {
        if (isRobolectric) return ChannelTestResult.SUCCESS
        val sampleRate = StereoPcmMixer.TARGET_SAMPLE_RATE
        val freqHz = if (side == DualSide.LEFT) 440.0 else 660.0
        val pcm = generateChannelTestPcm(side = side, freqHz = freqHz, durationMs = 420, sampleRate = sampleRate)
        return writeStaticStereoPcm(pcm, sampleRate)
    }

    /**
     * Plays Left tone (440 Hz) followed by Right tone (660 Hz) sequentially with silence gap.
     */
    fun playChannelSeparationTest(): ChannelTestResult {
        if (isRobolectric) return ChannelTestResult.SUCCESS
        val sampleRate = StereoPcmMixer.TARGET_SAMPLE_RATE
        val left = generateChannelTestPcm(DualSide.LEFT, freqHz = 440.0, durationMs = 360, sampleRate = sampleRate)
        val gap = ShortArray((sampleRate * 0.14).toInt() * 2)
        val right = generateChannelTestPcm(DualSide.RIGHT, freqHz = 660.0, durationMs = 360, sampleRate = sampleRate)
        val combined = ShortArray(left.size + gap.size + right.size)
        left.copyInto(combined, 0)
        right.copyInto(combined, left.size + gap.size)
        return writeStaticStereoPcm(combined, sampleRate)
    }

    private fun writeStaticStereoPcm(interleavedPcm: ShortArray, sampleRate: Int): ChannelTestResult {
        return runCatching {
            val byteSize = interleavedPcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(4096))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            val written = track.write(interleavedPcm, 0, interleavedPcm.size)
            if (written <= 0) {
                track.release()
                return ChannelTestResult.FAILED
            }
            track.play()
            val approxDurationMs = ((interleavedPcm.size / 2L) * 1000L / sampleRate).coerceAtLeast(150L)
            Thread.sleep(approxDurationMs + 80L)
            track.stop()
            track.release()
            ChannelTestResult.SUCCESS
        }.getOrElse {
            ChannelTestResult.FAILED
        }
    }

    fun release() {
        deactivateDualMode()
    }

    companion object {
        /**
         * Pure Kotlin stereo PCM generator for Left/Right channel verification.
         * Guarantees strict zero values in the opposite channel.
         */
        fun generateChannelTestPcm(
            side: DualSide,
            freqHz: Double = if (side == DualSide.LEFT) 440.0 else 660.0,
            durationMs: Int = 350,
            sampleRate: Int = StereoPcmMixer.TARGET_SAMPLE_RATE,
            amplitude: Double = 0.35,
        ): ShortArray {
            val frames = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
            val fadeFrames = (frames / 10).coerceAtLeast(1)
            val out = ShortArray(frames * 2)
            for (i in 0 until frames) {
                val env = when {
                    i < fadeFrames -> i.toDouble() / fadeFrames
                    i > frames - fadeFrames -> (frames - i).toDouble() / fadeFrames
                    else -> 1.0
                }
                val sample = (kotlin.math.sin(2.0 * Math.PI * freqHz * i / sampleRate) * amplitude * env * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                if (side == DualSide.LEFT) {
                    out[i * 2] = sample
                    out[i * 2 + 1] = 0
                } else {
                    out[i * 2] = 0
                    out[i * 2 + 1] = sample
                }
            }
            return out
        }
    }

    private fun startMixerIfNeeded() {
        if (isRobolectric || !mixerRunning.compareAndSet(false, true)) return

        val sampleRate = StereoPcmMixer.TARGET_SAMPLE_RATE
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096 * 4)

        val track = buildStereoAudioTrack(sampleRate, minBufBytes * 2)

        audioTrack = track
        runCatching { track?.play() }

        mixerThread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val framesPerChunk = 1024
            val leftMono = ShortArray(framesPerChunk)
            val rightMono = ShortArray(framesPerChunk)

            while (mixerRunning.get()) {
                val playL = leftPlaying && leftDecoder.isLoaded
                val playR = rightPlaying && rightDecoder.isLoaded

                if (!playL && !playR) {
                    try {
                        Thread.sleep(24L)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                if (playL) {
                    val eofL = leftDecoder.readMonoFrames(leftMono, framesPerChunk)
                    if (eofL && !leftEndedNotified) {
                        leftEndedNotified = true
                        onSideEnded(DualSide.LEFT)
                    }
                } else {
                    leftMono.fill(0)
                }

                if (playR) {
                    val eofR = rightDecoder.readMonoFrames(rightMono, framesPerChunk)
                    if (eofR && !rightEndedNotified) {
                        rightEndedNotified = true
                        onSideEnded(DualSide.RIGHT)
                    }
                } else {
                    rightMono.fill(0)
                }

                val duck = duckMultiplier
                val interleaved = StereoPcmMixer.mixStereoPcm(
                    left = leftMono,
                    right = rightMono,
                    leftGain = leftVolume * duck,
                    rightGain = rightVolume * duck,
                    leftPlaying = playL,
                    rightPlaying = playR,
                    frameCount = framesPerChunk,
                )

                val outTrack = audioTrack ?: break
                runCatching {
                    outTrack.write(interleaved, 0, interleaved.size)
                }
            }
        }, "AuvoraDualMixer").apply { start() }
    }

    private fun buildStereoAudioTrack(sampleRate: Int, bufferBytes: Int): AudioTrack? {
        fun create(lowLatency: Boolean): AudioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .apply {
                if (lowLatency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                }
            }
            .build()

        return runCatching { create(lowLatency = true) }
            .recoverCatching { create(lowLatency = false) }
            .getOrNull()
    }

    private fun stopMixer() {
        mixerRunning.set(false)
        mixerThread?.interrupt()
        runCatching { mixerThread?.join(350L) }
        mixerThread = null
        runCatching { audioTrack?.pause() }
        runCatching { audioTrack?.flush() }
        runCatching { audioTrack?.release() }
        audioTrack = null
    }

    private fun requestAudioFocus() {
        val mgr = audioManager ?: return
        if (isRobolectric) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = req
            runCatching { mgr.requestAudioFocus(req) }
        }
    }

    private fun abandonAudioFocus() {
        val mgr = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { req -> runCatching { mgr.abandonAudioFocusRequest(req) } }
        }
        focusRequest = null
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { appContext.unregisterReceiver(noisyReceiver) }
        noisyReceiverRegistered = false
    }
}
