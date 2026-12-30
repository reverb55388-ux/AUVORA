package com.example.data

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R
import com.example.model.MediaSourceType
import com.example.model.SourceCategory
import java.io.File
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

data class SourceLogoEntry(
    val logoId: String,
    val sourceType: MediaSourceType,
    val displayName: String,
    val category: SourceCategory,
    @param:DrawableRes val drawableRes: Int? = null,
    val packageNames: Set<String> = emptySet(),
    val domains: Set<String> = emptySet(),
    val directoryTokens: Set<String> = emptySet(),
    val isVerifiedOfficialAsset: Boolean = drawableRes != null,
)

/**
 * Permanent, offline-first internal Source Logo Library for AUVORA.
 *
 * Keeps bundled official drawable assets locally inside the application without requiring
 * network access, and exposes a strict registration API so future verified sources can be
 * added cleanly without ever displaying unverified or guessed icons.
 */
object SourceLogoLibrary {

    const val UNKNOWN_LOGO_ID = "logo_unknown"

    private val builtInEntries: List<SourceLogoEntry> = listOf(
        // Downloader applications
        SourceLogoEntry(
            logoId = "logo_vidmate",
            sourceType = MediaSourceType.VIDMATE,
            displayName = "VidMate",
            category = SourceCategory.DOWNLOADER_APP,
            drawableRes = R.drawable.ic_brand_vidmate,
            packageNames = setOf("com.nemo.vidmate", "com.nemo.vidmate.hd"),
            directoryTokens = setOf("vidmate", "vidmate download", "vidmate video", "vidmate videos", "com.nemo.vidmate"),
        ),
        SourceLogoEntry(
            logoId = "logo_snaptube",
            sourceType = MediaSourceType.SNAPTUBE,
            displayName = "SnapTube",
            category = SourceCategory.DOWNLOADER_APP,
            drawableRes = R.drawable.ic_brand_snaptube,
            packageNames = setOf("com.snaptube.premium", "com.snaptube.downloader", "com.snaptube.larkplayer"),
            directoryTokens = setOf("snaptube", "snaptube video", "snaptube videos", "snaptube download", "snaptube audio", "com.snaptube.premium"),
        ),
        SourceLogoEntry(
            logoId = "logo_tubemate",
            sourceType = MediaSourceType.TUBEMATE,
            displayName = "TubeMate",
            category = SourceCategory.DOWNLOADER_APP,
            drawableRes = R.drawable.ic_brand_tubemate,
            packageNames = setOf("devian.tubemate.home", "devian.tubemate.v3"),
            directoryTokens = setOf("tubemate", "tubemate video", "tubemate videos", "devian.tubemate.home", "devian.tubemate.v3"),
        ),
        SourceLogoEntry(
            logoId = "logo_1dm",
            sourceType = MediaSourceType.ONE_DM,
            displayName = "1DM",
            category = SourceCategory.DOWNLOADER_APP,
            drawableRes = R.drawable.ic_brand_1dm,
            packageNames = setOf("idm.internet.download.manager", "idm.internet.download.manager.plus"),
            directoryTokens = setOf("1dm", "1dm+", "1dm video", "1dm videos", "idm", "idm.internet.download.manager", "idm.internet.download.manager.plus"),
        ),
        SourceLogoEntry(
            logoId = "logo_adm",
            sourceType = MediaSourceType.ADM,
            displayName = "ADM",
            category = SourceCategory.DOWNLOADER_APP,
            drawableRes = R.drawable.ic_brand_adm,
            packageNames = setOf("com.dv.adm", "com.dv.adm.pay"),
            directoryTokens = setOf("adm", "adm video", "adm videos", "adm download", "com.dv.adm", "com.dv.adm.pay"),
        ),

        // Social and communication applications
        SourceLogoEntry(
            logoId = "logo_whatsapp",
            sourceType = MediaSourceType.WHATSAPP,
            displayName = "WhatsApp",
            category = SourceCategory.SOCIAL_APP,
            drawableRes = R.drawable.ic_brand_whatsapp,
            packageNames = setOf("com.whatsapp", "com.whatsapp.w4b"),
            domains = setOf("whatsapp.com", "wa.me"),
            directoryTokens = setOf(
                "com.whatsapp", "com.whatsapp.w4b", "whatsapp", "whatsapp video", "whatsapp videos",
                "whatsapp business", "whatsapp business video", "whatsapp business videos",
                "whatsapp animated gifs", "whatsapp business animated gifs", "whatsapp documents",
                "whatsapp sent", "whatsapp private",
            ),
        ),
        SourceLogoEntry(
            logoId = "logo_telegram",
            sourceType = MediaSourceType.TELEGRAM,
            displayName = "Telegram",
            category = SourceCategory.SOCIAL_APP,
            drawableRes = R.drawable.ic_brand_telegram,
            packageNames = setOf(
                "org.telegram.messenger", "org.telegram.messenger.web",
                "org.telegram.messenger.beta", "org.thunderdog.challegram",
            ),
            domains = setOf("t.me", "telegram.me", "telegram.org"),
            directoryTokens = setOf(
                "org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.messenger.beta",
                "org.thunderdog.challegram", "telegram", "telegram video", "telegram videos",
                "telegram documents", "telegram images",
            ),
        ),
        SourceLogoEntry(
            logoId = "logo_snapchat",
            sourceType = MediaSourceType.SNAPCHAT,
            displayName = "Snapchat",
            category = SourceCategory.SOCIAL_APP,
            drawableRes = R.drawable.ic_brand_snapchat,
            packageNames = setOf("com.snapchat.android"),
            domains = setOf("snapchat.com", "story.snapchat.com"),
            directoryTokens = setOf(
                "com.snapchat.android", "snapchat", "snapchat video", "snapchat videos", "snapchat memories",
            ),
        ),
        SourceLogoEntry(
            logoId = "logo_imo",
            sourceType = MediaSourceType.IMO,
            displayName = "IMO",
            category = SourceCategory.SOCIAL_APP,
            drawableRes = R.drawable.ic_brand_imo,
            packageNames = setOf(
                "com.imo.android.imoim", "com.imo.android.imoimhd",
                "com.imo.android.imoimlite", "com.imo.android.imoimbeta",
            ),
            domains = setOf("imo.im"),
            directoryTokens = setOf(
                "com.imo.android.imoim", "com.imo.android.imoimhd", "com.imo.android.imoimlite",
                "com.imo.android.imoimbeta", "imo", "imo video", "imo videos", "imo_video", "imo downloads",
            ),
        ),
        SourceLogoEntry(
            logoId = "logo_messenger",
            sourceType = MediaSourceType.MESSENGER,
            displayName = "Messenger",
            category = SourceCategory.SOCIAL_APP,
            drawableRes = R.drawable.ic_brand_messenger,
            packageNames = setOf("com.facebook.orca", "com.facebook.mlite"),
            domains = setOf("m.me", "messenger.com"),
            directoryTokens = setOf("com.facebook.orca", "com.facebook.mlite", "messenger", "facebook messenger"),
        ),

        // Websites and platforms
        SourceLogoEntry(
            logoId = "logo_youtube",
            sourceType = MediaSourceType.YOUTUBE,
            displayName = "YouTube",
            category = SourceCategory.WEBSITE_PLATFORM,
            drawableRes = R.drawable.ic_brand_youtube,
            packageNames = setOf("com.google.android.youtube", "com.google.android.apps.youtube.kids"),
            domains = setOf("youtube.com", "youtu.be", "youtube-nocookie.com", "music.youtube.com", "m.youtube.com"),
            directoryTokens = setOf("youtube", "youtube video", "youtube videos", "com.google.android.youtube"),
        ),
        SourceLogoEntry(
            logoId = "logo_facebook",
            sourceType = MediaSourceType.FACEBOOK,
            displayName = "Facebook",
            category = SourceCategory.WEBSITE_PLATFORM,
            drawableRes = R.drawable.ic_brand_facebook,
            packageNames = setOf("com.facebook.katana", "com.facebook.lite"),
            domains = setOf("facebook.com", "fb.watch", "fb.com", "m.facebook.com"),
            directoryTokens = setOf("facebook", "facebook video", "facebook videos", "fb video", "com.facebook.katana", "com.facebook.lite"),
        ),
        SourceLogoEntry(
            logoId = "logo_instagram",
            sourceType = MediaSourceType.INSTAGRAM,
            displayName = "Instagram",
            category = SourceCategory.WEBSITE_PLATFORM,
            drawableRes = R.drawable.ic_brand_instagram,
            packageNames = setOf("com.instagram.android", "com.instagram.lite"),
            domains = setOf("instagram.com", "instagr.am", "ig.me"),
            directoryTokens = setOf("com.instagram.android", "com.instagram.lite", "instagram", "instagram video", "instagram videos"),
        ),
        SourceLogoEntry(
            logoId = "logo_tiktok",
            sourceType = MediaSourceType.TIKTOK,
            displayName = "TikTok",
            category = SourceCategory.WEBSITE_PLATFORM,
            drawableRes = R.drawable.ic_brand_tiktok,
            packageNames = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
            domains = setOf("tiktok.com", "vm.tiktok.com", "vt.tiktok.com"),
            directoryTokens = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", "tiktok", "tiktok video", "tiktok videos"),
        ),
        SourceLogoEntry(
            logoId = "logo_twitter_x",
            sourceType = MediaSourceType.TWITTER_X,
            displayName = "X / Twitter",
            category = SourceCategory.WEBSITE_PLATFORM,
            drawableRes = R.drawable.ic_brand_twitter_x,
            packageNames = setOf("com.twitter.android", "com.twitter.android.lite"),
            domains = setOf("x.com", "twitter.com", "t.co", "mobile.twitter.com", "fxtwitter.com", "vxtwitter.com"),
            directoryTokens = setOf("twitter", "twitter video", "x video", "com.twitter.android", "com.twitter.android.lite"),
        ),

        // Device directories
        SourceLogoEntry(
            logoId = "logo_screen_recording",
            sourceType = MediaSourceType.SCREEN_RECORDING,
            displayName = "Screen Recording",
            category = SourceCategory.SYSTEM_DIRECTORY,
            drawableRes = null,
            isVerifiedOfficialAsset = true,
        ),
        SourceLogoEntry(
            logoId = "logo_camera",
            sourceType = MediaSourceType.CAMERA,
            displayName = "Camera",
            category = SourceCategory.SYSTEM_DIRECTORY,
            drawableRes = null,
            isVerifiedOfficialAsset = true,
        ),
        SourceLogoEntry(
            logoId = "logo_download",
            sourceType = MediaSourceType.DOWNLOAD,
            displayName = "Download",
            category = SourceCategory.SYSTEM_DIRECTORY,
            drawableRes = null,
            isVerifiedOfficialAsset = true,
        ),
        SourceLogoEntry(
            logoId = "logo_movies",
            sourceType = MediaSourceType.MOVIES,
            displayName = "Movies",
            category = SourceCategory.SYSTEM_DIRECTORY,
            drawableRes = null,
            isVerifiedOfficialAsset = true,
        ),
        SourceLogoEntry(
            logoId = "logo_internal_storage",
            sourceType = MediaSourceType.INTERNAL_STORAGE,
            displayName = "Internal Storage",
            category = SourceCategory.SYSTEM_DIRECTORY,
            drawableRes = null,
            isVerifiedOfficialAsset = true,
        ),
    )

