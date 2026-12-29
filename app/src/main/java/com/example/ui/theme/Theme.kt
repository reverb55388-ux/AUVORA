package com.example.ui.theme

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppearanceMode
import java.util.Locale

val LocalAuvoraAccent = compositionLocalOf { AccentPalette.VIOLET }
val LocalAuvoraIsDark = compositionLocalOf { true }
val LocalAuvoraLanguage = compositionLocalOf { AppLanguage.fromTag("en") }
val LocalAuvoraResources = staticCompositionLocalOf<Resources?> { null }

val AuvoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun buildDarkColorScheme(accent: AccentPalette): ColorScheme {
    val primary = Color(accent.primaryHex)
    val bright = Color(accent.brightHex)
    val deep = Color(accent.deepHex)
    val soft = Color(accent.softAccentHex)
    val onAccent = if (accent == AccentPalette.LIME) Color(0xFF0A0F04) else TextPrimary
    return darkColorScheme(
        primary = primary,
        onPrimary = onAccent,
        primaryContainer = deep,
        onPrimaryContainer = soft,
        secondary = bright,
        onSecondary = ObsidianBlack,
        secondaryContainer = SurfaceElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = CyanGlow,
        onTertiary = ObsidianBlack,
        background = ObsidianBlack,
        onBackground = TextPrimary,
        surface = SurfaceDark,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceCard,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBlack,
        surfaceContainerLow = CharcoalBase,
        surfaceContainer = SurfaceDark,
        surfaceContainerHigh = SurfaceCard,
        surfaceContainerHighest = SurfaceElevated,
        outline = GlassStroke,
        outlineVariant = SurfacePill,
        error = LiveCrimson,
        onError = TextPrimary,
    )
}

private fun buildLightColorScheme(accent: AccentPalette): ColorScheme {
    val primary = Color(accent.primaryHex)
    val bright = Color(accent.deepHex)
    val softContainer = Color(accent.softAccentHex).copy(alpha = 0.24f)
    val onAccent = if (accent == AccentPalette.LIME) Color(0xFF101806) else Color.White
    return lightColorScheme(
        primary = primary,
        onPrimary = onAccent,
        primaryContainer = softContainer,
        onPrimaryContainer = Color(accent.deepHex),
        secondary = bright,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBE7F5),
        onSecondaryContainer = Color(0xFF191326),
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        background = Color(0xFFF6F5FA),
        onBackground = Color(0xFF171222),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF171222),
        surfaceVariant = Color(0xFFEEEBF7),
        onSurfaceVariant = Color(0xFF564E6B),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF9F8FC),
        surfaceContainer = Color(0xFFF1EEF9),
        surfaceContainerHigh = Color(0xFFE9E4F4),
        surfaceContainerHighest = Color(0xFFE0D9EE),
        outline = Color(0xFFC9C0DD),
        outlineVariant = Color(0xFFDCD5EB),
        error = Color(0xFFD6284F),
        onError = Color.White,
    )
}

@Composable
fun auvoraString(@StringRes id: Int): String {
    val res = LocalAuvoraResources.current ?: LocalContext.current.resources
    return remember(res, id) { res.getString(id) }
}

@Composable
fun auvoraString(@StringRes id: Int, vararg formatArgs: Any): String {
    val res = LocalAuvoraResources.current ?: LocalContext.current.resources
    return remember(res, id, formatArgs.contentHashCode()) { res.getString(id, *formatArgs) }
}

@Composable
fun AuvoraTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    accentPalette: AccentPalette = AccentPalette.VIOLET,
    languageTag: String = "en",
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appearanceMode) {
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
        AppearanceMode.SYSTEM -> systemDark
    }
    val colorScheme = remember(useDark, accentPalette) {
        if (useDark) buildDarkColorScheme(accentPalette) else buildLightColorScheme(accentPalette)
    }

    val language = remember(languageTag) { AppLanguage.fromTag(languageTag) }
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localizedLocale = remember(language.tag) {
        Locale.forLanguageTag(language.tag)
    }
    val localizedConfig = remember(baseConfig, localizedLocale) {
        Configuration(baseConfig).apply {
            setLocale(localizedLocale)
            setLayoutDirection(localizedLocale)
        }
    }
    val localizedResources = remember(baseContext, localizedConfig) {
        runCatching { baseContext.createConfigurationContext(localizedConfig).resources }
            .getOrDefault(baseContext.resources)
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAuvoraAccent provides accentPalette,
        LocalAuvoraIsDark provides useDark,
        LocalAuvoraLanguage provides language,
        LocalAuvoraResources provides localizedResources,
        LocalLayoutDirection provides layoutDirection,
        LocalConfiguration provides localizedConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonoraTypography,
            shapes = AuvoraShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

val AuvoraIsDark: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalAuvoraIsDark.current

val AuvoraAccent: AccentPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalAuvoraAccent.current
