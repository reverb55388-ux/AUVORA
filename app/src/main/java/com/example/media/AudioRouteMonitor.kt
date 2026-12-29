package com.example.media

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioOutputType(val label: String) {
    BLUETOOTH_STEREO("Bluetooth Stereo"),
    WIRED_HEADSET("Wired Headphones"),
    USB_AUDIO("USB Audio"),
    SPEAKER("Device Speaker"),
    UNKNOWN("Audio Output"),
}

@Immutable
data class ConnectedAudioDeviceInfo(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isBluetooth: Boolean,
    val isStereoSupported: Boolean,
    val channelCounts: List<Int>,
    val sampleRates: List<Int>,
)

@Immutable
data class AudioRouteInfo(
    val outputName: String = "Device Speaker",
    val outputType: AudioOutputType = AudioOutputType.SPEAKER,
    val isBluetoothConnected: Boolean = false,
    val isWiredConnected: Boolean = false,
    val isStereoReliable: Boolean = false,
    val compatibilityWarning: String? = null,
)

/**
 * Monitors active audio output routes using [AudioManager.getDevices] and [AudioDeviceCallback].
 * Requires NO Bluetooth runtime permissions (Play Policy compliant).
 */
class AudioRouteMonitor(context: Context) {

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var registered = false

    private val _routeInfo = MutableStateFlow(evaluateCurrentRoute())
    val routeInfo: StateFlow<AudioRouteInfo> = _routeInfo.asStateFlow()

    var onExternalOutputDisconnected: ((AudioRouteInfo) -> Unit)? = null

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val previous = _routeInfo.value
            val updated = refresh()
            val lostExternal = (previous.isBluetoothConnected && !updated.isBluetoothConnected) ||
                (previous.isWiredConnected && !updated.isWiredConnected)
            if (lostExternal) {
                onExternalOutputDisconnected?.invoke(updated)
            }
        }
    }

    fun start() {
        val mgr = audioManager ?: return
        if (registered) return
        runCatching {
            mgr.registerAudioDeviceCallback(callback, mainHandler)
            registered = true
        }
        refresh()
    }

    fun stop() {
        val mgr = audioManager ?: return
        if (!registered) return
        runCatching {
            mgr.unregisterAudioDeviceCallback(callback)
        }
        registered = false
    }

    fun refresh(): AudioRouteInfo {
        val next = evaluateCurrentRoute()
        _routeInfo.value = next
        return next
    }

    /**
     * Lists currently connected external/headset audio output devices without any Bluetooth runtime permissions.
     * Excludes built-in earpiece/speaker entries so the Dual Earbud UI focuses on stereo headset/earbud outputs.
     */
    fun scanOutputDevices(): List<ConnectedAudioDeviceInfo> {
        val devices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        }.getOrDefault(emptyArray())
        return devices.filter { d ->
            d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (
                    d.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                    ))
        }.map { d ->
            val name = runCatching { d.productName?.toString() }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: defaultLabelForType(d.type)
            val channels = runCatching { d.channelCounts.toList() }.getOrDefault(emptyList())
            val rates = runCatching { d.sampleRates.toList() }.getOrDefault(emptyList())
            val isBt = d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (d.type == AudioDeviceInfo.TYPE_BLE_HEADSET || d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            val stereoVerified = channels.isEmpty() || channels.any { it >= 2 }
            val isBleSpeaker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            ConnectedAudioDeviceInfo(
                id = d.id,
                name = name,
                typeLabel = defaultLabelForType(d.type),
                isBluetooth = isBt,
                isStereoSupported = stereoVerified && !isBleSpeaker,
                channelCounts = channels,
                sampleRates = rates,
            )
        }
    }

    private fun defaultLabelForType(type: Int): String = when {
        type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Stereo"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE Audio Headset"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_SPEAKER -> "LE Audio Speaker"
        type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
        type == AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
        type == AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset"
        type == AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
        else -> "Audio Output"
    }

    private fun evaluateCurrentRoute(): AudioRouteInfo {
        val devices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        }.getOrDefault(emptyArray())
        return classifyOutputDevices(devices.toList())
    }

    companion object {
        fun classifyOutputDevices(devices: List<AudioDeviceInfo>): AudioRouteInfo {
            val btA2dp = devices.firstOrNull { d ->
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
            if (btA2dp != null) {
                val productName = runCatching { btA2dp.productName?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Bluetooth Stereo Device"
                val isBleSpeaker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    btA2dp.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                return AudioRouteInfo(
                    outputName = productName,
                    outputType = AudioOutputType.BLUETOOTH_STEREO,
                    isBluetoothConnected = true,
                    isWiredConnected = false,
                    isStereoReliable = !isBleSpeaker,
                    compatibilityWarning = if (isBleSpeaker) {
                        "Connected Bluetooth speaker may merge L/R channels. Use stereo earbuds for best separation."
                    } else {
                        "Note: Some Bluetooth earbuds apply mono mixing or spatial effects that reduce L/R separation."
                    },
                )
            }

            val wired = devices.firstOrNull { d ->
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            }
            if (wired != null) {
                val name = runCatching { wired.productName?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Wired Headphones"
                return AudioRouteInfo(
                    outputName = name,
                    outputType = AudioOutputType.WIRED_HEADSET,
                    isBluetoothConnected = false,
                    isWiredConnected = true,
                    isStereoReliable = true,
                    compatibilityWarning = null,
                )
            }

            val usb = devices.firstOrNull { d ->
                d.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    d.type == AudioDeviceInfo.TYPE_USB_DEVICE
            }
            if (usb != null) {
                val name = runCatching { usb.productName?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "USB Audio Device"
                return AudioRouteInfo(
                    outputName = name,
                    outputType = AudioOutputType.USB_AUDIO,
                    isBluetoothConnected = false,
                    isWiredConnected = true,
                    isStereoReliable = true,
                    compatibilityWarning = null,
                )
            }

            val speaker = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            return if (speaker != null) {
                evaluateSpeakerRoute()
            } else {
                AudioRouteInfo(
                    outputName = "Audio Output",
                    outputType = AudioOutputType.UNKNOWN,
                    isBluetoothConnected = false,
                    isWiredConnected = false,
                    isStereoReliable = false,
                    compatibilityWarning = "No stereo headphones detected. Connect wired or Bluetooth earbuds to hear separate Left/Right tracks.",
                )
            }
        }

        fun evaluateSpeakerRoute(): AudioRouteInfo = AudioRouteInfo(
            outputName = "Device Speaker",
            outputType = AudioOutputType.SPEAKER,
            isBluetoothConnected = false,
            isWiredConnected = false,
            isStereoReliable = false,
            compatibilityWarning = "Playing on device speaker — Left and Right audio will blend together. Connect stereo earbuds or wired headphones.",
        )

        fun evaluateScoOrMonoWarning(deviceName: String): AudioRouteInfo = AudioRouteInfo(
            outputName = deviceName,
            outputType = AudioOutputType.UNKNOWN,
            isBluetoothConnected = true,
            isWiredConnected = false,
            isStereoReliable = false,
            compatibilityWarning = "Bluetooth call/mono profile detected. Stereo L/R separation is not supported in mono mode.",
        )
    }
}
