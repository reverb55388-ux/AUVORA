package com.example.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MimeTypes
import androidx.media3.common.text.Cue
import java.io.InputStream
import java.util.Locale

data class TimedSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/**
 * Offline parser & synchronization engine for SRT, WebVTT (.vtt), and SubStation Alpha (.ass / .ssa) subtitles.
 */
object SubtitleParserHelper {

    fun formatOffsetLabel(offsetMs: Long): String {
        if (offsetMs == 0L) return "0.0s"
        val tenths = offsetMs / 100.0
        val sign = if (offsetMs > 0L) "+" else ""
        return String.format(Locale.US, "%s%.1fs", sign, tenths / 10.0)
    }

    fun detectSubtitleMimeType(fileNameOrUri: String?, sampleText: String? = null): String {
        val lowerName = fileNameOrUri.orEmpty().lowercase(Locale.US)
        return when {
            lowerName.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lowerName.endsWith(".ass") || lowerName.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lowerName.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            sampleText != null && sampleText.trimStart().startsWith("WEBVTT", ignoreCase = true) -> MimeTypes.TEXT_VTT
            sampleText != null && (sampleText.contains("[Script Info]", ignoreCase = true) ||
                sampleText.contains("[Events]", ignoreCase = true)) -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun cuesAtPosition(
        cues: List<TimedSubtitleCue>,
        positionMs: Long,
        timingOffsetMs: Long,
    ): List<Cue> {
        if (cues.isEmpty()) return emptyList()
        // Shifting timing forward (+offsetMs) delays subtitles so at video time T we look up (T - offsetMs).
        val targetMs = positionMs - timingOffsetMs
        if (targetMs < 0L) return emptyList()
        return cues
            .filter { cue -> targetMs in cue.startMs..cue.endMs }
            .map { cue -> Cue.Builder().setText(cue.text).build() }
    }

    fun loadAndParseSubtitles(context: Context, uri: Uri): Pair<String?, List<TimedSubtitleCue>> {
        val displayName = resolveDisplayName(context, uri)
        val raw = runCatching {
            val stream: InputStream? = if (uri.scheme == "file" && uri.path != null) {
                java.io.File(uri.path!!).takeIf { it.exists() }?.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            }
            stream?.use { input ->
                val bytes = input.readBytes()
                decodeSubtitleBytes(bytes)
            }
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return displayName to emptyList()
        val parsed = parseSubtitles(raw, displayName ?: uri.toString())
        return displayName to parsed
    }

    fun parseSubtitles(rawText: String, fileNameOrUri: String? = null): List<TimedSubtitleCue> {
        val cleaned = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        if (cleaned.isBlank()) return emptyList()

        return when (detectSubtitleMimeType(fileNameOrUri, cleaned)) {
            MimeTypes.TEXT_SSA -> parseAssOrSsa(cleaned)
            MimeTypes.TEXT_VTT -> parseVtt(cleaned)
            else -> parseSrt(cleaned)
        }
    }

    private fun parseSrt(text: String): List<TimedSubtitleCue> {
        val cues = mutableListOf<TimedSubtitleCue>()
        val blocks = text.trim().split(Regex("\n{2,}"))
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val timingLineIdx = lines.indexOfFirst { "-->" in it }
            if (timingLineIdx < 0) continue
            val timingParts = lines[timingLineIdx].split("-->")
            if (timingParts.size < 2) continue
            val startMs = parseTimestampMs(timingParts[0].trim()) ?: continue
            val endMs = parseTimestampMs(timingParts[1].trim().split(Regex("\\s+")).firstOrNull().orEmpty()) ?: continue
            if (endMs <= startMs) continue
            val body = lines.drop(timingLineIdx + 1)
                .joinToString("\n")
                .let(::stripHtmlAndAssTags)
                .trim()
            if (body.isNotEmpty()) {
                cues.add(TimedSubtitleCue(startMs = startMs, endMs = endMs, text = body))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseVtt(text: String): List<TimedSubtitleCue> {
        val cues = mutableListOf<TimedSubtitleCue>()
        val blocks = text.trim().split(Regex("\n{2,}"))
        for (block in blocks) {
            val trimmedBlock = block.trim()
            if (trimmedBlock.isEmpty()) continue
            if (trimmedBlock.startsWith("WEBVTT", ignoreCase = true) ||
                trimmedBlock.startsWith("NOTE", ignoreCase = true) ||
                trimmedBlock.startsWith("STYLE", ignoreCase = true) ||
                trimmedBlock.startsWith("REGION", ignoreCase = true)
            ) {
                continue
            }
            val lines = trimmedBlock.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            val timingLineIdx = lines.indexOfFirst { "-->" in it }
            if (timingLineIdx < 0) continue
            val timingParts = lines[timingLineIdx].split("-->")
            if (timingParts.size < 2) continue
            val startMs = parseTimestampMs(timingParts[0].trim()) ?: continue
            val endToken = timingParts[1].trim().split(Regex("\\s+")).firstOrNull().orEmpty()
            val endMs = parseTimestampMs(endToken) ?: continue
            if (endMs <= startMs) continue
            val body = lines.drop(timingLineIdx + 1)
                .joinToString("\n")
                .let(::stripHtmlAndAssTags)
                .trim()
            if (body.isNotEmpty()) {
                cues.add(TimedSubtitleCue(startMs = startMs, endMs = endMs, text = body))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseAssOrSsa(text: String): List<TimedSubtitleCue> {
        val cues = mutableListOf<TimedSubtitleCue>()
        var inEvents = false
        var startIdx = 1
        var endIdx = 2
        var textIdx = 9
        var columnCount = 10

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith(";")) continue
            if (line.startsWith("[")) {
                inEvents = line.equals("[Events]", ignoreCase = true)
                continue
            }
            if (!inEvents) continue
            if (line.startsWith("Format:", ignoreCase = true)) {
                val cols = line.substringAfter(':').split(',').map { it.trim().lowercase(Locale.US) }
                columnCount = cols.size.coerceAtLeast(3)
                startIdx = cols.indexOf("start").takeIf { it >= 0 } ?: 1
                endIdx = cols.indexOf("end").takeIf { it >= 0 } ?: 2
                textIdx = cols.indexOf("text").takeIf { it >= 0 } ?: (cols.size - 1)
                continue
            }
            if (line.startsWith("Dialogue:", ignoreCase = true)) {
                val payload = line.substringAfter(':').trimStart()
                val fields = payload.split(',', limit = columnCount)
                if (fields.size <= maxOf(startIdx, endIdx, textIdx)) continue
                val startMs = parseTimestampMs(fields[startIdx].trim()) ?: continue
                val endMs = parseTimestampMs(fields[endIdx].trim()) ?: continue
                if (endMs <= startMs) continue
                val rawBody = fields[textIdx]
                    .replace("\\N", "\n")
                    .replace("\\n", "\n")
                    .replace("\\h", " ")
                val cleanBody = stripHtmlAndAssTags(rawBody).trim()
                if (cleanBody.isNotEmpty()) {
                    cues.add(TimedSubtitleCue(startMs = startMs, endMs = endMs, text = cleanBody))
                }
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseTimestampMs(token: String): Long? {
        val clean = token.trim().replace(',', '.')
        val parts = clean.split(':')
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: return null
                val m = parts[1].toLongOrNull() ?: return null
                val secParts = parts[2].split('.')
                val s = secParts[0].toLongOrNull() ?: return null
                val fracRaw = secParts.getOrNull(1).orEmpty()
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                ((h * 3600L + m * 60L + s) * 1000L + ms).coerceAtLeast(0L)
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: return null
                val secParts = parts[1].split('.')
                val s = secParts[0].toLongOrNull() ?: return null
                val fracRaw = secParts.getOrNull(1).orEmpty()
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                ((m * 60L + s) * 1000L + ms).coerceAtLeast(0L)
            }
            else -> null
        }
    }

    private fun stripHtmlAndAssTags(raw: String): String {
        return raw
            .replace(Regex("""\{[^}]*\}"""), "")
            .replace(Regex("""<[^>]*>"""), "")
    }

    private fun decodeSubtitleBytes(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, Charsets.UTF_16LE)
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, Charsets.UTF_16BE)
            }
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
