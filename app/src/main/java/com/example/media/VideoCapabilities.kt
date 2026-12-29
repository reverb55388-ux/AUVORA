package com.example.media

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.view.Display
import android.view.View

data class HdrSupportInfo(
    val displaySupportsHdr: Boolean,
    val supportedHdrTypes: List<String>,
    val hardwareHdrDecoders: List<String>,
) {
    val isFullHdrReady: Boolean
        get() = displaySupportsHdr && hardwareHdrDecoders.isNotEmpty()

    val statusSummary: String
        get() = when {
            isFullHdrReady -> "HDR Display & Hardware Decoding Supported"
            displaySupportsHdr -> "HDR Display Detected (Software/Fallback Decoding)"
            hardwareHdrDecoders.isNotEmpty() -> "SDR Display (HDR Content Tone-Mapped)"
            else -> "SDR Display (Standard Playback)"
        }
}

object VideoCapabilities {

    fun inspectHdrCapabilities(context: Context, view: View? = null): HdrSupportInfo {
        val hdrTypes = mutableListOf<String>()
        try {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && view?.display != null) {
                view.display
            } else {
                val dm = context.getSystemService(DisplayManager::class.java)
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && display != null) {
                val caps = display.hdrCapabilities
                if (caps != null) {
                    @Suppress("DEPRECATION")
                    val types = caps.supportedHdrTypes
                    for (type in types) {
                        when (type) {
                            Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> hdrTypes.add("Dolby Vision")
                            Display.HdrCapabilities.HDR_TYPE_HDR10 -> hdrTypes.add("HDR10")
                            Display.HdrCapabilities.HDR_TYPE_HLG -> hdrTypes.add("HLG")
                            Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> hdrTypes.add("HDR10+")
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Gracefully fall back to SDR status in restricted/test environments
        }

        val decoders = detectHardwareHdrDecoders()
        return HdrSupportInfo(
            displaySupportsHdr = hdrTypes.isNotEmpty(),
            supportedHdrTypes = hdrTypes.distinct(),
            hardwareHdrDecoders = decoders,
        )
    }

    private fun detectHardwareHdrDecoders(): List<String> {
        val found = linkedSetOf<String>()
        try {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (info in codecList.codecInfos) {
                if (info.isEncoder) continue
                val isHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    !info.name.startsWith("OMX.google.", ignoreCase = true) &&
                        !info.name.startsWith("c2.android.", ignoreCase = true)
                }
                if (!isHardware) continue

                for (mime in info.supportedTypes) {
                    when {
                        mime.equals("video/hevc", ignoreCase = true) -> {
                            val caps = safeGetCaps(info, mime) ?: continue
                            val hasMain10 = caps.profileLevels.any { pl ->
                                pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                                    pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                        pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus)
                            }
                            if (hasMain10) found.add("HEVC Main10")
                        }
                        mime.equals("video/x-vnd.on2.vp9", ignoreCase = true) -> {
                            val caps = safeGetCaps(info, mime) ?: continue
                            val hasHdr = caps.profileLevels.any { pl ->
                                pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2 ||
                                    pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR ||
                                    pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3HDR ||
                                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                        (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR10Plus ||
                                            pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile3HDR10Plus))
                            }
                            if (hasHdr) found.add("VP9 HDR")
                        }
                        mime.equals("video/av01", ignoreCase = true) &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                            val caps = safeGetCaps(info, mime) ?: continue
                            val hasHdr = caps.profileLevels.any { pl ->
                                pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10 ||
                                    pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10 ||
                                    pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus
                            }
                            if (hasHdr) found.add("AV1 HDR")
                        }
                        mime.equals("video/dolby-vision", ignoreCase = true) -> {
                            found.add("Dolby Vision")
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Gracefully ignore codec enumeration issues on older/emulated devices
        }
        return found.toList()
    }

    private fun safeGetCaps(info: MediaCodecInfo, mime: String): MediaCodecInfo.CodecCapabilities? {
        return try {
            info.getCapabilitiesForType(mime)
        } catch (_: Throwable) {
            null
        }
    }
}
