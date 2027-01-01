package com.example.media

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import com.example.model.ArtworkFallbackType
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.LocalVideo
import com.example.model.MediaKind
import com.example.model.MediaSourceType
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.util.Locale
import kotlin.math.min

enum class NetworkProtocol(val label: String, val schemePrefix: String) {
    HTTP("HTTP", "http://"),
    HTTPS("HTTPS", "https://"),
    SMB("SMB", "smb://"),
    FTP("FTP", "ftp://"),
    DLNA("DLNA", "dlna://"),
}

enum class NetworkMediaKind(val label: String) {
    AUTO("Auto"),
    VIDEO("Video"),
    AUDIO("Audio"),
}

data class RecentNetworkLink(
    val url: String,
    val title: String,
    val protocol: NetworkProtocol,
    val mediaKind: NetworkMediaKind,
    val lastPlayedAtMs: Long = System.currentTimeMillis(),
)

data class DlnaServerInfo(
    val friendlyName: String,
    val locationUrl: String,
    val host: String,
)

sealed interface NetworkLinkResolution {
    data class ReadyToPlay(
        val normalizedUrl: String,
        val playableUri: String,
        val protocol: NetworkProtocol,
        val resolvedKind: NetworkMediaKind,
        val displayTitle: String,
        val mimeType: String?,
    ) : NetworkLinkResolution

    data class Error(
        val message: String,
        val protocol: NetworkProtocol? = null,
        val saveableUrl: String? = null,
        val displayTitle: String? = null,
        val resolvedKind: NetworkMediaKind = NetworkMediaKind.VIDEO,
    ) : NetworkLinkResolution
}

object NetworkMediaHelper {

    private val AUDIO_EXTS = setOf("mp3", "aac", "m4a", "flac", "ogg", "oga", "opus", "wav")
    private val VIDEO_EXTS = setOf("mp4", "m4v", "mkv", "avi", "mov", "webm", "ts", "m2ts", "flv", "3gp", "3gpp", "m3u8", "mpd")

    fun detectProtocol(url: String): NetworkProtocol? {
        val lower = url.trim().lowercase(Locale.US)
        return when {
            lower.startsWith("https://") -> NetworkProtocol.HTTPS
            lower.startsWith("http://") -> NetworkProtocol.HTTP
            lower.startsWith("smb://") -> NetworkProtocol.SMB
            lower.startsWith("ftp://") || lower.startsWith("ftps://") -> NetworkProtocol.FTP
            lower.startsWith("dlna://") -> NetworkProtocol.DLNA
            else -> null
        }
    }

    fun inferMediaKind(url: String, preferred: NetworkMediaKind): NetworkMediaKind {
        if (preferred != NetworkMediaKind.AUTO) return preferred
        val ext = extractExtension(url)
        return when {
            ext in AUDIO_EXTS -> NetworkMediaKind.AUDIO
            ext in VIDEO_EXTS -> NetworkMediaKind.VIDEO
            else -> NetworkMediaKind.VIDEO
        }
    }

    fun extractDisplayTitle(url: String, protocol: NetworkProtocol): String {
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val lastSegment = parsed?.lastPathSegment
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.trim()
            ?.takeIf { it.isNotBlank() && it != "/" }
        if (lastSegment != null) return lastSegment
        val host = parsed?.host?.takeIf { it.isNotBlank() }
        return if (host != null) "${protocol.label} • $host" else "${protocol.label} Stream"
    }

    private fun extractExtension(url: String): String {
        return url
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('.', "")
            .lowercase(Locale.US)
    }

    fun validateAndPrepare(
        rawInput: String,
        preferredKind: NetworkMediaKind = NetworkMediaKind.AUTO,
    ): NetworkLinkResolution {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return NetworkLinkResolution.Error("Enter a stream URL or network share link.")
        }
        val protocol = detectProtocol(trimmed)
            ?: return NetworkLinkResolution.Error(
                "Unsupported link format. Use http://, https://, smb://, ftp://, or dlna://.",
            )

        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        val host = parsed?.host?.trim()
        if (host.isNullOrBlank()) {
            return NetworkLinkResolution.Error(
                message = "The ${protocol.label} link is missing a server address or host name.",
                protocol = protocol,
            )
        }

        val resolvedKind = inferMediaKind(trimmed, preferredKind)
        val title = extractDisplayTitle(trimmed, protocol)
        val mime = MediaPlaybackFactory.inferPlayableMimeType(null, trimmed)

