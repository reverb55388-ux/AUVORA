package com.example.media

import android.graphics.Matrix
import com.example.model.VideoResizeMode
import kotlin.math.max
import kotlin.math.min

/**
 * Pure math and sensor-hysteresis helper for 360-degree video rotation and aspect-ratio-preserving
 * TextureView matrix transformations.
 */
data class VideoTransformParams(
    val rotationDegrees: Int,
    val unStretchX: Float,
    val unStretchY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val renderedWidth: Float,
    val renderedHeight: Float,
)

object VideoRotationHelper {

    fun normalizeDegrees(degrees: Int): Int {
        val rem = degrees % 360
        return if (rem < 0) rem + 360 else rem
    }

    /**
     * Advances rotation by 90 degrees clockwise: 0 -> 90 -> 180 -> 270 -> 0 (completes 360° cycle).
     */
    fun nextClockwiseRotation(currentDegrees: Int): Int {
        return (normalizeDegrees(currentDegrees) + 90) % 360
    }

    /**
     * Maps raw OrientationEventListener sensor angle (0..359 or -1 for UNKNOWN) into a
     * landscape/portrait decision with hysteresis dead-zones to prevent flicker.
     * Returns null when the sensor angle is unknown or inside a transition zone.
     */
    fun resolveSensorLandscape(sensorDegrees: Int, currentIsLandscape: Boolean): Boolean? {
        if (sensorDegrees < 0) return null
        val angle = sensorDegrees % 360
        val isClearlyLandscape = angle in 60..120 || angle in 240..300
        val isClearlyPortrait = angle <= 30 || angle >= 330 || angle in 150..210
        return when {
            isClearlyLandscape -> true
            isClearlyPortrait -> false
            else -> currentIsLandscape
        }
    }

    /**
     * Computes exact TextureView scaling & rotation parameters so that rotating a portrait or
     * landscape video (e.g., 9:16 TikTok clip or 16:9 movie) by 0/90/180/270 degrees preserves its
     * original aspect ratio and keeps 100% of frames/captions visible without stretching or cropping
     * under FIT / ORIGINAL modes.
     */
    fun computeTransformParams(
        viewWidth: Float,
        viewHeight: Float,
        videoWidth: Int,
        videoHeight: Int,
        rotationDegrees: Int,
        resizeMode: VideoResizeMode,
    ): VideoTransformParams {
        val vw = viewWidth.coerceAtLeast(1f)
        val vh = viewHeight.coerceAtLeast(1f)
        val srcW = videoWidth.coerceAtLeast(1).toFloat()
        val srcH = videoHeight.coerceAtLeast(1).toFloat()
        val normRot = normalizeDegrees(rotationDegrees)
        val isQuarterTurn = normRot == 90 || normRot == 270
        val effW = if (isQuarterTurn) srcH else srcW
        val effH = if (isQuarterTurn) srcW else srcH

        val unStretchX = srcW / vw
        val unStretchY = srcH / vh

        val scaleX: Float
        val scaleY: Float
        val fixedRatio = resizeMode.targetAspectRatio
        if (fixedRatio != null) {
            val viewRatio = vw / vh
            val targetW: Float
            val targetH: Float
            if (fixedRatio > viewRatio) {
                targetW = vw
                targetH = vw / fixedRatio
            } else {
                targetH = vh
                targetW = vh * fixedRatio
            }
            scaleX = targetW / effW
            scaleY = targetH / effH
        } else {
            when (resizeMode) {
                VideoResizeMode.FIT, VideoResizeMode.ORIGINAL -> {
                    val uniform = min(vw / effW, vh / effH)
                    scaleX = uniform
                    scaleY = uniform
                }
                VideoResizeMode.CROP -> {
                    val uniform = max(vw / effW, vh / effH)
                    scaleX = uniform
                    scaleY = uniform
                }
                VideoResizeMode.FILL -> {
                    scaleX = vw / effW
                    scaleY = vh / effH
                }
                else -> {
                    val uniform = min(vw / effW, vh / effH)
                    scaleX = uniform
                    scaleY = uniform
                }
            }
        }

        return VideoTransformParams(
            rotationDegrees = normRot,
            unStretchX = unStretchX,
            unStretchY = unStretchY,
            scaleX = scaleX,
            scaleY = scaleY,
            renderedWidth = effW * scaleX,
            renderedHeight = effH * scaleY,
        )
    }

    fun buildTextureTransformMatrix(
        viewWidth: Float,
        viewHeight: Float,
        videoWidth: Int,
        videoHeight: Int,
        rotationDegrees: Int,
        resizeMode: VideoResizeMode,
        outMatrix: Matrix = Matrix(),
    ): Matrix {
        val params = computeTransformParams(
            viewWidth = viewWidth,
            viewHeight = viewHeight,
            videoWidth = videoWidth,
            videoHeight = videoHeight,
            rotationDegrees = rotationDegrees,
            resizeMode = resizeMode,
        )
        val cx = viewWidth / 2f
        val cy = viewHeight / 2f
        outMatrix.reset()
        outMatrix.postScale(params.unStretchX, params.unStretchY, cx, cy)
        outMatrix.postRotate(params.rotationDegrees.toFloat(), cx, cy)
        outMatrix.postScale(params.scaleX, params.scaleY, cx, cy)
        return outMatrix
    }
}