    private val unknownEntry = SourceLogoEntry(
        logoId = UNKNOWN_LOGO_ID,
        sourceType = MediaSourceType.OTHER,
        displayName = "Unknown Source",
        category = SourceCategory.UNKNOWN,
        drawableRes = null,
        isVerifiedOfficialAsset = false,
    )

    private val registeredCustomEntries = CopyOnWriteArrayList<SourceLogoEntry>()

    val allEntries: List<SourceLogoEntry>
        get() = builtInEntries + registeredCustomEntries + unknownEntry

    /**
     * Extensible registration point for adding verified official source logos in updates or
     * verified bundles. Never accepts unverified entries without a valid drawable asset.
     */
    fun registerVerifiedEntry(entry: SourceLogoEntry) {
        if (!entry.isVerifiedOfficialAsset || entry.drawableRes == null) return
        registeredCustomEntries.removeAll { it.logoId == entry.logoId }
        registeredCustomEntries.add(entry)
    }

    fun findByLogoId(logoId: String?): SourceLogoEntry? {
        if (logoId.isNullOrBlank()) return null
        if (logoId == UNKNOWN_LOGO_ID) return unknownEntry
        return (builtInEntries + registeredCustomEntries).firstOrNull { it.logoId == logoId }
    }

    fun findBySourceType(sourceType: MediaSourceType): SourceLogoEntry {
        return (builtInEntries + registeredCustomEntries).firstOrNull { it.sourceType == sourceType } ?: unknownEntry
    }

