package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppLanguage
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.auvoraString

@Composable
fun LanguageScreen(
    selectedLanguageTag: String,
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim()
        val sorted = AppLanguage.ALL.sortedBy { it.englishName.lowercase() }
        if (q.isEmpty()) sorted else sorted.filter {
            it.englishName.contains(q, ignoreCase = true) ||
                it.nativeName.contains(q, ignoreCase = true) ||
                it.tag.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.08f, alpha = 0.2f)
            .testTag("language_screen"),
    ) {
        SonoraSubTopBar(
            title = auvoraString(R.string.language_title),
            onBackClick = onBackClick,
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(auvoraString(R.string.language_search_hint), maxLines = 1) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceVariant,
                unfocusedContainerColor = cs.surfaceVariant,
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outline.copy(alpha = 0.5f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("language_search_input"),
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.primary.copy(alpha = 0.09f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .border(0.75.dp, cs.primary.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = auvoraString(R.string.language_note),
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredLanguages, key = { it.tag }) { lang ->
                val selected = lang.tag.equals(selectedLanguageTag, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (selected) 1.5.dp else 0.6.dp,
                            color = if (selected) cs.primary else cs.outline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectLanguage(lang) }
                        .testTag("language_option_${lang.tag}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.primary.copy(alpha = if (selected) 0.24f else 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = cs.onSurface,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (lang.isRtl) {
                                    Text(
                                        text = "RTL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = cs.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cs.primary.copy(alpha = 0.15f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                                if (!lang.isFullTranslation) {
                                    Text(
                                        text = "Core UI",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = cs.onSurfaceVariant,
                                            fontSize = 10.sp,
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cs.outline.copy(alpha = 0.25f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = lang.englishName,
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectLanguage(lang) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = cs.primary,
                                unselectedColor = cs.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        }
    }
}
