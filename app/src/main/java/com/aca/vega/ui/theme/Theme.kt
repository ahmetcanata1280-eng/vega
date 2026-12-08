package com.aca.vega.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.aca.vega.domain.model.ThemePreference

object VegaColors {
    // Acik Tema - Sicak Kagit / Tas / Murekkep / Ada Cayi
    val LightBackground = Color(0xFFF7F4EE)
    val LightSurface = Color(0xFFEFEAE0)
    val LightSurfaceElevated = Color(0xFFE6DFD2)
    val LightSurfaceBright = Color(0xFFFCFBF8)
    val LightTextPrimary = Color(0xFF22201D)
    val LightTextSecondary = Color(0xFF5D574E)
    val LightTextMuted = Color(0xFF8A8377)
    val LightAccent = Color(0xFF5A6B5C)
    val LightAccentContainer = Color(0xFFDCE3DC)
    val LightOnAccentContainer = Color(0xFF1F2B21)
    val LightSecondary = Color(0xFF826C56)
    val LightSecondaryContainer = Color(0xFFE8DFD3)
    val LightOnSecondaryContainer = Color(0xFF2E2318)
    val LightTertiary = Color(0xFF6B655B)
    val LightOutline = Color(0xFFCBC4B6)
    val LightOutlineSubtle = Color(0xFFDFD9CD)
    val LightError = Color(0xFF9E3F39)
    val LightErrorContainer = Color(0xFFF5DDD9)

    // Koyu Tema - Yumusak Komur / Gece / Sakin Ada Cayi
    val DarkBackground = Color(0xFF070A12)
    val DarkSurface = Color(0xFF0F1422)
    val DarkSurfaceElevated = Color(0xFF171E31)
    val DarkSurfaceBright = Color(0xFF202942)
    val DarkTextPrimary = Color(0xFFF2F5FF)
    val DarkTextSecondary = Color(0xFFA6B2CC)
    val DarkTextMuted = Color(0xFF6B7794)
    val DarkAccent = Color(0xFF7C8CFF)
    val DarkAccentContainer = Color(0xFF1E2647)
    val DarkOnAccentContainer = Color(0xFFDCE2FF)
    val DarkSecondary = Color(0xFF38BDF8)
    val DarkSecondaryContainer = Color(0xFF112A3E)
    val DarkOnSecondaryContainer = Color(0xFFC8EEFF)
    val DarkTertiary = Color(0xFFC084FC)
    val DarkOutline = Color(0xFF2A3450)
    val DarkOutlineSubtle = Color(0xFF192136)
    val DarkError = Color(0xFFD97B73)
    val DarkErrorContainer = Color(0xFF4A2522)

    // Diff & Onizleme (Sakin Editoryal Tonlar)
    val DiffAddedBgLight = Color(0xFFDCE8DC)
    val DiffAddedTextLight = Color(0xFF234227)
    val DiffRemovedBgLight = Color(0xFFF0D9D6)
    val DiffRemovedTextLight = Color(0xFF5C221D)

    val DiffAddedBgDark = Color(0xFF213325)
    val DiffAddedTextDark = Color(0xFFB4D4BA)
    val DiffRemovedBgDark = Color(0xFF3B2220)
    val DiffRemovedTextDark = Color(0xFFE5AFA9)

    // 3D Uzay Sakin Gok Cismi & Sektor Tonlari (Neon yok)
    val SpacePlanetRingLight = Color(0xFF7A6D5D)
    val SpacePlanetRingDark = Color(0xFF93C5FD)
    val SpaceBridgeLight = Color(0x665A6B5C)
    val SpaceBridgeDark = Color(0x667C8CFF)
    val SpaceGhostAccent = Color(0xFFFBBF24)

    val EditorialSectorPalette = listOf(
        "#5A6B5C", // Ada Cayi
        "#8C6D53", // Sicak Toprak
        "#64727A", // Arduvaz Gri-Mavi
        "#8F5B52", // Kiremit / Terracotta
        "#787154", // Zeytin Dali
        "#6B5E6E", // Soluk Murdum / Lavanta Kulu
        "#5C736B", // Cam Yesili
        "#947B57"  // Kehribar Kumu
    )

