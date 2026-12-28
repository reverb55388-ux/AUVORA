package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AudioPermissionStatus
import com.example.model.VideoPermissionStatus
import com.example.ui.components.AuvoraLogoMark
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.util.MediaPermissions

/**
 * First-launch rationale screen explaining why AUVORA needs official Android
 * audio and video media permissions before triggering the real system dialog.
 * No fake Allow/Deny permission dialogs are shown.
 */
@Composable
fun PermissionOnboardingScreen(
    onPermissionsResolved: (AudioPermissionStatus, VideoPermissionStatus) -> Unit,
    onContinueWithoutPermission: () -> Unit,
) {
    val context = LocalContext.current
    val systemPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onPermissionsResolved(
            MediaPermissions.evaluateAudioStatus(context),
            MediaPermissions.evaluateVideoStatus(context),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = true, centerFractionY = 0.24f, alpha = 0.36f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("permission_onboarding_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AuvoraLogoMark(modifier = Modifier.size(72.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Access Your Device Media",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "AUVORA plays only the real audio and video files stored on your phone. Grant media access in the official Android permission prompt to load your library automatically.",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(26.dp))

            PermissionReasonCard(
                icon = Icons.Filled.MusicNote,
                title = "Audio & Music Access",
                description = "Discovers songs, albums, artists, and audio metadata from your device storage using Android MediaStore.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            PermissionReasonCard(
                icon = Icons.Filled.VideoLibrary,
                title = "Video Access",
                description = "Discovers your local videos, folders, resolutions, and thumbnails for offline playback.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            PermissionReasonCard(
                icon = Icons.Filled.Lock,
                title = "Strictly Offline & Private",
                description = "AUVORA never uploads, moves, modifies, or deletes your original media files. No demo or sample files are included.",
            )

            Spacer(modifier = Modifier.height(30.dp))

            SonoraPrimaryPillButton(
                text = "Continue to Android Permissions",
                onClick = {
                    systemPermissionLauncher.launch(MediaPermissions.allLaunchPermissions())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_system_permissions_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = onContinueWithoutPermission,
                modifier = Modifier.testTag("skip_permissions_button"),
            ) {
                Text(
                    text = "Not Now",
                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary),
                )
            }
        }
    }
}

@Composable
private fun PermissionReasonCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VioletPrimary.copy(alpha = 0.22f))
                    .border(0.75.dp, VioletBright.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LavenderAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(3.dp))
                Text(description, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
            }
        }
    }
}