    fun matchByPackage(packageName: String?): SourceLogoEntry? {
        val clean = packageName?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        return (registeredCustomEntries + builtInEntries).firstOrNull { clean in it.packageNames }
    }

    fun matchByDomain(domainOrUrl: String?): SourceLogoEntry? {
        val host = extractNormalizedHost(domainOrUrl) ?: return null
        return (registeredCustomEntries + builtInEntries).firstOrNull { entry ->
            entry.domains.any { d -> host == d || host.endsWith(".$d") }
        }
    }

    fun matchByDirectoryToken(token: String?): SourceLogoEntry? {
        val clean = token?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        return (registeredCustomEntries + builtInEntries).firstOrNull { entry ->
            clean in itPrefixTokens(entry) || entry.directoryTokens.any { clean.startsWith("$it ") }
        }
    }

    private fun itPrefixTokens(entry: SourceLogoEntry): Set<String> = entry.directoryTokens

    fun extractNormalizedHost(domainOrUrl: String?): String? {
        val raw = domainOrUrl?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        val host = if (raw.contains("://")) {
            runCatching { Uri.parse(raw).host?.lowercase(Locale.US) }.getOrNull()
        } else {
            raw.substringBefore('/').substringBefore('?').substringBefore(':')
        } ?: return null
        return host.removePrefix("www.").takeIf { it.contains('.') && !it.contains(' ') }
    }

    /**
     * Local directory dedicated to caching verified official source logos separate from media files.
     */
    fun getVerifiedLogoCacheDir(context: Context): File {
        return File(context.applicationContext.filesDir, "verified_source_logos").apply { mkdirs() }
    }
}
