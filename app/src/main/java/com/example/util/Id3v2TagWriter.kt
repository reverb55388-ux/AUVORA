package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset
import kotlin.coroutines.cancellation.CancellationException

enum class Id3WriteOutcome {
    WRITTEN,
    UNSUPPORTED_FORMAT,
    FILE_TOO_LARGE,
    FAILED,
}

/**
 * Pure-Kotlin ID3v2.3 tag writer for MP3 files (TIT2, TPE1, TALB, and APIC front cover).
 * Streams audio payload through a temporary file on disk to prevent OOM / ANR on large files,
 * downsamples cover artwork safely, and never leaves partially written files on failure.
 */
object Id3v2TagWriter {

    private val UTF16_LE: Charset = Charsets.UTF_16LE
    private const val MAX_COVER_BYTES = 512 * 1024
    private const val MAX_COVER_DIMENSION_PX = 1024
    private const val STREAM_BUFFER_BYTES = 16 * 1024
    const val MAX_REWRITE_FILE_BYTES = 150L * 1024L * 1024L

    fun attemptWriteToUri(
        context: Context,
        uri: Uri,
        title: String,
        artist: String,
        album: String,
        coverUriString: String? = null,
        onCheckActive: () -> Unit = {},
    ): Id3WriteOutcome {
        onCheckActive()
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val displayName = queryDisplayName(context, uri)
        val isMp3ByMeta = mime.equals("audio/mpeg", ignoreCase = true) ||
            mime.equals("audio/mp3", ignoreCase = true) ||
            displayName.endsWith(".mp3", ignoreCase = true)

        val fileSize = queryFileSize(context, uri)
        if (fileSize > MAX_REWRITE_FILE_BYTES) {
            return Id3WriteOutcome.FILE_TOO_LARGE
        }

        // Peek first 10 bytes safely to verify format and existing ID3v2 header
        val header = ByteArray(10)
        val headerRead = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0
                while (total < header.size) {
                    val r = input.read(header, total, header.size - total)
                    if (r <= 0) break
                    total += r
                }
                total
            } ?: 0
        }.getOrDefault(0)

        if (headerRead < 4) return Id3WriteOutcome.FAILED

        val hasId3Header = headerRead >= 10 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        val hasMp3Sync = (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xE0) == 0xE0

        if (!isMp3ByMeta && !hasId3Header && !hasMp3Sync) {
            return Id3WriteOutcome.UNSUPPORTED_FORMAT
        }

        val payloadOffset = if (hasId3Header) {
            val tagSize = decodeSyncSafe(header, 6)
            val flags = header[5].toInt() and 0xFF
            val footerSize = if ((flags and 0x10) != 0) 10 else 0
            (10L + tagSize.toLong() + footerSize.toLong()).coerceAtLeast(10L)
        } else {
            0L
        }

        onCheckActive()
        val coverData = coverUriString?.let { readCoverBytes(context, it) }
        val id3HeaderBlock = buildId3v2HeaderAndFrames(
            title = title,
            artist = artist,
            album = album,
            coverBytes = coverData?.first,
            coverMime = coverData?.second ?: "image/jpeg",
        )

        val tempFile = File.createTempFile("auvora_id3_", ".tmp", context.cacheDir)
        try {
            var copiedAudioBytes = 0L
            // Step 1: Stream new ID3 header + original audio frames into temp file
            context.contentResolver.openInputStream(uri)?.use { rawIn ->
                BufferedInputStream(rawIn, STREAM_BUFFER_BYTES).use { bufferedIn ->
                    // Skip existing ID3v2 header bytes accurately
                    var toSkip = payloadOffset
                    while (toSkip > 0L) {
                        onCheckActive()
                        val skipped = bufferedIn.skip(toSkip)
                        if (skipped <= 0L) {
                            val b = bufferedIn.read()
                            if (b < 0) break
                            toSkip -= 1L
                        } else {
                            toSkip -= skipped
                        }
                    }

                    BufferedOutputStream(FileOutputStream(tempFile), STREAM_BUFFER_BYTES).use { out ->
                        out.write(id3HeaderBlock)
                        val buf = ByteArray(STREAM_BUFFER_BYTES)
                        while (true) {
                            onCheckActive()
                            val n = bufferedIn.read(buf)
                            if (n <= 0) break
                            copiedAudioBytes += n
                            if (copiedAudioBytes > MAX_REWRITE_FILE_BYTES) {
                                return Id3WriteOutcome.FILE_TOO_LARGE
                            }
                            out.write(buf, 0, n)
                        }
                        out.flush()
                    }
                }
            } ?: return Id3WriteOutcome.FAILED

            if (tempFile.length() <= id3HeaderBlock.size) {
                return Id3WriteOutcome.FAILED
            }

            onCheckActive()
            // Step 2: Copy validated temp file back into the target MediaStore FD
            val pfd = context.contentResolver.openFileDescriptor(uri, "rw")
                ?: return Id3WriteOutcome.FAILED
            pfd.use { descriptor ->
                FileOutputStream(descriptor.fileDescriptor).use { out ->
                    val ch = out.channel
                    ch.position(0L)
                    BufferedInputStream(FileInputStream(tempFile), STREAM_BUFFER_BYTES).use { tempIn ->
                        val buf = ByteArray(STREAM_BUFFER_BYTES)
                        while (true) {
                            val n = tempIn.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                    }
                    out.flush()
                    ch.truncate(tempFile.length())
                }
            }
            return Id3WriteOutcome.WRITTEN
        } catch (ce: CancellationException) {
            throw ce
        } catch (sec: SecurityException) {
            throw sec
        } catch (_: Throwable) {
            return Id3WriteOutcome.FAILED
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    /**
     * Pure in-memory helper retained for unit testing and deterministic byte-level validation.
     */
    fun writeId3v2Tags(
        audioBytes: ByteArray,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray? = null,
        coverMime: String = "image/jpeg",
    ): ByteArray {
        val payloadOffset = findAudioPayloadOffset(audioBytes)
        val headerAndFrames = buildId3v2HeaderAndFrames(
            title = title,
            artist = artist,
            album = album,
            coverBytes = coverBytes,
            coverMime = coverMime,
        )
        val result = ByteArrayOutputStream(headerAndFrames.size + (audioBytes.size - payloadOffset))
        result.write(headerAndFrames)
        if (payloadOffset < audioBytes.size) {
            result.write(audioBytes, payloadOffset, audioBytes.size - payloadOffset)
        }
        return result.toByteArray()
    }

    private fun buildId3v2HeaderAndFrames(
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray? = null,
        coverMime: String = "image/jpeg",
    ): ByteArray {
        val framesOut = ByteArrayOutputStream()
        writeTextFrame(framesOut, "TIT2", title)
        writeTextFrame(framesOut, "TPE1", artist)
        writeTextFrame(framesOut, "TALB", album)
        if (coverBytes != null && coverBytes.isNotEmpty()) {
            writeApicFrame(framesOut, coverMime, coverBytes)
        }
        val frames = framesOut.toByteArray()

        val result = ByteArrayOutputStream(10 + frames.size)
        result.write('I'.code)
        result.write('D'.code)
        result.write('3'.code)
        result.write(0x03) // version 2.3
        result.write(0x00) // revision
        result.write(0x00) // flags
        result.write(encodeSyncSafe(frames.size))
        result.write(frames)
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
        val payloadSize = 1 + 2 + strBytes.size
        out.write(frameId.toByteArray(Charsets.US_ASCII), 0, 4)
        out.write(encodeInt32BE(payloadSize))
        out.write(0x00)
        out.write(0x00)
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
        out.write(0x00)
        out.write(safeMime)
        out.write(0x00)
        out.write(0x03) // Front Cover
        out.write(0x00)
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

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun openCoverStream(context: Context, coverUriString: String) = runCatching {
        val uri = Uri.parse(coverUriString)
        if (uri.scheme == "file" && uri.path != null) {
            FileInputStream(uri.path!!)
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }.getOrNull()

    private fun readCoverBytes(context: Context, coverUriString: String): Pair<ByteArray, String>? {
        val rawSize = runCatching {
            val uri = Uri.parse(coverUriString)
            if (uri.scheme == "file" && uri.path != null) File(uri.path!!).length()
            else context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)

        // If small enough, read raw bytes directly
        if (rawSize in 1..MAX_COVER_BYTES.toLong()) {
            val raw = runCatching {
                openCoverStream(context, coverUriString)?.use { it.readBytes() }
            }.getOrNull()
            if (raw != null && raw.isNotEmpty() && raw.size <= MAX_COVER_BYTES) {
                val mime = if (raw.size >= 4 && raw[0] == 0x89.toByte() && raw[1] == 'P'.code.toByte()) {
                    "image/png"
                } else {
                    "image/jpeg"
                }
                return raw to mime
            }
        }

        // Safe bounded decode with inJustDecodeBounds + inSampleSize to avoid OOM/ANR
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openCoverStream(context, coverUriString)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > MAX_COVER_DIMENSION_PX) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = openCoverStream(context, coverUriString)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bmp.recycle()
            val encoded = out.toByteArray()
            if (encoded.isEmpty()) null else encoded to "image/jpeg"
        }.getOrNull()
    }
}
