package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MediaKind
import com.example.model.Track
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary

enum class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    VIDEO("video", "Video", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_video"),
    MUSIC("music", "Music", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_music"),
    LIBRARY("library", "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
}

data class SonoraMoreMenuCallbacks(
    val onScanRefresh: () -> Unit = {},
    val onSortAndArrange: () -> Unit = {},
    val onFilterMedia: () -> Unit = {},
    val onSelectMultiple: () -> Unit = {},
    val onRecentlyPlayed: () -> Unit = {},
    val onFavorites: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onAbout: () -> Unit = {},
)

@Composable
fun Modifier.sonoraRadialGlow(
    enabled: Boolean = true,
    centerFractionY: Float = 0.25f,
    alpha: Float = 0.34f,
): Modifier = if (!enabled) this else drawBehind {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                VioletPrimary.copy(alpha = alpha),
                VioletDeep.copy(alpha = alpha * 0.45f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * centerFractionY),
            radius = size.width * 0.92f,
        )
    )
}

@Composable
fun AuvoraLogoMark(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.24f

        // Dark purple/black gradient rounded square container
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF21133B), ObsidianBlack),
            ),
            cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(VioletBright, VioletPrimary.copy(alpha = 0.65f)),
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = (w * 0.045f).coerceAtLeast(1.4f)),
        )

        // Stylized letter A ribbon
        val aPath = Path().apply {
            moveTo(w * 0.24f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.76f, h * 0.72f)
        }
        drawPath(
            path = aPath,
            brush = Brush.linearGradient(listOf(VioletBright, VioletPrimary)),
            style = Stroke(
                width = (w * 0.11f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // Integrated Play triangle inside A
        val playPath = Path().apply {
            moveTo(w * 0.44f, h * 0.43f)
            lineTo(w * 0.61f, h * 0.53f)
            lineTo(w * 0.44f, h * 0.63f)
            close()
        }
        drawPath(
            path = playPath,
            color = TextPrimary,
        )

        // Equalizer bars underneath A
        val barHeights = floatArrayOf(0.08f, 0.14f, 0.10f)
        val barWidth = w * 0.06f
        val startX = w * 0.37f
        val gap = w * 0.10f
        barHeights.forEachIndexed { idx, bh ->
            val bx = startX + idx * gap
            val barH = h * bh
            drawRoundRect(
                color = LavenderAccent,
                topLeft = Offset(bx, h * 0.85f - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun SonoraBrandTopBar(
    unreadNotifications: Int,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
    moreMenuCallbacks: SonoraMoreMenuCallbacks? = null,
) {
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("auvora_brand_logo"),
        ) {
            AuvoraLogoMark(modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = TextPrimary,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("AUV")
                        }
                        withStyle(
                            SpanStyle(
                                color = VioletBright,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("O")
                        }
                        withStyle(
                            SpanStyle(
                                color = TextPrimary,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("RA")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
                Text(
                    text = "Your Sound. Your Screen.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = TextSecondary,
                        letterSpacing = 0.4.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.testTag("topbar_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("topbar_notifications_button"),
                ) {
                    Icon(
                        imageVector = if (unreadNotifications > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(VioletBright)
                            .border(1.5.dp, ObsidianBlack, CircleShape)
                    )
                }
            }
            if (moreMenuCallbacks != null) {
                Box {
                    IconButton(
                        onClick = { moreMenuExpanded = true },
                        modifier = Modifier.testTag("topbar_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false },
                        containerColor = SurfaceCard,
                        modifier = Modifier
                            .border(0.75.dp, GlassStroke.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                            .testTag("topbar_more_menu"),
                    ) {
                        MoreMenuRow(
                            icon = Icons.Filled.Refresh,
                            label = "Scan / Refresh Library",
                            testTag = "menu_scan_refresh",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onScanRefresh()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            label = "Sort & Arrange",
                            testTag = "menu_sort_arrange",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSortAndArrange()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.FilterList,
                            label = "Filter Media",
                            testTag = "menu_filter_media",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onFilterMedia()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.CheckBox,
                            label = "Select Multiple",
                            testTag = "menu_select_multiple",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSelectMultiple()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.History,
                            label = "Recently Played",
                            testTag = "menu_recently_played",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onRecentlyPlayed()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Favorite,
                            label = "Favorites",
                            testTag = "menu_favorites",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onFavorites()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Settings,
                            label = "Settings",
                            testTag = "menu_settings",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSettings()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Info,
                            label = "About AUVORA",
                            testTag = "menu_about",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onAbout()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
fun SonoraSubTopBar(
    title: String = "",
    onBackClick: () -> Unit,
    isFavorite: Boolean? = null,
    onFavoriteClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("sub_topbar_back"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_back),
                tint = TextPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (isFavorite != null && onFavoriteClick != null) {
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.testTag("sub_topbar_favorite"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) VioletBright else TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (onMoreClick != null) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("sub_topbar_more"),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun SonoraBottomNavBar(
    currentRoute: String?,
    onNavigate: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CharcoalBase.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = GlassStroke.copy(alpha = 0.5f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainNavTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(tab) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) VioletBright else TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) VioletBright else TextSecondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SonoraMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isFavorite: Boolean,
    positionSeconds: Int,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onNext: () -> Unit,
    onDismissMiniPlayer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val progress = if (track.durationSeconds > 0) {
        (positionSeconds.toFloat() / track.durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SonoraArtwork(
                    artwork = track.artwork,
                    contentDescription = track.title,
                    cornerRadius = 11.dp,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (track.kind == MediaKind.LIVE_STREAM) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(LiveCrimson)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                    ),
                                )
                            }
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(VioletPrimary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                // Close X belongs ONLY on the bottom Mini Player Bar; hides bar without stopping playback.
                IconButton(
                    onClick = onDismissMiniPlayer,
                    modifier = Modifier.testTag("mini_player_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_mini_player),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = VioletBright,
                trackColor = SurfacePill,
            )
        }
    }
}

@Composable
fun SonoraFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) VioletPrimary else SurfaceElevated,
        modifier = modifier
            .height(38.dp)
            .border(
                width = 0.75.dp,
                color = if (selected) LavenderAccent.copy(alpha = 0.55f) else GlassStroke,
                shape = RoundedCornerShape(50),
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) TextPrimary else TextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
fun SonoraPrimaryPillButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(VioletPrimary, VioletBright)
                )
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
            )
        }
    }
}

@Composable
fun SonoraStatusToast(
    message: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = SurfaceElevated.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .border(0.75.dp, VioletBright.copy(alpha = 0.6f), RoundedCornerShape(50)),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun SonoraEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
                .border(1.dp, GlassStroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            SonoraPrimaryPillButton(
                text = actionLabel,
                onClick = onActionClick,
                modifier = actionModifier,
            )
        }
    }
}
