package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SourceLogoLibrary
import com.example.model.MediaSourceType
import com.example.model.VideoSourceAttribution

data class MediaSourceVisual(
    val accentColor: Color,
    val deepColor: Color,
    val iconTint: Color,
    val icon: ImageVector,
    @param:DrawableRes val brandLogoRes: Int? = null,
)

fun mediaSourceVisual(sourceType: MediaSourceType): MediaSourceVisual = when (sourceType) {
    MediaSourceType.VIDMATE -> MediaSourceVisual(
        accentColor = Color(0xFFFF4B3E),
        deepColor = Color(0xFFB91C1C),
        iconTint = Color.White,
        icon = Icons.Filled.Download,
        brandLogoRes = R.drawable.ic_brand_vidmate,
    )
    MediaSourceType.SNAPTUBE -> MediaSourceVisual(
        accentColor = Color(0xFFFFC107),
        deepColor = Color(0xFFFF6D00),
        iconTint = Color(0xFF18181B),
        icon = Icons.Filled.Download,
        brandLogoRes = R.drawable.ic_brand_snaptube,
    )
    MediaSourceType.TUBEMATE -> MediaSourceVisual(
        accentColor = Color(0xFF22C55E),
        deepColor = Color(0xFF15803D),
        iconTint = Color.White,
        icon = Icons.Filled.Download,
        brandLogoRes = R.drawable.ic_brand_tubemate,
    )
    MediaSourceType.ONE_DM -> MediaSourceVisual(
        accentColor = Color(0xFF00B0FF),
        deepColor = Color(0xFF1D4ED8),
        iconTint = Color.White,
        icon = Icons.Filled.Bolt,
        brandLogoRes = R.drawable.ic_brand_1dm,
    )
    MediaSourceType.ADM -> MediaSourceVisual(
        accentColor = Color(0xFF22D3EE),
        deepColor = Color(0xFF0284C7),
        iconTint = Color.White,
        icon = Icons.Filled.Download,
        brandLogoRes = R.drawable.ic_brand_adm,
    )
    MediaSourceType.WHATSAPP -> MediaSourceVisual(
        accentColor = Color(0xFF25D366),
        deepColor = Color(0xFF15803D),
        iconTint = Color.White,
        icon = Icons.Filled.ChatBubble,
        brandLogoRes = R.drawable.ic_brand_whatsapp,
    )
    MediaSourceType.TELEGRAM -> MediaSourceVisual(
        accentColor = Color(0xFF26A5E4),
        deepColor = Color(0xFF0369A1),
        iconTint = Color.White,
        icon = Icons.AutoMirrored.Rounded.Send,
        brandLogoRes = R.drawable.ic_brand_telegram,
    )
    MediaSourceType.IMO -> MediaSourceVisual(
        accentColor = Color(0xFF0084FF),
        deepColor = Color(0xFF1D4ED8),
        iconTint = Color.White,
        icon = Icons.Filled.Videocam,
        brandLogoRes = R.drawable.ic_brand_imo,
    )
    MediaSourceType.SNAPCHAT -> MediaSourceVisual(
        accentColor = Color(0xFFFFFC00),
        deepColor = Color(0xFFEAB308),
        iconTint = Color(0xFF18181B),
        icon = Icons.Filled.PhotoCamera,
        brandLogoRes = R.drawable.ic_brand_snapchat,
    )
    MediaSourceType.MESSENGER -> MediaSourceVisual(
        accentColor = Color(0xFF0099FF),
        deepColor = Color(0xFF8B5CF6),
        iconTint = Color.White,
        icon = Icons.Filled.Bolt,
        brandLogoRes = R.drawable.ic_brand_messenger,
    )
    MediaSourceType.YOUTUBE -> MediaSourceVisual(
        accentColor = Color(0xFFFF0033),
        deepColor = Color(0xFFB91C1C),
        iconTint = Color.White,
        icon = Icons.Filled.OndemandVideo,
        brandLogoRes = R.drawable.ic_brand_youtube,
    )
    MediaSourceType.FACEBOOK -> MediaSourceVisual(
        accentColor = Color(0xFF1877F2),
        deepColor = Color(0xFF1E40AF),
        iconTint = Color.White,
        icon = Icons.Filled.Public,
        brandLogoRes = R.drawable.ic_brand_facebook,
    )
    MediaSourceType.INSTAGRAM -> MediaSourceVisual(
        accentColor = Color(0xFFE1306C),
        deepColor = Color(0xFF833AB4),
        iconTint = Color.White,
        icon = Icons.Filled.PhotoCamera,
        brandLogoRes = R.drawable.ic_brand_instagram,
    )
    MediaSourceType.TIKTOK -> MediaSourceVisual(
        accentColor = Color(0xFFFE2C55),
        deepColor = Color(0xFF18181B),
        iconTint = Color.White,
        icon = Icons.Filled.MusicNote,
        brandLogoRes = R.drawable.ic_brand_tiktok,
    )
    MediaSourceType.TWITTER_X -> MediaSourceVisual(
        accentColor = Color(0xFF71717A),
        deepColor = Color(0xFF09090B),
        iconTint = Color.White,
        icon = Icons.Filled.Public,
        brandLogoRes = R.drawable.ic_brand_twitter_x,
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
    sourceAttribution: VideoSourceAttribution? = null,
) {
    val resolvedType = sourceAttribution?.matchedLogoId
        ?.let { SourceLogoLibrary.findByLogoId(it)?.sourceType }
        ?: sourceType
    val visual = mediaSourceVisual(resolvedType)
    val logoRes = visual.brandLogoRes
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
        if (logoRes != null) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = resolvedType.videoBadgeLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = if (resolvedType == MediaSourceType.OTHER) Icons.AutoMirrored.Filled.HelpOutline else visual.icon,
                contentDescription = resolvedType.videoBadgeLabel,
                tint = visual.iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun MediaSourcePill(
    sourceType: MediaSourceType,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    sourceAttribution: VideoSourceAttribution? = null,
) {
    val matchedEntry = sourceAttribution?.matchedLogoId?.let { SourceLogoLibrary.findByLogoId(it) }
    val displaySource = matchedEntry?.sourceType ?: sourceType
    val visual = mediaSourceVisual(displaySource)
    val logoRes = visual.brandLogoRes
    val cs = MaterialTheme.colorScheme
    val labelText = when {
        sourceAttribution != null &&
            sourceAttribution.sourceWebsite != null &&
            sourceAttribution.downloadedByApp != null &&
            sourceAttribution.sourceWebsite != sourceAttribution.downloadedByApp -> {
            "${sourceAttribution.sourceWebsite.shortLabel} • via ${sourceAttribution.downloadedByApp.shortLabel}"
        }
        else -> displaySource.videoBadgeLabel
    }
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
        if (logoRes != null) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (compact) 13.dp else 14.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = if (displaySource == MediaSourceType.OTHER) Icons.AutoMirrored.Filled.HelpOutline else visual.icon,
                contentDescription = null,
                tint = if (displaySource == MediaSourceType.SNAPCHAT) Color(0xFFFACC15) else visual.accentColor,
                modifier = Modifier.size(if (compact) 11.dp else 12.dp),
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = labelText,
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
    val logoRes = visual.brandLogoRes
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
                    when {
                        logoRes != null -> Color.Transparent
                        sourceType == MediaSourceType.SNAPCHAT -> Color.White.copy(alpha = 0.92f)
                        else -> Color.Black.copy(alpha = 0.28f)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (logoRes != null) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = sourceType.folderLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                Icon(
                    imageVector = if (sourceType == MediaSourceType.OTHER) Icons.AutoMirrored.Filled.HelpOutline else visual.icon,
                    contentDescription = sourceType.folderLabel,
                    tint = visual.iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
