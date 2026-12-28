package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.example.model.AudioPermissionStatus
import com.example.model.VideoPermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class MediaPermissionState(
    val audioStatus: AudioPermissionStatus = AudioPermissionStatus.UNKNOWN,
    val videoStatus: VideoPermissionStatus = VideoPermissionStatus.UNKNOWN,
) {
    val isAudioGranted: Boolean get() = audioStatus == AudioPermissionStatus.GRANTED
    val isVideoFullGranted: Boolean get() = videoStatus == VideoPermissionStatus.GRANTED
    val isVideoPartial: Boolean get() = videoStatus == VideoPermissionStatus.PARTIAL
    val hasVideoAccess: Boolean get() = isVideoFullGranted || isVideoPartial
    val hasAnyAccess: Boolean get() = isAudioGranted || hasVideoAccess
    val hasAllFullAccess: Boolean get() = isAudioGranted && isVideoFullGranted
    val isAllDenied: Boolean
        get() = audioStatus == AudioPermissionStatus.DENIED && videoStatus == VideoPermissionStatus.DENIED
}

object MediaPermissions {

    private val _state = MutableStateFlow(MediaPermissionState())
    val state: StateFlow<MediaPermissionState> = _state.asStateFlow()

    fun refresh(context: Context): MediaPermissionState {
        val next = MediaPermissionState(
            audioStatus = evaluateAudioStatus(context),
            videoStatus = evaluateVideoStatus(context),
        )
        _state.value = next
        return next
    }

    fun requiredAudioPermissions(includeNotifications: Boolean = false): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            if (includeNotifications) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }.toTypedArray()

    fun requiredVideoPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
    }

    fun allLaunchPermissions(): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.READ_MEDIA_VIDEO)
            add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.READ_MEDIA_VIDEO)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }.distinct().toTypedArray()

    fun evaluateAudioStatus(context: Context): AudioPermissionStatus {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
            AudioPermissionStatus.GRANTED
        } else {
            AudioPermissionStatus.DENIED
        }
    }

    fun evaluateVideoStatus(context: Context): VideoPermissionStatus = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val fullGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED
            val partialGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
            when {
                fullGranted -> VideoPermissionStatus.GRANTED
                partialGranted -> VideoPermissionStatus.PARTIAL
                else -> VideoPermissionStatus.DENIED
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VIDEO,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                VideoPermissionStatus.GRANTED
            } else {
                VideoPermissionStatus.DENIED
            }
        }
        else -> {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                VideoPermissionStatus.GRANTED
            } else {
                VideoPermissionStatus.DENIED
            }
        }
    }

    fun hasAnyMediaAccess(context: Context): Boolean {
        val current = refresh(context)
        return current.hasAnyAccess
    }

    fun openAppPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
