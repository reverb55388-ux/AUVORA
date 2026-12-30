package com.example.data

import android.net.Uri
import com.example.model.MediaSourceType
import com.example.model.SourceCategory
import com.example.model.SourceIdentificationConfidence
import com.example.model.VideoSourceAttribution
import java.util.Locale

/**
 * Location-, package-, and metadata-based media source classifier for Android MediaStore
 * and AUVORA download/import records.
 *
 * Strictly inspects directory path segments, bucket display names, OWNER_PACKAGE_NAME,
 * and verified download URL/domain metadata. Never guesses a source from filenames alone,
 * and stores `sourceWebsite` separately from `downloadedByApp`.
 */
object MediaSourceDetector {

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts", "flv", "wmv", "mpeg", "mpg"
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

    private val ignoredSystemPackages = setOf(
        "android",
        "com.android.providers.media",
        "com.android.providers.media.module",
        "com.google.android.providers.media.module",
        "com.android.providers.downloads",
        "com.android.providers.downloads.ui",
        "com.android.externalstorage",
        "com.sec.android.app.myfiles",
        "com.google.android.apps.nbu.files",
    )

    private val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)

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
        val clean = path.trim('/')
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
     * Extracts an explicit `http(s)://...` URL from trustworthy MediaStore descriptive metadata
     * (never from filenames).
     */
    fun extractUrlFromMetadata(vararg metadataFields: String?): String? {
        for (field in metadataFields) {
            if (field.isNullOrBlank()) continue
            val match = urlRegex.find(field)?.value ?: continue
            val host = SourceLogoLibrary.extractNormalizedHost(match)
            if (host != null) return match
        }
        return null
    }

    /**
     * Resolves complete source attribution while keeping `sourceWebsite` and `downloadedByApp`
     * strictly separate and matching only verified entries in [SourceLogoLibrary].
     */
    fun resolveAttribution(
        videoUriString: String = "",
        relativeDirectoryPath: String? = null,
        bucketDisplayName: String? = null,
        volumeName: String? = null,
        legacyFilePath: String? = null,
        externalContentUri: String? = null,
        ownerPackageName: String? = null,
        recordedSourceUrl: String? = null,
        recordedDownloadedByApp: MediaSourceType? = null,
        metadataFields: List<String?> = emptyList(),
    ): VideoSourceAttribution {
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
            addAll(dirSegments.asReversed())
            if (bucket != null && bucket !in dirSegments) {
                add(bucket)
            }
        }

        // 1. Inspect explicit URL / domain from recorded download history or MediaStore metadata
        val explicitUrl = recordedSourceUrl?.takeIf { SourceLogoLibrary.extractNormalizedHost(it) != null }
            ?: extractUrlFromMetadata(*metadataFields.toTypedArray())
        val explicitDomain = SourceLogoLibrary.extractNormalizedHost(explicitUrl)
        val urlMatchedEntry = explicitDomain?.let { SourceLogoLibrary.matchByDomain(it) }

        // 2. Inspect directory tokens & MediaStore OWNER_PACKAGE_NAME for app/downloader match
        var dirMatchedEntry: SourceLogoEntry? = null
        for (token in candidateTokens) {
            val match = SourceLogoLibrary.matchByDirectoryToken(token)
            if (match != null) {
                dirMatchedEntry = match
                break
            }
        }
        val cleanPkg = ownerPackageName?.trim()?.lowercase(Locale.US)?.takeIf {
            it.isNotEmpty() && it !in ignoredSystemPackages
        }
        val pkgMatchedEntry = cleanPkg?.let { SourceLogoLibrary.matchByPackage(it) }

        val appOrDirEntry = dirMatchedEntry ?: pkgMatchedEntry

        // Separate `sourceWebsite` (platform/website) from `downloadedByApp` (downloader/messaging app)
        var sourceWebsite: MediaSourceType? = null
        var downloadedByApp: MediaSourceType? = recordedDownloadedByApp

        if (urlMatchedEntry != null) {
            if (urlMatchedEntry.category == SourceCategory.WEBSITE_PLATFORM ||
                urlMatchedEntry.category == SourceCategory.SOCIAL_APP
            ) {
                sourceWebsite = urlMatchedEntry.sourceType
            }
        }

        if (appOrDirEntry != null) {
            when (appOrDirEntry.category) {
                SourceCategory.DOWNLOADER_APP -> {
                    if (downloadedByApp == null) {
                        downloadedByApp = appOrDirEntry.sourceType
                    }
                }
                SourceCategory.SOCIAL_APP -> {
                    if (downloadedByApp == null) {
                        downloadedByApp = appOrDirEntry.sourceType
                    }
                    if (sourceWebsite == null && dirMatchedEntry == appOrDirEntry && urlMatchedEntry == null) {
                        // Social apps like WhatsApp/Telegram act as the received source when no separate website URL exists
                        sourceWebsite = appOrDirEntry.sourceType
                    }
                }
                SourceCategory.WEBSITE_PLATFORM -> {
                    if (sourceWebsite == null) {
                        sourceWebsite = appOrDirEntry.sourceType
                    }
                }
                else -> Unit
            }
        }

        // If we have a verified app or website match, bind its verified logoId from SourceLogoLibrary
        if (sourceWebsite != null || downloadedByApp != null) {
            val primaryType = sourceWebsite ?: downloadedByApp ?: MediaSourceType.OTHER
            val logoEntry = SourceLogoLibrary.findBySourceType(primaryType)
            val confidence = when {
                recordedSourceUrl != null || recordedDownloadedByApp != null -> SourceIdentificationConfidence.HIGH_DOWNLOAD_RECORD
                urlMatchedEntry != null -> SourceIdentificationConfidence.HIGH_METADATA_URL
                dirMatchedEntry != null -> SourceIdentificationConfidence.HIGH_APP_DIRECTORY
                else -> SourceIdentificationConfidence.HIGH_MEDIASTORE_PACKAGE
            }
            return VideoSourceAttribution(
                videoUriString = videoUriString,
                sourceUrl = explicitUrl,
                sourceDomain = explicitDomain,
                sourceWebsite = sourceWebsite,
                downloadedByApp = downloadedByApp,
                matchedLogoId = logoEntry.logoId,
                confidence = confidence,
            )
        }

        // 3. System / device directory classification
        val systemSource = classifySystemDirectory(candidateTokens, rawDir, bucket, legacyFilePath)
        if (systemSource != null) {
            val logoEntry = SourceLogoLibrary.findBySourceType(systemSource)
            return VideoSourceAttribution(
                videoUriString = videoUriString,
                sourceUrl = explicitUrl,
                sourceDomain = explicitDomain,
                sourceWebsite = null,
                downloadedByApp = null,
                matchedLogoId = logoEntry.logoId,
                confidence = SourceIdentificationConfidence.SYSTEM_DIRECTORY,
            )
        }

        // 4. Reliable evidence points to an uncatalogued external source -> record key, keep Unknown Source
        val unverifiedKey = explicitDomain ?: cleanPkg
        return VideoSourceAttribution(
            videoUriString = videoUriString,
            sourceUrl = explicitUrl,
            sourceDomain = explicitDomain,
            sourceWebsite = null,
            downloadedByApp = null,
            matchedLogoId = SourceLogoLibrary.UNKNOWN_LOGO_ID,
            confidence = SourceIdentificationConfidence.UNKNOWN,
            discoveredUnverifiedSourceKey = unverifiedKey,
        )
    }

    private fun classifySystemDirectory(
        candidateTokens: List<String>,
        rawDir: String,
        bucket: String?,
        legacyFilePath: String?,
    ): MediaSourceType? {
        for (token in candidateTokens) {
            val collapsed = token.replace("_", "").replace("-", "").replace(" ", "")
            if (token in screenRecordingTokens ||
                collapsed.contains("screenrecord") ||
                collapsed.contains("screencapture")
            ) {
                return MediaSourceType.SCREEN_RECORDING
            }
        }
        for (token in candidateTokens) {
            if (token in cameraTokens) return MediaSourceType.CAMERA
        }
        for (token in candidateTokens) {
            if (token in downloadTokens) return MediaSourceType.DOWNLOAD
        }
        for (token in candidateTokens) {
            if (token in moviesTokens) return MediaSourceType.MOVIES
        }
        val legacyDirLower = legacyFilePath?.trim()?.replace('\\', '/')?.lowercase(Locale.US).orEmpty()
        val isExplicitRootLegacy = legacyDirLower.startsWith("/storage/emulated/0/") &&
            sanitizeLegacyFilePathToDirectory(legacyFilePath).isEmpty()
        if (isExplicitRootLegacy || (rawDir.isEmpty() && bucket != null && bucket in rootInternalBucketTokens)) {
            return MediaSourceType.INTERNAL_STORAGE
        }
        return null
    }

    /**
     * Convenience classification returning the primary [MediaSourceType].
     * Preserved for existing callers; delegates to [resolveAttribution].
     */
    fun detect(
        relativeDirectoryPath: String? = null,
        bucketDisplayName: String? = null,
        volumeName: String? = null,
        legacyFilePath: String? = null,
        externalContentUri: String? = null,
        ownerPackageName: String? = null,
        recordedSourceUrl: String? = null,
        recordedDownloadedByApp: MediaSourceType? = null,
    ): MediaSourceType {
        val attribution = resolveAttribution(
            relativeDirectoryPath = relativeDirectoryPath,
            bucketDisplayName = bucketDisplayName,
            volumeName = volumeName,
            legacyFilePath = legacyFilePath,
            externalContentUri = externalContentUri,
            ownerPackageName = ownerPackageName,
            recordedSourceUrl = recordedSourceUrl,
            recordedDownloadedByApp = recordedDownloadedByApp,
        )
        return primarySourceType(attribution)
    }

    fun primarySourceType(attribution: VideoSourceAttribution): MediaSourceType {
        return when {
            attribution.sourceWebsite != null -> attribution.sourceWebsite
            attribution.downloadedByApp != null -> attribution.downloadedByApp
            else -> {
                val matchedEntry = SourceLogoLibrary.findByLogoId(attribution.matchedLogoId)
                matchedEntry?.sourceType ?: MediaSourceType.OTHER
            }
        }
    }

    private fun extractDirectoryFromUri(uriString: String?): String {
        val raw = uriString?.trim() ?: return ""
        if (raw.isEmpty()) return ""
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return ""
        val scheme = parsed.scheme?.lowercase(Locale.US)
        if (scheme == "file") {
            return sanitizeLegacyFilePathToDirectory(parsed.path)
        }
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
