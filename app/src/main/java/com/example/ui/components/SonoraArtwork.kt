package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import kotlin.math.cos
import kotlin.math.sin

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

    Box(modifier = baseModifier) {
        if (artwork.artworkUriString != null) {
            ProceduralPurpleArtwork(
                preset = artwork.preset,
                accentColor = Color(artwork.accentHex),
                modifier = Modifier.fillMaxSize(),
            )
            AsyncImage(
                model = artwork.artworkUriString,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (artwork.drawableRes != null) {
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
        } else {
            ProceduralPurpleArtwork(
                preset = artwork.preset,
                accentColor = Color(artwork.accentHex),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ProceduralPurpleArtwork(
    preset: ArtworkPreset,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)

        // Deep obsidian backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.42f),
                    VioletDeep.copy(alpha = 0.25f),
                    ObsidianBlack,
                ),
                center = center,
                radius = maxOf(w, h) * 0.72f,
            )
        )

        when (preset) {
            ArtworkPreset.WAVE_FLOW, ArtworkPreset.AURORA_WAVE -> {
                for (i in 0..4) {
                    val offsetY = h * (0.30f + i * 0.1f)
                    val path = Path().apply {
                        moveTo(0f, offsetY)
                        cubicTo(
                            w * 0.3f, offsetY - h * 0.18f,
                            w * 0.7f, offsetY + h * 0.18f,
                            w, offsetY - h * 0.04f,
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            listOf(
                                VioletDeep.copy(alpha = 0.4f),
                                LavenderAccent.copy(alpha = 0.85f - i * 0.1f),
                                Color.White.copy(alpha = 0.7f),
                            )
                        ),
                        style = Stroke(width = w * (0.045f - i * 0.005f), cap = StrokeCap.Round),
                    )
                }
            }

            ArtworkPreset.CRYSTAL_PRISM -> {
                val top = Offset(w * 0.5f, h * 0.14f)
                val left = Offset(w * 0.22f, h * 0.54f)
                val right = Offset(w * 0.78f, h * 0.54f)
                val bottom = Offset(w * 0.5f, h * 0.88f)
                val upperFacet = Path().apply {
                    moveTo(top.x, top.y)
                    lineTo(right.x, right.y)
                    lineTo(center.x, h * 0.62f)
                    lineTo(left.x, left.y)
                    close()
                }
                val lowerFacet = Path().apply {
                    moveTo(left.x, left.y)
                    lineTo(center.x, h * 0.62f)
                    lineTo(right.x, right.y)
                    lineTo(bottom.x, bottom.y)
                    close()
                }
                drawPath(
                    upperFacet,
                    brush = Brush.linearGradient(
                        listOf(LavenderAccent.copy(alpha = 0.9f), VioletPrimary, VioletDeep)
                    ),
                )
                drawPath(
                    lowerFacet,
                    brush = Brush.linearGradient(
                        listOf(VioletDeep, ObsidianBlack.copy(alpha = 0.85f), VioletBright.copy(alpha = 0.6f))
                    ),
                )
                drawLine(Color.White.copy(alpha = 0.7f), top, Offset(center.x, h * 0.62f), strokeWidth = w * 0.02f)
            }

            ArtworkPreset.PODCAST_ORBIT, ArtworkPreset.DAWN_RINGS -> {
                for (i in 0..2) {
                    val inset = w * (0.14f + i * 0.09f)
                    drawOval(
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.85f), VioletBright, VioletDeep)
                        ),
                        topLeft = Offset(inset, h * (0.28f + i * 0.05f)),
                        size = Size(w - inset * 2f, h * (0.44f - i * 0.05f)),
                        style = Stroke(width = w * 0.045f),
                    )
                }
            }

            ArtworkPreset.NEON_LOTUS, ArtworkPreset.VELVET_PETALS -> {
                val petalCount = 8
                for (i in 0 until petalCount) {
                    val angle = (i * (360f / petalCount)) * (Math.PI / 180.0)
                    val tipX = center.x + (w * 0.34f) * cos(angle).toFloat()
                    val tipY = center.y + (h * 0.34f) * sin(angle).toFloat()
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.65f),
                                LavenderAccent.copy(alpha = 0.7f),
                                VioletDeep.copy(alpha = 0.2f),
                            ),
                            center = Offset(tipX, tipY),
                            radius = w * 0.22f,
                        ),
                        radius = w * 0.16f,
                        center = Offset(
                            center.x + (w * 0.18f) * cos(angle).toFloat(),
                            center.y + (h * 0.18f) * sin(angle).toFloat(),
                        ),
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.07f, center = center)
            }

            ArtworkPreset.GLASS_ORB -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.85f),
                            LavenderAccent,
                            VioletPrimary,
                            VioletDeep,
                            ObsidianBlack,
                        ),
                        center = Offset(w * 0.38f, h * 0.34f),
                        radius = w * 0.42f,
                    ),
                    radius = w * 0.31f,
                    center = center,
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.65f),
                    startAngle = 200f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.22f, h * 0.22f),
                    size = Size(w * 0.56f, h * 0.56f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round),
                )
            }

            ArtworkPreset.MIDNIGHT_SYNTH, ArtworkPreset.STUDIO_STAGE -> {
                val barCount = 7
                val barW = w / (barCount * 2f)
                val heights = listOf(0.32f, 0.54f, 0.78f, 0.62f, 0.86f, 0.48f, 0.34f)
                heights.forEachIndexed { idx, ratio ->
                    val x = w * 0.15f + idx * (barW * 1.65f)
                    val barH = h * ratio * 0.65f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.9f), VioletBright, VioletDeep)
                        ),
                        topLeft = Offset(x, center.y - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            else -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(LavenderAccent, VioletPrimary, ObsidianBlack)
                    ),
                    radius = w * 0.34f,
                    center = center,
                )
            }
        }
    }
}
