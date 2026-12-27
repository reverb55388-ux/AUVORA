package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(550),
        label = "splashAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.88f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "splashScale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "eqPulse")
    val barMultipliers = List(5) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480 + index * 90, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar$index",
        )
    }

    LaunchedEffect(Unit) {
        visible = true
        delay(1450L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = true, centerFractionY = 0.45f, alpha = 0.42f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alpha)
                .scale(scale)
                .padding(32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(114.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .border(1.4.dp, VioletBright.copy(alpha = 0.72f), RoundedCornerShape(30.dp)),
            ) {
                SonoraArtwork(
                    artwork = ArtworkRef(R.drawable.img_auvora_logo, ArtworkPreset.VELVET_PETALS),
                    contentDescription = "AUVORA Logo",
                    cornerRadius = 30.dp,
                    showBorder = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                        )
                    ) {
                        append("AUV")
                    }
                    withStyle(
                        SpanStyle(
                            color = VioletBright,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                        )
                    ) {
                        append("O")
                    }
                    withStyle(
                        SpanStyle(
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                        )
                    ) {
                        append("RA")
                    }
                },
                style = MaterialTheme.typography.displayLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your Sound. Your Screen.",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = LavenderAccent,
                    letterSpacing = 0.8.sp,
                ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MUSIC • VIDEOS • PODCASTS • LIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextSecondary,
                    letterSpacing = 2.sp,
                ),
            )
            Spacer(modifier = Modifier.height(34.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(28.dp),
            ) {
                barMultipliers.forEach { state ->
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((26 * state.value).dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(listOf(LavenderAccent, VioletPrimary))
                            )
                    )
                }
            }
        }
    }
}
