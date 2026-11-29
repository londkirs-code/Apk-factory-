package com.londkirs.barcodia.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.londkirs.barcodia.data.ThemeMode

private val Blue = Color(0xFF1F6FEB)
private val BlueDark = Color(0xFF0A3FA8)
private val Mint = Color(0xFF12B886)

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF001A43),
    secondary = Color(0xFF4F5B73),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F4),
    onSecondaryContainer = Color(0xFF151C2B),
    tertiary = Color(0xFF0B8A65),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC9F5E3),
    onTertiaryContainer = Color(0xFF002117),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF171B22),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF171B22),
    surfaceVariant = Color(0xFFE3E7EF),
    onSurfaceVariant = Color(0xFF444A56),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F4F9),
    surfaceContainer = Color(0xFFECEFF5),
    surfaceContainerHigh = Color(0xFFE6E9F0),
    surfaceContainerHighest = Color(0xFFE0E3EA),
    outline = Color(0xFF747A87),
    outlineVariant = Color(0xFFC6CAD4),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAFC6FF),
    onPrimary = Color(0xFF002D6C),
    primaryContainer = BlueDark,
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFBEC7DB),
    onSecondary = Color(0xFF283141),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F6),
    tertiary = Color(0xFF6CDBB1),
    onTertiary = Color(0xFF003828),
    tertiaryContainer = Color(0xFF00513B),
    onTertiaryContainer = Color(0xFF8AF8CC),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF0F1115),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF424753),
    onSurfaceVariant = Color(0xFFC3C6D2),
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = Color(0xFF171A1F),
    surfaceContainer = Color(0xFF1C1F25),
    surfaceContainerHigh = Color(0xFF262A30),
    surfaceContainerHighest = Color(0xFF31353B),
    outline = Color(0xFF8D919C),
    outlineVariant = Color(0xFF424753),
)

val ScanAccent = Mint

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun appTypography(): Typography {
    val base = Typography()
    return base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(lineHeight = 26.sp),
        bodyMedium = base.bodyMedium.copy(lineHeight = 22.sp),
    )
}

val MonoStyle = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BarcodiaTheme(mode: ThemeMode, dynamic: Boolean, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, typography = appTypography(), shapes = AppShapes) {
        // The whole interface is Hebrew: always lay it out right-to-left.
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            androidx.compose.material3.LocalRippleConfiguration provides androidx.compose.material3.RippleConfiguration(
                rippleAlpha = androidx.compose.material.ripple.RippleAlpha(
                    draggedAlpha = 0.16f, focusedAlpha = 0.32f, hoveredAlpha = 0.08f, pressedAlpha = 0.14f,
                ),
            ),
        ) {
            content()
        }
    }
}

fun isDarkScheme(c: Color) = (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) < 0.5f
