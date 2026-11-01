package com.musicconvert.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.musicconvert.data.model.ThemeColor

val ThemeColor.swatch: Color
    get() = when (this) {
        ThemeColor.ORANGE -> Color(0xFF8F4C00)
        ThemeColor.BLUE -> Color(0xFF225FA6)
        ThemeColor.GREEN -> Color(0xFF276B4E)
        ThemeColor.PURPLE -> Color(0xFF7150A0)
        ThemeColor.ROSE -> Color(0xFFA13D66)
    }

fun ThemeColor.colorScheme(dark: Boolean): ColorScheme {
    if (this == ThemeColor.ORANGE) return if (dark) DarkScheme else LightScheme
    val seed = swatch
    fun light(amount: Float) = lerp(Color.White, seed, amount)
    fun shade(amount: Float) = lerp(Color.Black, seed, amount)
    val base = if (dark) DarkScheme else LightScheme
    val primary = if (dark) light(0.40f) else seed
    val container = if (dark) shade(0.65f) else light(0.16f)
    val onContainer = if (dark) light(0.12f) else shade(0.35f)
    val background = if (dark) lerp(Color(0xFF121212), seed, 0.06f) else light(0.035f)
    val onSurface = if (dark) light(0.10f) else shade(0.28f)
    fun surface(amount: Float) = if (dark) lerp(Color(0xFF121212), seed, amount) else light(amount)
    return base.copy(
        primary = primary,
        onPrimary = if (dark) shade(0.35f) else Color.White,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        inversePrimary = if (dark) seed else light(0.40f),
        secondary = if (dark) light(0.35f) else lerp(seed, Color(0xFF555555), 0.45f),
        onSecondary = if (dark) shade(0.35f) else Color.White,
        secondaryContainer = container,
        onSecondaryContainer = onContainer,
        tertiary = primary,
        onTertiary = if (dark) shade(0.35f) else Color.White,
        tertiaryContainer = container,
        onTertiaryContainer = onContainer,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceTint = primary,
        surfaceVariant = surface(if (dark) 0.42f else 0.13f),
        onSurfaceVariant = if (dark) light(0.25f) else lerp(Color(0xFF444444), seed, 0.18f),
        outline = if (dark) light(0.50f) else lerp(Color(0xFF777777), seed, 0.20f),
        outlineVariant = if (dark) surface(0.50f) else light(0.25f),
        inverseSurface = if (dark) light(0.10f) else shade(0.45f),
        inverseOnSurface = if (dark) shade(0.35f) else light(0.06f),
        surfaceDim = if (dark) background else light(0.17f),
        surfaceBright = if (dark) surface(0.42f) else background,
        surfaceContainerLowest = if (dark) Color(0xFF0E0E0E) else Color.White,
        surfaceContainerLow = surface(if (dark) 0.15f else 0.055f),
        surfaceContainer = surface(if (dark) 0.21f else 0.08f),
        surfaceContainerHigh = surface(if (dark) 0.29f else 0.11f),
        surfaceContainerHighest = surface(if (dark) 0.37f else 0.14f),
    )
}

val LightScheme = lightColorScheme(
    primary = Color(0xFF8F4C00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCC2),
    onPrimaryContainer = Color(0xFF2E1500),
    secondary = Color(0xFF75584B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCB),
    onSecondaryContainer = Color(0xFF2B160C),
    tertiary = Color(0xFF616032),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E5AC),
    onTertiaryContainer = Color(0xFF1D1C00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFF4DED3),
    onSurfaceVariant = Color(0xFF52443C),
    outline = Color(0xFF85736B),
    outlineVariant = Color(0xFFD7C2B8),
    inverseSurface = Color(0xFF3A2E28),
    inverseOnSurface = Color(0xFFFFEDE5),
    inversePrimary = Color(0xFFFFB77A),
    surfaceDim = Color(0xFFE8D7CE),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1EA),
    surfaceContainer = Color(0xFFFCEAE1),
    surfaceContainerHigh = Color(0xFFF6E4DB),
    surfaceContainerHighest = Color(0xFFF0DED5),
)

val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFB77A),
    onPrimary = Color(0xFF4C2700),
    primaryContainer = Color(0xFF6D3A00),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFE5BFAF),
    onSecondary = Color(0xFF422B20),
    secondaryContainer = Color(0xFF5A4135),
    onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFCCC991),
    onTertiary = Color(0xFF32320A),
    tertiaryContainer = Color(0xFF494920),
    onTertiaryContainer = Color(0xFFE8E5AC),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF181210),
    onBackground = Color(0xFFEFE0D9),
    surface = Color(0xFF181210),
    onSurface = Color(0xFFEFE0D9),
    surfaceVariant = Color(0xFF52443C),
    onSurfaceVariant = Color(0xFFD7C2B8),
    outline = Color(0xFF9F8D84),
    outlineVariant = Color(0xFF52443C),
    inverseSurface = Color(0xFFEFE0D9),
    inverseOnSurface = Color(0xFF362A24),
    inversePrimary = Color(0xFF8F4C00),
    surfaceDim = Color(0xFF181210),
    surfaceBright = Color(0xFF40332D),
    surfaceContainerLowest = Color(0xFF120D0B),
    surfaceContainerLow = Color(0xFF211A17),
    surfaceContainer = Color(0xFF251E1B),
    surfaceContainerHigh = Color(0xFF302824),
    surfaceContainerHighest = Color(0xFF3B322E),
)
