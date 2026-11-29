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

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Typography is Material's default, in sp, so it follows the phone's font-size setting. */
@Composable
fun MazkirutTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDark(mode)) Dark else Light,
        shapes = AppShapes,
        content = content,
    )
}