        return when (protocol) {
            NetworkProtocol.HTTP,
            NetworkProtocol.HTTPS,
            NetworkProtocol.FTP,
            -> NetworkLinkResolution.ReadyToPlay(
                normalizedUrl = trimmed,
                playableUri = trimmed,
                protocol = protocol,
                resolvedKind = resolvedKind,
                displayTitle = title,
                mimeType = mime,
            )

            NetworkProtocol.DLNA -> {
                val path = parsed.encodedPath.orEmpty()
                val port = parsed.port
                if (path.isNotBlank() && path != "/" && port > 0) {
                    val mappedHttp = buildString {
                        append("http://").append(host).append(':').append(port).append(path)
                        parsed.encodedQuery?.takeIf { it.isNotBlank() }?.let { append('?').append(it) }
                    }
                    NetworkLinkResolution.ReadyToPlay(
                        normalizedUrl = trimmed,
                        playableUri = mappedHttp,
                        protocol = protocol,
                        resolvedKind = resolvedKind,
                        displayTitle = title,
                        mimeType = mime,
                    )
                } else {
                    NetworkLinkResolution.Error(
                        message = "DLNA stream \"$title\" needs a full HTTP media path from your DLNA server (for example, http://$host:8200/media/file.mp4). Tap Scan LAN to find DLNA servers.",
                        protocol = protocol,
                        saveableUrl = trimmed,
                        displayTitle = title,
                        resolvedKind = resolvedKind,
                    )
                }
            }

            NetworkProtocol.SMB -> NetworkLinkResolution.ReadyToPlay(
                normalizedUrl = trimmed,
                playableUri = trimmed,
                protocol = protocol,
                resolvedKind = resolvedKind,
                displayTitle = title,
                mimeType = mime,
            )
        }
    }

    suspend fun resolveForPlayback(
        rawInput: String,
        preferredKind: NetworkMediaKind = NetworkMediaKind.AUTO,
    ): NetworkLinkResolution {
        val initial = validateAndPrepare(rawInput, preferredKind)
        if (initial !is NetworkLinkResolution.ReadyToPlay) return initial

        if (initial.protocol == NetworkProtocol.SMB) {
            val host = runCatching { Uri.parse(initial.normalizedUrl).host }.getOrNull().orEmpty()
            val portOpen = isTcpPortReachable(host, port = 445, timeoutMs = 1100)
            val msg = if (portOpen) {
                "SMB share on \"$host\" is reachable, but direct SMBv2/v3 streaming requires an HTTP or DLNA bridge on your network."
            } else {
                "Cannot open SMB share on \"$host\" (port 445 unreachable). Check Wi-Fi and share permissions."
            }
            return NetworkLinkResolution.Error(
                message = msg,
                protocol = NetworkProtocol.SMB,
                saveableUrl = initial.normalizedUrl,
                displayTitle = initial.displayTitle,
                resolvedKind = initial.resolvedKind,
            )
        }

        return initial
    }

    suspend fun isTcpPortReachable(host: String, port: Int, timeoutMs: Int = 1000): Boolean =
        withContext(Dispatchers.IO) {
            if (host.isBlank()) return@withContext false
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                    true
                }
            }.getOrDefault(false)
        }

    suspend fun discoverDlnaServers(timeoutMs: Long = 1000L): List<DlnaServerInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val results = linkedMapOf<String, DlnaServerInfo>()
                val mSearch = (
                    "M-SEARCH * HTTP/1.1\r\n" +
                        "HOST: 239.255.255.250:1900\r\n" +
                        "MAN: \"ssdp:discover\"\r\n" +
                        "MX: 1\r\n" +
                        "ST: urn:schemas-upnp-org:device:MediaServer:1\r\n\r\n"
                    ).toByteArray(Charsets.UTF_8)

                DatagramSocket().use { socket ->
                    socket.soTimeout = timeoutMs.toInt().coerceIn(250, 2500)
                    val group = InetAddress.getByName("239.255.255.250")
                    socket.send(DatagramPacket(mSearch, mSearch.size, group, 1900))
                    val buffer = ByteArray(2048)
                    val deadline = System.currentTimeMillis() + timeoutMs
                    while (System.currentTimeMillis() < deadline) {
                        val packet = DatagramPacket(buffer, buffer.size)
                        val received = runCatching { socket.receive(packet); true }.getOrDefault(false)
                        if (!received) break
                        val payload = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val location = payload.lineSequence()
                            .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
                            ?.substringAfter(':')
                            ?.trim()
                        if (!location.isNullOrBlank() && !results.containsKey(location)) {
                            val host = runCatching { Uri.parse(location).host.orEmpty() }.getOrDefault("")
                            val friendly = fetchDlnaFriendlyName(location)
                                ?: "DLNA Media Server ($host)"
                            results[location] = DlnaServerInfo(
                                friendlyName = friendly,
                                locationUrl = location,
                                host = host,
                            )
                        }
                    }
                }
                results.values.toList()
            }.getOrDefault(emptyList())
        }

    private fun fetchDlnaFriendlyName(locationUrl: String): String? = runCatching {
        val conn = (URL(locationUrl).openConnection() as? HttpURLConnection) ?: return@runCatching null
        conn.connectTimeout = 900
        conn.readTimeout = 900
        conn.inputStream.bufferedReader().use { reader ->
            val xml = reader.readText()
            val start = xml.indexOf("<friendlyName>", ignoreCase = true)
            val end = xml.indexOf("</friendlyName>", ignoreCase = true)
            if (start >= 0 && end > start) {
                xml.substring(start + "<friendlyName>".length, end).trim().takeIf { it.isNotEmpty() }
            } else null
        }
    }.getOrNull()

    fun buildLocalVideo(
        url: String,
        title: String,
        protocol: NetworkProtocol,
        mimeType: String?,
    ): LocalVideo {
        return LocalVideo(
            id = -(url.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L),
            uriString = url,
            title = title,
            displayName = title,
            durationMs = 0L,
            sizeBytes = 0L,
            width = 0,
            height = 0,
            resolutionLabel = protocol.label,
            dateAddedSeconds = System.currentTimeMillis() / 1000L,
            mimeType = mimeType ?: "video/*",
            folderId = "network_${protocol.name.lowercase(Locale.US)}",
            folderName = "${protocol.label} Stream",
            relativePath = url,
            isPickedExternally = true,
            description = "Network stream ($url)",
            sourceType = MediaSourceType.OTHER,
        )
    }

    fun buildTrack(
        url: String,
        title: String,
        protocol: NetworkProtocol,
    ): Track {
        return Track(
            id = "net_${url.hashCode()}",
            title = title,
            artistId = "art_network",
            artistName = "${protocol.label} Stream",
            albumId = "alb_network",
            albumTitle = "Network Media",
            trackNumber = 1,
            durationSeconds = 0,
            artwork = ArtworkRef(null, ArtworkPreset.CRYSTAL_PRISM, fallbackType = ArtworkFallbackType.MUSIC),
            genre = "${protocol.label} Audio",
            bitrateLabel = "${protocol.label} • Stream",
            kind = MediaKind.TRACK,
            mediaUriString = url,
            isLocalFile = false,
            displayName = title,
            relativePath = url,
        )
    }
}

