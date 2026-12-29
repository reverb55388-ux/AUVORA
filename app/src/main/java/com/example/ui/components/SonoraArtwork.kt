package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.ArtworkFallbackType
import com.example.model.ArtworkRef

@DrawableRes
fun ArtworkFallbackType.toFallbackDrawableRes(): Int = when (this) {
    ArtworkFallbackType.MUSIC -> R.drawable.img_fallback_music
    ArtworkFallbackType.ALBUM -> R.drawable.img_fallback_album
    ArtworkFallbackType.ARTIST -> R.drawable.img_fallback_artist
    ArtworkFallbackType.VIDEO -> R.drawable.img_fallback_video
}

/**
 * Displays real embedded/MediaStore artwork when available, or automatically renders
 * the matching official AUVORA branded fallback image (music, album, artist, or video).
 * Uses Coil async decoding and caching so images load smoothly and survive restarts.
 */
@Composable
fun SonoraArtwork(
    artwork: ArtworkRef,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    showBorder: Boolean = true,
    fallbackTypeOverride: ArtworkFallbackType? = null,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val resolvedFallback = (fallbackTypeOverride ?: artwork.fallbackType).toFallbackDrawableRes()
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(cs.surfaceVariant)
        .then(
            if (showBorder) Modifier.border(0.75.dp, cs.outline.copy(alpha = 0.65f), shape)
            else Modifier
        )

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        when {
            artwork.artworkUriString != null -> {
                // Branded fallback layer underneath guarantees immediate display and graceful fallback if URI fails to load.
                AuvoraFallbackArtworkImage(
                    drawableRes = resolvedFallback,
                    contentDescription = if (contentDescription != null) null else null,
                    modifier = Modifier.fillMaxSize(),
                )
                val request = remember(context, artwork.artworkUriString) {
                    ImageRequest.Builder(context)
                        .data(artwork.artworkUriString)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            artwork.drawableRes != null -> {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(artwork.drawableRes)
                } else {
                    null
                }
                AsyncImage(
                    model = artwork.drawableRes,
                    contentDescription = contentDescription,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            else -> {
                AuvoraFallbackArtworkImage(
                    drawableRes = resolvedFallback,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun AuvoraFallbackArtworkImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}
