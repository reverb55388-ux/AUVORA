package com.example.data

import android.net.Uri
import com.example.model.MediaSourceType
import java.util.Locale

/**
 * Pure location-based media source classifier for Android MediaStore folder metadata.
 *
 * Strictly inspects directory path segments, bucket display names, and volume names.
 * Never infers a media source from the file's basename or title to prevent false attribution.
 */
object MediaSourceDetector {

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts", "flv", "wmv", "mpeg", "mpg"
    )

    private val whatsappTokens = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "whatsapp",
        "whatsapp video",
        "whatsapp videos",
        "whatsapp business",
        "whatsapp business video",
        "whatsapp business videos",
        "whatsapp animated gifs",
        "whatsapp business animated gifs",
        "whatsapp documents",
        "whatsapp sent",
        "whatsapp private",
    )

    private val telegramTokens = setOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.telegram.messenger.beta",
        "org.thunderdog.challegram",
        "telegram",
        "telegram video",
        "telegram videos",
        "telegram documents",
        "telegram images",
    )

    private val imoTokens = setOf(
        "com.imo.android.imoim",
        "com.imo.android.imoimhd",
        "com.imo.android.imoimlite",
        "com.imo.android.imoimbeta",
        "imo",
        "imo video",
        "imo videos",
        "imo_video",
        "imo downloads",
    )

    private val snapchatTokens = setOf(
        "com.snapchat.android",
        "snapchat",
        "snapchat video",
        "snapchat videos",
        "snapchat memories",
    )

    private val messengerTokens = setOf(
        "com.facebook.orca",
        "com.facebook.mlite",
        "messenger",
        "facebook messenger",
    )

    private val instagramTokens = setOf(
        "com.instagram.android",
        "com.instagram.lite",
        "instagram",
        "instagram video",
        "instagram videos",
    )

    private val tiktokTokens = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically.go",
        "tiktok",
        "tiktok video",
        "tiktok videos",
    )

    private val ownerPackageMap = mapOf(
        "com.whatsapp" to MediaSourceType.WHATSAPP,
        "com.whatsapp.w4b" to MediaSourceType.WHATSAPP,
        "org.telegram.messenger" to MediaSourceType.TELEGRAM,
        "org.telegram.messenger.web" to MediaSourceType.TELEGRAM,
        "org.telegram.messenger.beta" to MediaSourceType.TELEGRAM,
        "org.thunderdog.challegram" to MediaSourceType.TELEGRAM,
        "com.imo.android.imoim" to MediaSourceType.IMO,
        "com.imo.android.imoimhd" to MediaSourceType.IMO,
        "com.imo.android.imoimlite" to MediaSourceType.IMO,
        "com.imo.android.imoimbeta" to MediaSourceType.IMO,
        "com.snapchat.android" to MediaSourceType.SNAPCHAT,
        "com.facebook.orca" to MediaSourceType.MESSENGER,
        "com.facebook.mlite" to MediaSourceType.MESSENGER,
        "com.instagram.android" to MediaSourceType.INSTAGRAM,
        "com.instagram.lite" to MediaSourceType.INSTAGRAM,
        "com.zhiliaoapp.musically" to MediaSourceType.TIKTOK,
        "com.ss.android.ugc.trill" to MediaSourceType.TIKTOK,
        "com.zhiliaoapp.musically.go" to MediaSourceType.TIKTOK,
    )

    private val screenRecordingTokens = setOf(
        "screenrecordings",
        "screen recordings",
        "screen_recordings",
        "screenrecord",
        "screenrecords",
        "screen recorder",
        "screenrecorder",
        "screen_recorder",
        "screen capture",
        "screencapture",
        "screen_capture",
    )

    private val cameraTokens = setOf(
        "camera",
        "opencamera",
        "open camera",
        "dcim",
    )

    private val downloadTokens = setOf(
        "download",
        "downloads",
    )

    private val moviesTokens = setOf(
        "movies",
        "movie",
    )

    private val rootInternalBucketTokens = setOf(
        "0",
        "internal storage",
        "emulated",
        "primary",
    )

    /**
     * Extracts the directory-only relative path from a legacy MediaStore `DATA` file path.
     * Example: `/storage/emulated/0/Download/WhatsApp_funny.mp4` -> `Download` (filename dropped).
     */
    fun sanitizeLegacyFilePathToDirectory(legacyFilePath: String?): String {
        val raw = legacyFilePath?.trim()?.replace('\\', '/') ?: return ""
        if (raw.isEmpty()) return ""
        val dirOnly = if (raw.contains('/')) raw.substringBeforeLast('/') else ""
        return stripStoragePrefix(dirOnly)
    }

    /**
     * Normalizes MediaStore `RELATIVE_PATH` or `BUCKET_DISPLAY_NAME` into a clean directory path
     * and guarantees trailing filenames with known video extensions are stripped if ever passed.
     */
    fun normalizeDirectoryPath(relativeDirectoryPath: String?): String {
        val raw = relativeDirectoryPath?.trim()?.replace('\\', '/')?.trim('/') ?: return ""
        if (raw.isEmpty()) return ""
        val withoutPrefix = stripStoragePrefix(raw)
        val segments = withoutPrefix.split('/').filter { it.isNotBlank() }.toMutableList()
        if (segments.isNotEmpty()) {
            val last = segments.last()
            val ext = last.substringAfterLast('.', "").lowercase(Locale.US)
            if (last.contains('.') && ext in videoExtensions) {
                segments.removeAt(segments.lastIndex)
            }
        }
        return segments.joinToString("/")
    }

    private fun stripStoragePrefix(path: String): String {
        var clean = path.trim('/')
        val lower = clean.lowercase(Locale.US)
        val emulatedPrefix = Regex("^storage/emulated/\\d+(?:/(.*))?$")
        val sdcardPrefix = Regex("^sdcard(?:/(.*))?$")
        val storagePrefix = Regex("^storage/[0-9a-f]{4}-[0-9a-f]{4}(?:/(.*))?$", RegexOption.IGNORE_CASE)

        return when {
            emulatedPrefix.matches(lower) -> {
                emulatedPrefix.matchEntire(clean)?.groupValues?.getOrNull(1)?.trim('/') ?: ""
            }
            sdcardPrefix.matches(lower) -> {
                sdcardPrefix.matchEntire(clean)?.groupValues?.getOrNull(1)?.trim('/') ?: ""
            }
            storagePrefix.matches(lower) -> {
                storagePrefix.matchEntire(clean)?.groupValues?.getOrNull(1)?.trim('/') ?: ""
            }
            else -> clean
        }
    }

    /**
     * Detects the [MediaSourceType] strictly from directory location metadata.
     *
     * @param relativeDirectoryPath Folder path (`RELATIVE_PATH` on API 29+, or sanitized directory of `DATA`).
     *                              Do NOT pass a filename here.
     * @param bucketDisplayName MediaStore `BUCKET_DISPLAY_NAME` (immediate parent folder name).
     * @param volumeName MediaStore `VOLUME_NAME` (optional, e.g. `external_primary`).
     * @param legacyFilePath Optional raw `DATA` column; its filename segment is stripped before classification.
     * @param externalContentUri Optional SAF/file URI when a video was picked externally without MediaStore columns.
     */
    fun detect(
        relativeDirectoryPath: String? = null,
        bucketDisplayName: String? = null,
        volumeName: String? = null,
        legacyFilePath: String? = null,
        externalContentUri: String? = null,
        ownerPackageName: String? = null,
    ): MediaSourceType {
        val rawDir = normalizeDirectoryPath(relativeDirectoryPath)
            .ifEmpty { sanitizeLegacyFilePathToDirectory(legacyFilePath) }
            .ifEmpty { extractDirectoryFromUri(externalContentUri) }

        val dirSegments = rawDir
            .split('/')
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }

        val bucket = bucketDisplayName
            ?.trim()
            ?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() && it != "device storage" }

        val candidateTokens = buildList {
            // Check deeper (more specific) directory segments first, then bucket name.
            addAll(dirSegments.asReversed())
            if (bucket != null && bucket !in dirSegments) {
                add(bucket)
            }
        }

        // 1. Dedicated messaging & social app folders (most specific)
        for (token in candidateTokens) {
            when {
                token in whatsappTokens || token.startsWith("whatsapp ") -> return MediaSourceType.WHATSAPP
                token in telegramTokens || token.startsWith("telegram ") -> return MediaSourceType.TELEGRAM
                token in imoTokens || token.startsWith("imo ") -> return MediaSourceType.IMO
                token in snapchatTokens || token.startsWith("snapchat ") -> return MediaSourceType.SNAPCHAT
                token in messengerTokens || token.startsWith("messenger ") -> return MediaSourceType.MESSENGER
                token in instagramTokens || token.startsWith("instagram ") -> return MediaSourceType.INSTAGRAM
                token in tiktokTokens || token.startsWith("tiktok ") -> return MediaSourceType.TIKTOK
            }
        }

        // 2. MediaStore OWNER_PACKAGE_NAME (API 29+ scoped-storage app attribution)
        val cleanPkg = ownerPackageName?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
        if (cleanPkg != null) {
            ownerPackageMap[cleanPkg]?.let { return it }
        }

        // 3. Screen recordings (checked before Movies/DCIM because Android places Screenrecordings inside Movies/ or DCIM/)
        for (token in candidateTokens) {
            val collapsed = token.replace("_", "").replace("-", "").replace(" ", "")
            if (token in screenRecordingTokens ||
                collapsed.contains("screenrecord") ||
                collapsed.contains("screencapture")
            ) {
                return MediaSourceType.SCREEN_RECORDING
            }
        }

        // 4. DCIM / Camera
        for (token in candidateTokens) {
            if (token in cameraTokens) {
                return MediaSourceType.CAMERA
            }
        }

        // 5. Download folder
        for (token in candidateTokens) {
            if (token in downloadTokens) {
                return MediaSourceType.DOWNLOAD
            }
        }

        // 6. Movies folder
        for (token in candidateTokens) {
            if (token in moviesTokens) {
                return MediaSourceType.MOVIES
            }
        }

        // 7. Explicit Root Internal Storage detection (only when explicitly at root of internal storage)
        val legacyDirLower = legacyFilePath?.trim()?.replace('\\', '/')?.lowercase(Locale.US).orEmpty()
        val isExplicitRootLegacy = legacyDirLower.startsWith("/storage/emulated/0/") &&
            sanitizeLegacyFilePathToDirectory(legacyFilePath).isEmpty()

        if (isExplicitRootLegacy ||
            (rawDir.isEmpty() && bucket != null && bucket in rootInternalBucketTokens)
        ) {
            return MediaSourceType.INTERNAL_STORAGE
        }

        // 8. Unrecognized or opaque location -> honest Unknown Source fallback
        return MediaSourceType.OTHER
    }

    private fun extractDirectoryFromUri(uriString: String?): String {
        val raw = uriString?.trim() ?: return ""
        if (raw.isEmpty()) return ""
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return ""
        val scheme = parsed.scheme?.lowercase(Locale.US)
        if (scheme == "file") {
            return sanitizeLegacyFilePathToDirectory(parsed.path)
        }
        // Only inspect ExternalStorageDocuments SAF paths where folder structure is explicitly encoded after ':'
        if (parsed.authority == "com.android.externalstorage.documents") {
            val docId = parsed.lastPathSegment ?: return ""
            val afterColon = docId.substringAfter(':', "")
            if (afterColon.contains('/')) {
                return normalizeDirectoryPath(afterColon.substringBeforeLast('/'))
            }
        }
        return ""
    }
}