    fun parseHexOrDefault(hex: String?, defaultColor: Color): Color {
        if (hex.isNullOrBlank()) return defaultColor
        return try {
            val cleaned = hex.trim().removePrefix("#")
            val longVal = when (cleaned.length) {
                6 -> ("FF$cleaned").toLong(16)
                8 -> cleaned.toLong(16)
                else -> return defaultColor
            }
            Color(longVal)
        } catch (_: Exception) {
            defaultColor
        }
    }
}

private val VegaLightColorScheme = lightColorScheme(
    primary = VegaColors.LightAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = VegaColors.LightAccentContainer,
    onPrimaryContainer = VegaColors.LightOnAccentContainer,
    secondary = VegaColors.LightSecondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VegaColors.LightSecondaryContainer,
    onSecondaryContainer = VegaColors.LightOnSecondaryContainer,
    tertiary = VegaColors.LightTertiary,
    onTertiary = Color(0xFFFFFFFF),
    background = VegaColors.LightBackground,
    onBackground = VegaColors.LightTextPrimary,
    surface = VegaColors.LightSurface,
    onSurface = VegaColors.LightTextPrimary,
    surfaceVariant = VegaColors.LightSurfaceElevated,
    onSurfaceVariant = VegaColors.LightTextSecondary,
    surfaceContainerLowest = VegaColors.LightSurfaceBright,
    surfaceContainerLow = VegaColors.LightBackground,
    surfaceContainer = VegaColors.LightSurface,
    surfaceContainerHigh = VegaColors.LightSurfaceElevated,
    surfaceContainerHighest = VegaColors.LightOutlineSubtle,
    outline = VegaColors.LightOutline,
    outlineVariant = VegaColors.LightOutlineSubtle,
    error = VegaColors.LightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = VegaColors.LightErrorContainer,
    onErrorContainer = Color(0xFF3B100D)
)

private val VegaDarkColorScheme = darkColorScheme(
    primary = VegaColors.DarkAccent,
    onPrimary = Color(0xFF132018),
    primaryContainer = VegaColors.DarkAccentContainer,
    onPrimaryContainer = VegaColors.DarkOnAccentContainer,
    secondary = VegaColors.DarkSecondary,
    onSecondary = Color(0xFF241B12),
    secondaryContainer = VegaColors.DarkSecondaryContainer,
    onSecondaryContainer = VegaColors.DarkOnSecondaryContainer,
    tertiary = VegaColors.DarkTertiary,
    onTertiary = Color(0xFF1F1D19),
    background = VegaColors.DarkBackground,
    onBackground = VegaColors.DarkTextPrimary,
    surface = VegaColors.DarkSurface,
    onSurface = VegaColors.DarkTextPrimary,
    surfaceVariant = VegaColors.DarkSurfaceElevated,
    onSurfaceVariant = VegaColors.DarkTextSecondary,
    surfaceContainerLowest = VegaColors.DarkBackground,
    surfaceContainerLow = VegaColors.DarkSurface,
    surfaceContainer = VegaColors.DarkSurfaceElevated,
    surfaceContainerHigh = VegaColors.DarkSurfaceBright,
    surfaceContainerHighest = VegaColors.DarkOutline,
    outline = VegaColors.DarkOutline,
    outlineVariant = VegaColors.DarkOutlineSubtle,
    error = VegaColors.DarkError,
    onError = Color(0xFF2E0D0A),
    errorContainer = VegaColors.DarkErrorContainer,
    onErrorContainer = Color(0xFFF5D2CE)
)

val VegaEditorialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 38.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

object VegaTextStyles {
    val BookReadingTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    )

    val BookReadingBody = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 29.sp,
        letterSpacing = 0.15.sp
    )

    val CodeBlock = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
}

val VegaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun isVegaDarkTheme(themePreference: ThemePreference = ThemePreference.SYSTEM): Boolean {
    return when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun VegaTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = isVegaDarkTheme(themePreference)
    val colorScheme = if (darkTheme) VegaDarkColorScheme else VegaLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VegaEditorialTypography,
        shapes = VegaShapes,
        content = content
    )
}