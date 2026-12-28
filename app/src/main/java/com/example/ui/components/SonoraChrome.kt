package com.example.ui.components

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.theme.AuvoraIsDark
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.auvoraString

enum class MainNavTab(
    val route: String,
    val label: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("home", "Home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    VIDEO("video", "Video", R.string.nav_video, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_video"),
    MUSIC("music", "Music", R.string.nav_music, Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_music"),
    LIBRARY("library", "Library", R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    PROFILE("profile", "Profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
}

data class SonoraMoreMenuCallbacks(
    val onTheme: () -> Unit = {},
    val onHiddenFiles: () -> Unit = {},
    val onLanguage: () -> Unit = {},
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
): Modifier {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val effectiveAlpha = if (AuvoraIsDark) alpha else alpha * 0.35f
    return if (!enabled) this else drawBehind {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = effectiveAlpha),
                    primaryContainer.copy(alpha = effectiveAlpha * 0.45f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * centerFractionY),
                radius = size.width * 0.92f,
            )
        )
    }
}

@Composable
fun AuvoraLogoMark(
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val bright = MaterialTheme.colorScheme.secondary
    val soft = MaterialTheme.colorScheme.onPrimaryContainer
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.24f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF21133B), ObsidianBlack),
            ),
            cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(bright, primary.copy(alpha = 0.65f)),
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = (w * 0.045f).coerceAtLeast(1.4f)),
        )

        val aPath = Path().apply {
            moveTo(w * 0.24f, h * 0.72f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.76f, h * 0.72f)
        }
        drawPath(
            path = aPath,
            brush = Brush.linearGradient(listOf(bright, primary)),
            style = Stroke(
                width = (w * 0.11f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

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

        val barHeights = floatArrayOf(0.08f, 0.14f, 0.10f)
        val barWidth = w * 0.06f
        val startX = w * 0.37f
        val gap = w * 0.10f
        barHeights.forEachIndexed { idx, bh ->
            val bx = startX + idx * gap
            val barH = h * bh
            drawRoundRect(
                color = soft,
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
    val cs = MaterialTheme.colorScheme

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
                                color = cs.onBackground,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("AUV")
                        }
                        withStyle(
                            SpanStyle(
                                color = cs.secondary,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("O")
                        }
                        withStyle(
                            SpanStyle(
                                color = cs.onBackground,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                        ) {
                            append("RA")
                        }
                    },
                    style = MaterialTheme.typography.titleLarge.copy(color = cs.onBackground),
                    maxLines = 1,
                )
                Text(
                    text = auvoraString(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = cs.onSurfaceVariant,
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
                    tint = cs.onBackground,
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
                        tint = cs.onBackground,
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
                            .background(cs.primary)
                            .border(1.5.dp, cs.background, CircleShape)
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
                            tint = cs.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false },
                        containerColor = cs.surfaceVariant,
                        modifier = Modifier
                            .widthIn(min = 256.dp, max = 300.dp)
                            .border(0.75.dp, cs.outline.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                            .testTag("topbar_more_menu"),
                    ) {
                        Text(
                            text = auvoraString(R.string.more_options_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = cs.onSurface,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        FeaturedMoreMenuRow(
                            icon = Icons.Filled.Palette,
                            title = auvoraString(R.string.menu_theme),
                            subtitle = auvoraString(R.string.menu_theme_desc),
                            testTag = "menu_theme",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onTheme()
                            },
                        )
                        FeaturedMoreMenuRow(
                            icon = Icons.Filled.VisibilityOff,
                            title = auvoraString(R.string.menu_hidden_files),
                            subtitle = auvoraString(R.string.menu_hidden_files_desc),
                            testTag = "menu_hidden_files",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onHiddenFiles()
                            },
                        )
                        FeaturedMoreMenuRow(
                            icon = Icons.Filled.Language,
                            title = auvoraString(R.string.menu_language),
                            subtitle = auvoraString(R.string.menu_language_desc),
                            testTag = "menu_language",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onLanguage()
                            },
                        )
                        HorizontalDivider(
                            color = cs.outline.copy(alpha = 0.45f),
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp),
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Refresh,
                            label = auvoraString(R.string.menu_scan_refresh),
                            testTag = "menu_scan_refresh",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onScanRefresh()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            label = auvoraString(R.string.menu_sort_arrange),
                            testTag = "menu_sort_arrange",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSortAndArrange()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.FilterList,
                            label = auvoraString(R.string.menu_filter_media),
                            testTag = "menu_filter_media",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onFilterMedia()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.CheckBox,
                            label = auvoraString(R.string.menu_select_multiple),
                            testTag = "menu_select_multiple",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSelectMultiple()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.History,
                            label = auvoraString(R.string.menu_recently_played),
                            testTag = "menu_recently_played",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onRecentlyPlayed()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Favorite,
                            label = auvoraString(R.string.menu_favorites),
                            testTag = "menu_favorites",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onFavorites()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Settings,
                            label = auvoraString(R.string.menu_settings),
                            testTag = "menu_settings",
                            onClick = {
                                moreMenuExpanded = false
                                moreMenuCallbacks.onSettings()
                            },
                        )
                        MoreMenuRow(
                            icon = Icons.Filled.Info,
                            label = auvoraString(R.string.menu_about),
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
private fun FeaturedMoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = {
            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = cs.onSurfaceVariant,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.secondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.secondary,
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
    val cs = MaterialTheme.colorScheme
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
                tint = cs.onBackground,
                modifier = Modifier.size(28.dp),
            )
        }
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground),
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
                    tint = if (isFavorite) cs.secondary else cs.onBackground,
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
                    tint = cs.onBackground,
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
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLow.copy(alpha = 0.97f),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = cs.outline.copy(alpha = 0.5f),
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
                val label = auvoraString(tab.labelRes)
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
                        contentDescription = label,
                        tint = if (selected) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) cs.primary else cs.onSurfaceVariant,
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
    val cs = MaterialTheme.colorScheme
    val progress = if (track.durationSeconds > 0) {
        (positionSeconds.toFloat() / track.durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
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
                            style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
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
                            .background(cs.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = cs.onPrimary,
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
                        tint = cs.onSurface,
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
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = cs.primary,
                trackColor = cs.outlineVariant,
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) cs.primary else cs.secondaryContainer,
        modifier = modifier
            .height(38.dp)
            .border(
                width = 0.75.dp,
                color = if (selected) cs.secondary.copy(alpha = 0.55f) else cs.outline,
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
                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(cs.primary, cs.secondary)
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
                    tint = cs.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(color = cs.onPrimary),
            )
        }
    }
}

@Composable
fun SonoraStatusToast(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = cs.surfaceContainerHighest.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .border(0.75.dp, cs.primary.copy(alpha = 0.6f), RoundedCornerShape(50)),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurface),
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
    val cs = MaterialTheme.colorScheme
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
                .background(cs.secondaryContainer)
                .border(1.dp, cs.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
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