@OptIn(UnstableApi::class)
class FtpUrlDataSource : BaseDataSource(/* isNetwork = */ true) {

    private var activeUri: Uri? = null
    private var inputStream: InputStream? = null
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        activeUri = dataSpec.uri
        transferInitializing(dataSpec)
        try {
            val url = URL(dataSpec.uri.toString())
            val connection = url.openConnection().apply {
                connectTimeout = 10_000
                readTimeout = 12_000
            }
            val stream = connection.getInputStream()
            inputStream = stream
            if (dataSpec.position > 0) {
                var remaining = dataSpec.position
                while (remaining > 0) {
                    val skipped = stream.skip(remaining)
                    if (skipped <= 0) {
                        val byteRead = stream.read()
                        if (byteRead == -1) throw EOFException("FTP stream ended before requested offset")
                        remaining--
                    } else {
                        remaining -= skipped
                    }
                }
            }
            opened = true
            transferStarted(dataSpec)
            val len = connection.contentLengthLong
            return if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                dataSpec.length
            } else if (len >= 0) {
                (len - dataSpec.position).coerceAtLeast(0L)
            } else {
                C.LENGTH_UNSET.toLong()
            }
        } catch (e: IOException) {
            throw PlaybackException(
                "Could not open FTP stream: ${e.message ?: "connection failed"}",
                e,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            )
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val stream = inputStream ?: return C.RESULT_END_OF_INPUT
        val readCount = stream.read(buffer, offset, min(length, buffer.size - offset))
        if (readCount == -1) return C.RESULT_END_OF_INPUT
        bytesTransferred(readCount)
        return readCount
    }

    override fun getUri(): Uri? = activeUri

    override fun close() {
        activeUri = null
        try {
            inputStream?.close()
        } finally {
            inputStream = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }
}
