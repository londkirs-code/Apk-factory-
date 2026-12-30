package com.londkirs.mazkirut.ui.theme

import com.londkirs.mazkirut.data.model.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Calm neutral greys with a single accent (deep teal-blue). Every surface colour is set explicitly
// so no default Material tint leaks in. Text/background pairs are at least 4.5:1.
private val Accent = Color(0xFF2E6378)

private val Light: ColorScheme = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8EF),
    onPrimaryContainer = Color(0xFF0D2E3A),
    secondary = Color(0xFF55605F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE7EB),
    onSecondaryContainer = Color(0xFF14262D),
    tertiary = Accent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD7E8EF),
    onTertiaryContainer = Color(0xFF0D2E3A),
    background = Color(0xFFF7F7F5),
    onBackground = Color(0xFF1C1C1A),
    surface = Color(0xFFF7F7F5),
    onSurface = Color(0xFF1C1C1A),
    surfaceVariant = Color(0xFFE9E9E5),
    onSurfaceVariant = Color(0xFF474743),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE3E3DF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0F0ED),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9E9E5),
    inverseSurface = Color(0xFF30302E),
    inverseOnSurface = Color(0xFFF3F3F0),
    inversePrimary = Color(0xFF93CBE0),
    outline = Color(0xFF74746F),
    outlineVariant = Color(0xFFD3D3CE),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color.Black,
)

private val Dark: ColorScheme = darkColorScheme(
    primary = Color(0xFF93CBE0),
    onPrimary = Color(0xFF07313F),
    primaryContainer = Color(0xFF214A59),
    onPrimaryContainer = Color(0xFFD7E8EF),
    secondary = Color(0xFFBEC8CB),
    onSecondary = Color(0xFF283234),
    secondaryContainer = Color(0xFF2B3B41),
    onSecondaryContainer = Color(0xFFDDE7EB),
    tertiary = Color(0xFF93CBE0),
    onTertiary = Color(0xFF07313F),
    tertiaryContainer = Color(0xFF214A59),
    onTertiaryContainer = Color(0xFFD7E8EF),
    background = Color(0xFF121313),
    onBackground = Color(0xFFE6E6E3),
    surface = Color(0xFF121313),
    onSurface = Color(0xFFE6E6E3),
    surfaceVariant = Color(0xFF2A2B2A),
    onSurfaceVariant = Color(0xFFC6C6C1),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF2E2F2E),
    surfaceDim = Color(0xFF121313),
    surfaceContainerLowest = Color(0xFF0D0E0E),
    surfaceContainerLow = Color(0xFF1B1C1C),
    surfaceContainer = Color(0xFF1E1F1F),
    surfaceContainerHigh = Color(0xFF242525),
    surfaceContainerHighest = Color(0xFF2A2B2A),
    inverseSurface = Color(0xFFE6E6E3),
    inverseOnSurface = Color(0xFF30302E),
    inversePrimary = Accent,
    outline = Color(0xFF8F8F8A),
    outlineVariant = Color(0xFF3F403E),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    scrim = Color.Black,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Replaces the accent family of a scheme, keeping the calm neutral surfaces. */
private fun ColorScheme.withAccent(primary: Color, onPrimary: Color, container: Color, onContainer: Color, background: Color, surfaceSoft: Color): ColorScheme =
    copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = container, onPrimaryContainer = onContainer,
        secondaryContainer = container, onSecondaryContainer = onContainer,
        tertiary = primary, onTertiary = onPrimary, tertiaryContainer = container, onTertiaryContainer = onContainer,
        background = background, surface = background, surfaceContainer = surfaceSoft,
    )

private val StoneLight = Light.withAccent(Color(0xFF9A4A2F), Color.White, Color(0xFFF6DED2), Color(0xFF3C1608), Color(0xFFF8F4EE), Color(0xFFF0EAE1))
private val StoneDark = Dark.withAccent(Color(0xFFF0B59C), Color(0xFF4A1A08), Color(0xFF6B2F1A), Color(0xFFF6DED2), Color(0xFF15120F), Color(0xFF221D19))
private val SeaLight = Light.withAccent(Color(0xFF00696B), Color.White, Color(0xFFC8EEEC), Color(0xFF002020), Color(0xFFF3F8F8), Color(0xFFE7F0F0))
private val SeaDark = Dark.withAccent(Color(0xFF7FD6D3), Color(0xFF003738), Color(0xFF004F51), Color(0xFFC8EEEC), Color(0xFF0F1515), Color(0xFF192222))

@Composable
fun isDark(mode: ThemeMode, placeName: String = "ירושלים"): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SUNSET -> {
        // Day colors from sunrise to sunset in the chosen city, evening colors the rest of the time.
        val zone = java.time.ZoneId.systemDefault()
        val place = com.londkirs.mazkirut.util.Places.byName(placeName)
        val now = java.time.LocalDateTime.now()
        val rise = com.londkirs.mazkirut.util.Zmanim.sunrise(now.toLocalDate(), place, zone)
        val set = com.londkirs.mazkirut.util.Zmanim.sunset(now.toLocalDate(), place, zone)
        if (rise == null || set == null) isSystemInDarkTheme() else now.toLocalTime().let { it.isBefore(rise) || it.isAfter(set) }
    }
}

/** Typography is Material's default, in sp, so it follows the phone's font-size setting. */
@Composable
fun MazkirutTheme(mode: ThemeMode, content: @Composable () -> Unit) =
    MazkirutTheme(com.londkirs.mazkirut.data.model.AppSettings(themeMode = mode), content)

@Composable
fun MazkirutTheme(settings: com.londkirs.mazkirut.data.model.AppSettings, content: @Composable () -> Unit) {
    val dark = isDark(settings.themeMode, settings.placeName)
    val scheme = when (settings.look) {
        com.londkirs.mazkirut.data.model.Look.CALM -> if (dark) Dark else Light
        com.londkirs.mazkirut.data.model.Look.STONE -> if (dark) StoneDark else StoneLight
        com.londkirs.mazkirut.data.model.Look.SEA -> if (dark) SeaDark else SeaLight
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scaled = androidx.compose.ui.unit.Density(density.density * settings.uiScale.factor, density.fontScale)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides scaled) {
        MaterialTheme(colorScheme = scheme, shapes = AppShapes, content = content)
    }
}
