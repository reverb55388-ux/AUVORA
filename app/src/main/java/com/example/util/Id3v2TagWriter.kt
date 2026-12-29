package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset

/**
 * Pure-Kotlin ID3v2.3 tag writer for MP3 files (TIT2, TPE1, TALB, and APIC front cover).
 * Preserves the underlying audio frames cleanly and validates write access before modifying bytes.
 */
object Id3v2TagWriter {

    private val UTF16_LE: Charset = Charsets.UTF_16LE
    private const val MAX_COVER_BYTES = 512 * 1024

    fun attemptWriteToUri(
        context: Context,
        uri: Uri,
        title: String,
        artist: String,
        album: String,
        coverUriString: String? = null,
    ): Boolean {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val displayName = queryDisplayName(context, uri)
        val isMp3ByMeta = mime.equals("audio/mpeg", ignoreCase = true) ||
            mime.equals("audio/mp3", ignoreCase = true) ||
            displayName.endsWith(".mp3", ignoreCase = true)

        val originalBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return false

        if (originalBytes.size < 16) return false
        val hasId3Header = originalBytes[0] == 'I'.code.toByte() &&
            originalBytes[1] == 'D'.code.toByte() &&
            originalBytes[2] == '3'.code.toByte()
        val hasMp3Sync = (originalBytes[0].toInt() and 0xFF) == 0xFF &&
            (originalBytes[1].toInt() and 0xE0) == 0xE0
        if (!isMp3ByMeta && !hasId3Header && !hasMp3Sync) {
            return false
        }

        val coverData = coverUriString?.let { readCoverBytes(context, it) }
        val updatedBytes = writeId3v2Tags(
            audioBytes = originalBytes,
            title = title,
            artist = artist,
            album = album,
            coverBytes = coverData?.first,
            coverMime = coverData?.second ?: "image/jpeg",
        )

        val pfd = context.contentResolver.openFileDescriptor(uri, "rw") ?: return false
        pfd.use { descriptor ->
            FileOutputStream(descriptor.fileDescriptor).use { out ->
                val ch = out.channel
                ch.position(0L)
                out.write(updatedBytes)
                out.flush()
                ch.truncate(updatedBytes.size.toLong())
            }
        }
        return true
    }

    fun writeId3v2Tags(
        audioBytes: ByteArray,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray? = null,
        coverMime: String = "image/jpeg",
    ): ByteArray {
        val payloadOffset = findAudioPayloadOffset(audioBytes)
        val framesOut = ByteArrayOutputStream()
        writeTextFrame(framesOut, "TIT2", title)
        writeTextFrame(framesOut, "TPE1", artist)
        writeTextFrame(framesOut, "TALB", album)
        if (coverBytes != null && coverBytes.isNotEmpty()) {
            writeApicFrame(framesOut, coverMime, coverBytes)
        }
        val frames = framesOut.toByteArray()

        val result = ByteArrayOutputStream(10 + frames.size + (audioBytes.size - payloadOffset))
        // ID3v2.3.0 header
        result.write('I'.code)
        result.write('D'.code)
        result.write('3'.code)
        result.write(0x03) // version 2.3
        result.write(0x00) // revision
        result.write(0x00) // flags
        result.write(encodeSyncSafe(frames.size))
        result.write(frames)
        if (payloadOffset < audioBytes.size) {
            result.write(audioBytes, payloadOffset, audioBytes.size - payloadOffset)
        }
        return result.toByteArray()
    }

    private fun findAudioPayloadOffset(bytes: ByteArray): Int {
        if (bytes.size < 10) return 0
        if (bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() || bytes[2] != '3'.code.toByte()) {
            return 0
        }
        val tagSize = decodeSyncSafe(bytes, 6)
        val flags = bytes[5].toInt() and 0xFF
        val footerSize = if ((flags and 0x10) != 0) 10 else 0
        return (10 + tagSize + footerSize).coerceIn(0, bytes.size)
    }

    private fun writeTextFrame(out: ByteArrayOutputStream, frameId: String, value: String) {
        val strBytes = value.toByteArray(UTF16_LE)
        val payloadSize = 1 + 2 + strBytes.size // encoding byte + BOM + UTF-16LE
        out.write(frameId.toByteArray(Charsets.US_ASCII), 0, 4)
        out.write(encodeInt32BE(payloadSize))
        out.write(0x00) // flags byte 1
        out.write(0x00) // flags byte 2
        out.write(0x01) // UTF-16 with BOM
        out.write(0xFF)
        out.write(0xFE)
        out.write(strBytes)
    }

    private fun writeApicFrame(out: ByteArrayOutputStream, mime: String, imageBytes: ByteArray) {
        val safeMime = mime.ifBlank { "image/jpeg" }.toByteArray(Charsets.ISO_8859_1)
        val payloadSize = 1 + safeMime.size + 1 + 1 + 1 + imageBytes.size
        out.write("APIC".toByteArray(Charsets.US_ASCII), 0, 4)
        out.write(encodeInt32BE(payloadSize))
        out.write(0x00)
        out.write(0x00)
        out.write(0x00) // ISO-8859-1 encoding for mime & description
        out.write(safeMime)
        out.write(0x00) // null-terminate MIME
        out.write(0x03) // picture type: Front Cover
        out.write(0x00) // empty description null-terminated
        out.write(imageBytes)
    }

    private fun encodeSyncSafe(value: Int): ByteArray = byteArrayOf(
        ((value shr 21) and 0x7F).toByte(),
        ((value shr 14) and 0x7F).toByte(),
        ((value shr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte(),
    )

    private fun decodeSyncSafe(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun encodeInt32BE(value: Int): ByteArray = byteArrayOf(
        ((value shr 24) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte(),
    )

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0).orEmpty() else ""
            }.orEmpty()
        }.getOrDefault("")
    }

    private fun readCoverBytes(context: Context, coverUriString: String): Pair<ByteArray, String>? {
        val raw = runCatching {
            val uri = Uri.parse(coverUriString)
            if (uri.scheme == "file" && uri.path != null) {
                FileInputStream(uri.path!!).use { it.readBytes() }
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull() ?: return null
        if (raw.isEmpty()) return null
        if (raw.size <= MAX_COVER_BYTES) {
            val mime = if (raw.size >= 4 && raw[0] == 0x89.toByte() && raw[1] == 'P'.code.toByte()) {
                "image/png"
            } else {
                "image/jpeg"
            }
            return raw to mime
        }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return@runCatching null
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bmp.recycle()
            out.toByteArray() to "image/jpeg"
        }.getOrNull()
    }
}
