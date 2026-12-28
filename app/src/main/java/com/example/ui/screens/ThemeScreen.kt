package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccentPalette
import com.example.model.AppearanceMode
import com.example.model.MediaViewStyle
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.auvoraString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeScreen(
    appearanceMode: AppearanceMode,
    mediaViewStyle: MediaViewStyle,
    accentPalette: AccentPalette,
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    onSelectViewStyle: (MediaViewStyle) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onSaveChanges: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.08f, alpha = 0.22f)
            .testTag("theme_screen"),
    ) {
        SonoraSubTopBar(
            title = auvoraString(R.string.theme_title),
            onBackClick = onBackClick,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                Text(
                    text = auvoraString(R.string.theme_appearance_mode),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = cs.onBackground,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeOptionCard(
                        icon = Icons.Filled.DarkMode,
                        label = auvoraString(R.string.theme_dark),
                        selected = appearanceMode == AppearanceMode.DARK,
                        testTag = "theme_mode_dark",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectAppearanceMode(AppearanceMode.DARK) },
                    )
                    ThemeOptionCard(
                        icon = Icons.Filled.LightMode,
                        label = auvoraString(R.string.theme_light),
                        selected = appearanceMode == AppearanceMode.LIGHT,
                        testTag = "theme_mode_light",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectAppearanceMode(AppearanceMode.LIGHT) },
                    )
                    ThemeOptionCard(
                        icon = Icons.Filled.SettingsSuggest,
                        label = auvoraString(R.string.theme_system),
                        selected = appearanceMode == AppearanceMode.SYSTEM,
                        testTag = "theme_mode_system",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectAppearanceMode(AppearanceMode.SYSTEM) },
                    )
                }
            }

            item {
                Text(
                    text = auvoraString(R.string.theme_view_style),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = cs.onBackground,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeOptionCard(
                        icon = Icons.Filled.ViewHeadline,
                        label = auvoraString(R.string.theme_small),
                        selected = mediaViewStyle == MediaViewStyle.SMALL,
                        testTag = "theme_view_small",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectViewStyle(MediaViewStyle.SMALL) },
                    )
                    ThemeOptionCard(
                        icon = Icons.AutoMirrored.Filled.ViewList,
                        label = auvoraString(R.string.theme_list),
                        selected = mediaViewStyle == MediaViewStyle.LIST,
                        testTag = "theme_view_list",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectViewStyle(MediaViewStyle.LIST) },
                    )
                    ThemeOptionCard(
                        icon = Icons.Filled.GridView,
                        label = auvoraString(R.string.theme_grid),
                        selected = mediaViewStyle == MediaViewStyle.GRID,
                        testTag = "theme_view_grid",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectViewStyle(MediaViewStyle.GRID) },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = auvoraString(R.string.theme_accent_color),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = cs.onBackground,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = accentPalette.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        maxItemsInEachRow = 5,
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = palette == accentPalette
                            val swatchColor = Color(palette.primaryHex)
                            val checkTint = if (palette == AccentPalette.LIME) Color(0xFF101806) else Color.White
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) cs.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .clickable { onSelectAccentPalette(palette) }
                                    .semantics { contentDescription = palette.label }
                                    .testTag("accent_swatch_${palette.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = auvoraString(R.string.theme_preview),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = cs.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Spacer(modifier = Modifier.height(8.dp))
                ThemeLivePreviewCard(mediaViewStyle = mediaViewStyle)
            }

            item {
                SonoraPrimaryPillButton(
                    text = auvoraString(R.string.theme_save_changes),
                    icon = Icons.Filled.Check,
                    onClick = onSaveChanges,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_save_button"),
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant,
        modifier = modifier
            .height(92.dp)
            .border(
                width = if (selected) 1.75.dp else 0.75.dp,
                color = if (selected) cs.primary else cs.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp),
            )
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(mediaViewStyle: MediaViewStyle) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        when (mediaViewStyle) {
            MediaViewStyle.GRID -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(2) { idx ->
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primary.copy(alpha = if (idx == 0) 0.25f else 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(cs.onSurface.copy(alpha = 0.7f)),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cs.onSurfaceVariant.copy(alpha = 0.45f)),
                            )
                        }
                    }
                }
            }
            MediaViewStyle.SMALL, MediaViewStyle.LIST -> {
                val thumbSize = if (mediaViewStyle == MediaViewStyle.SMALL) 34.dp else 46.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (mediaViewStyle == MediaViewStyle.SMALL) 8.dp else 12.dp),
                ) {
                    repeat(2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(thumbSize)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.primary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(thumbSize * 0.5f),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(if (mediaViewStyle == MediaViewStyle.SMALL) 9.dp else 11.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(cs.onSurface.copy(alpha = 0.75f)),
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.42f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cs.onSurfaceVariant.copy(alpha = 0.45f)),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary),
                            )
                        }
                    }
                }
            }
        }
    }
}
