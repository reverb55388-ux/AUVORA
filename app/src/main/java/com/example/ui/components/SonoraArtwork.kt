package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ArtworkRef
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.VioletDeep

/**
 * Displays real embedded/MediaStore artwork when available, or a clean neutral
 * music-note icon surface when a local audio file has no embedded cover art.
 * Never renders decorative fake album covers.
 */
@Composable
fun SonoraArtwork(
    artwork: ArtworkRef,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    showBorder: Boolean = true,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(SurfaceCard)
        .then(
            if (showBorder) Modifier.border(0.75.dp, GlassStroke.copy(alpha = 0.65f), shape)
            else Modifier
        )

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        when {
            artwork.artworkUriString != null -> {
                NeutralAudioIconPlaceholder(modifier = Modifier.fillMaxSize())
                AsyncImage(
                    model = artwork.artworkUriString,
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
                NeutralAudioIconPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun NeutralAudioIconPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(VioletDeep.copy(alpha = 0.36f), SurfaceCard, ObsidianBlack)
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = LavenderAccent.copy(alpha = 0.72f),
            modifier = Modifier.size(26.dp),
        )
    }
}
