package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.DlnaServerInfo
import com.example.media.NetworkLinkResolution
import com.example.media.NetworkMediaHelper
import com.example.media.NetworkMediaKind
import com.example.media.NetworkProtocol
import com.example.media.RecentNetworkLink
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NetworkStreamSheet(
    recentLinks: List<RecentNetworkLink>,
    onDismiss: () -> Unit,
    onPlayResolvedStream: (NetworkLinkResolution.ReadyToPlay) -> Unit,
    onRecordRecentLink: (RecentNetworkLink) -> Unit,
    onRemoveRecentLink: (String) -> Unit,
    onClearRecentLinks: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var urlInput by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(NetworkMediaKind.AUTO) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isResolving by remember { mutableStateOf(false) }
    var isScanningDlna by remember { mutableStateOf(false) }
    var dlnaServers by remember { mutableStateOf<List<DlnaServerInfo>>(emptyList()) }
    var dlnaScanNote by remember { mutableStateOf<String?>(null) }

    fun submitUrl(rawUrl: String, kind: NetworkMediaKind) {
        errorMessage = null
        isResolving = true
        scope.launch {
            when (val resolution = NetworkMediaHelper.resolveForPlayback(rawUrl, kind)) {
                is NetworkLinkResolution.ReadyToPlay -> {
                    isResolving = false
                    onRecordRecentLink(
                        RecentNetworkLink(
                            url = resolution.normalizedUrl,
                            title = resolution.displayTitle,
                            protocol = resolution.protocol,
                            mediaKind = resolution.resolvedKind,
                        )
                    )
                    onPlayResolvedStream(resolution)
                }

                is NetworkLinkResolution.Error -> {
                    isResolving = false
                    errorMessage = resolution.message
                    val saveUrl = resolution.saveableUrl
                    val proto = resolution.protocol
                    if (saveUrl != null && proto != null) {
                        onRecordRecentLink(
                            RecentNetworkLink(
                                url = saveUrl,
                                title = resolution.displayTitle ?: saveUrl,
                                protocol = proto,
                                mediaKind = resolution.resolvedKind,
                            )
                        )
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        modifier = Modifier.testTag("network_stream_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = cs.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Network Play",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "Direct URL (http/https) & local SMB / FTP / DLNA",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    errorMessage = null
                },
                label = { Text("Stream or Share URL") },
                placeholder = { Text("https://... or smb:// / ftp:// / dlna://") },
                singleLine = true,
                trailingIcon = {
                    if (urlInput.isNotEmpty()) {
                        IconButton(onClick = { urlInput = ""; errorMessage = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear URL")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline.copy(alpha = 0.65f),
                    focusedContainerColor = cs.surfaceVariant,
                    unfocusedContainerColor = cs.surfaceVariant,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("network_url_input"),
            )

            // Quick protocol prefixes
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NetworkProtocol.entries.forEach { proto ->
                    Surface(
                        onClick = {
                            if (!urlInput.startsWith(proto.schemePrefix, ignoreCase = true)) {
                                urlInput = proto.schemePrefix
                            }
                            errorMessage = null
                        },
                        shape = RoundedCornerShape(50),
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .testTag("network_prefix_${proto.name.lowercase()}"),
                    ) {
                        Text(
                            text = proto.schemePrefix,
                            style = MaterialTheme.typography.labelMedium.copy(color = cs.primary),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Media type selector (Auto / Video / Audio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NetworkMediaKind.entries.forEach { kind ->
                    val selected = selectedKind == kind
                    SonoraFilterPill(
                        label = kind.label,
                        selected = selected,
                        onClick = { selectedKind = kind },
                        modifier = Modifier.testTag("network_type_${kind.name.lowercase()}"),
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.error.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.error.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("network_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = cs.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        isScanningDlna = true
                        dlnaScanNote = null
                        scope.launch {
                            val found = NetworkMediaHelper.discoverDlnaServers()
                            dlnaServers = found
                            isScanningDlna = false
                            dlnaScanNote = if (found.isEmpty()) {
                                "No local DLNA/UPnP servers responded on this Wi-Fi network."
                            } else {
                                "Found ${found.size} local DLNA server${if (found.size == 1) "" else "s"}."
                            }
                        }
                    },
                    enabled = !isScanningDlna && !isResolving,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_scan_dlna_button"),
                ) {
                    if (isScanningDlna) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.WifiFind, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan LAN", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = { submitUrl(urlInput, selectedKind) },
                    enabled = !isResolving,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("network_play_button"),
                ) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            color = cs.onPrimary,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open & Play", maxLines = 1)
                }
            }

            if (dlnaScanNote != null || dlnaServers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dlnaScanNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }
                    dlnaServers.forEach { server ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { urlInput = "http://${server.host}:8200/" },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.FolderShared, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(server.friendlyName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(server.locationUrl, style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (recentLinks.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent Network Links",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    TextButton(
                        onClick = onClearRecentLinks,
                        modifier = Modifier.testTag("network_clear_recent_button"),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("network_recent_links_list"),
                ) {
                    recentLinks.forEachIndexed { idx, link ->
                        Surface(
                            onClick = {
                                urlInput = link.url
                                selectedKind = link.mediaKind
                                submitUrl(link.url, link.mediaKind)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .testTag("network_recent_item_$idx"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (link.mediaKind == NetworkMediaKind.AUDIO) Icons.Filled.Audiotrack else Icons.Filled.Movie,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = link.title,
                                        style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${link.protocol.label} • ${link.url}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveRecentLink(link.url) },
                                    modifier = Modifier.testTag("network_remove_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove recent link",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
