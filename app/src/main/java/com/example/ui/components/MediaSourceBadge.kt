package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MediaSourceType

data class MediaSourceVisual(
    val accentColor: Color,
    val deepColor: Color,
    val iconTint: Color,
    val icon: ImageVector,
)

fun mediaSourceVisual(sourceType: MediaSourceType): MediaSourceVisual = when (sourceType) {
    MediaSourceType.WHATSAPP -> MediaSourceVisual(
        accentColor = Color(0xFF22C55E),
        deepColor = Color(0xFF15803D),
        iconTint = Color.White,
        icon = Icons.Filled.ChatBubble,
    )
    MediaSourceType.TELEGRAM -> MediaSourceVisual(
        accentColor = Color(0xFF0EA5E9),
        deepColor = Color(0xFF0369A1),
        iconTint = Color.White,
        icon = Icons.AutoMirrored.Rounded.Send,
    )
    MediaSourceType.IMO -> MediaSourceVisual(
        accentColor = Color(0xFF3B82F6),
        deepColor = Color(0xFF1D4ED8),
        iconTint = Color.White,
        icon = Icons.Filled.Videocam,
    )
    MediaSourceType.SNAPCHAT -> MediaSourceVisual(
        accentColor = Color(0xFFFACC15),
        deepColor = Color(0xFFEAB308),
        iconTint = Color(0xFF18181B),
        icon = Icons.Filled.PhotoCamera,
    )
    MediaSourceType.MESSENGER -> MediaSourceVisual(
        accentColor = Color(0xFF6366F1),
        deepColor = Color(0xFF4338CA),
        iconTint = Color.White,
        icon = Icons.Filled.Bolt,
    )
    MediaSourceType.INSTAGRAM -> MediaSourceVisual(
        accentColor = Color(0xFFEC4899),
        deepColor = Color(0xFFBE185D),
        iconTint = Color.White,
        icon = Icons.Filled.PhotoCamera,
    )
    MediaSourceType.TIKTOK -> MediaSourceVisual(
        accentColor = Color(0xFFF43F5E),
        deepColor = Color(0xFF9F1239),
        iconTint = Color.White,
        icon = Icons.Filled.MusicNote,
    )
    MediaSourceType.SCREEN_RECORDING -> MediaSourceVisual(
        accentColor = Color(0xFFF97316),
        deepColor = Color(0xFFC2410C),
        iconTint = Color.White,
        icon = Icons.Filled.Videocam,
    )
    MediaSourceType.CAMERA -> MediaSourceVisual(
        accentColor = Color(0xFF10B981),
        deepColor = Color(0xFF047857),
        iconTint = Color.White,
        icon = Icons.Filled.CameraAlt,
    )
    MediaSourceType.DOWNLOAD -> MediaSourceVisual(
        accentColor = Color(0xFF14B8A6),
        deepColor = Color(0xFF0F766E),
        iconTint = Color.White,
        icon = Icons.Filled.Download,
    )
    MediaSourceType.MOVIES -> MediaSourceVisual(
        accentColor = Color(0xFF8B5CF6),
        deepColor = Color(0xFF6D28D9),
        iconTint = Color.White,
        icon = Icons.Filled.Movie,
    )
    MediaSourceType.INTERNAL_STORAGE -> MediaSourceVisual(
        accentColor = Color(0xFF06B6D4),
        deepColor = Color(0xFF0E7490),
        iconTint = Color.White,
        icon = Icons.Filled.PhoneAndroid,
    )
    MediaSourceType.OTHER -> MediaSourceVisual(
        accentColor = Color(0xFF94A3B8),
        deepColor = Color(0xFF475569),
        iconTint = Color.White,
        icon = Icons.Filled.Folder,
    )
}

@Composable
fun MediaSourceIconDot(
    sourceType: MediaSourceType,
    modifier: Modifier = Modifier,
    containerSize: Dp = 22.dp,
    iconSize: Dp = 13.dp,
) {
    val visual = mediaSourceVisual(sourceType)
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(visual.accentColor, visual.deepColor),
                )
            )
            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (sourceType == MediaSourceType.OTHER) Icons.Filled.MoreHoriz else visual.icon,
            contentDescription = sourceType.videoBadgeLabel,
            tint = visual.iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun MediaSourcePill(
    sourceType: MediaSourceType,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val visual = mediaSourceVisual(sourceType)
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(visual.accentColor.copy(alpha = 0.16f))
            .border(0.75.dp, visual.accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(
            imageVector = if (sourceType == MediaSourceType.OTHER) Icons.Filled.MoreHoriz else visual.icon,
            contentDescription = null,
            tint = if (sourceType == MediaSourceType.SNAPCHAT) Color(0xFFFACC15) else visual.accentColor,
            modifier = Modifier.size(if (compact) 11.dp else 12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = sourceType.videoBadgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MediaSourceFolderArt(
    sourceType: MediaSourceType,
    modifier: Modifier = Modifier,
) {
    val visual = mediaSourceVisual(sourceType)
    Box(
        modifier = modifier.size(width = 76.dp, height = 62.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tabWidth = w * 0.44f
            val tabHeight = h * 0.22f
            val corner = w * 0.12f

            // Folder back tab
            val backPath = Path().apply {
                moveTo(0f, corner)
                quadraticTo(0f, 0f, corner, 0f)
                lineTo(tabWidth - corner * 0.4f, 0f)
                lineTo(tabWidth + w * 0.08f, tabHeight)
                lineTo(w - corner, tabHeight)
                quadraticTo(w, tabHeight, w, tabHeight + corner)
                lineTo(w, h - corner)
                quadraticTo(w, h, w - corner, h)
                lineTo(corner, h)
                quadraticTo(0f, h, 0f, h - corner)
                close()
            }
            drawPath(
                path = backPath,
                brush = Brush.verticalGradient(
                    colors = listOf(visual.deepColor, visual.accentColor.copy(alpha = 0.85f)),
                ),
            )

            // Folder front body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(visual.accentColor, visual.deepColor),
                ),
                topLeft = Offset(0f, h * 0.18f),
                size = Size(w, h * 0.82f),
                cornerRadius = CornerRadius(corner, corner),
            )

            // Top specular highlight line
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(w * 0.08f, h * 0.22f),
                end = Offset(w * 0.92f, h * 0.22f),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )

            // Subtle outline
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(0.5f, h * 0.18f),
                size = Size(w - 1f, h * 0.82f - 0.5f),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 1.5f),
            )
        }

        // Centered emblem badge matching source identity
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    if (sourceType == MediaSourceType.SNAPCHAT) {
                        Color.White.copy(alpha = 0.92f)
                    } else {
                        Color.Black.copy(alpha = 0.28f)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (sourceType == MediaSourceType.OTHER) Icons.Filled.MoreHoriz else visual.icon,
                contentDescription = sourceType.folderLabel,
                tint = visual.iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
