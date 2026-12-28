package com.ghostbug.heavyliftsapp.presentation.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun HeavyLiftsPalette.toColorScheme() =
    (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = Accent,
        onPrimary = OnAccent,
        primaryContainer = AccentSoft,
        onPrimaryContainer = OnAccentSoft,
        inversePrimary = if (isDark) LightPalette.Accent else DarkPalette.NavyStrong,
        secondary = BgChip,
        onSecondary = Fg1,
        secondaryContainer = BgChip,
        onSecondaryContainer = Fg1,
        tertiary = Reward,
        onTertiary = OnReward,
        tertiaryContainer = InfoSoft,
        onTertiaryContainer = OnInfoSoft,
        background = Bg,
        onBackground = Fg1,
        surface = Bg,
        onSurface = Fg1,
        surfaceTint = Accent,
        surfaceContainerLowest = Bg,
        surfaceContainerLow = BgElevated,
        surfaceContainer = BgElevated,
        surfaceContainerHigh = BgChip,
        surfaceContainerHighest = SurfaceHighest,
        surfaceBright = BgElevated,
        surfaceDim = Bg,
        surfaceVariant = BgChip,
        onSurfaceVariant = Fg2,
        inverseSurface = if (isDark) LightPalette.BgElevated else DarkPalette.BgElevated,
        inverseOnSurface = if (isDark) LightPalette.Fg1 else DarkPalette.Fg1,
        error = Danger,
        onError = OnDanger,
        errorContainer = DangerSoft,
        onErrorContainer = Danger,
        outline = BorderDefault,
        outlineVariant = BorderSubtle,
        scrim = Scrim,
    )

private fun typeStyle(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

private val HeavyLiftsTypography = Typography(
    displayLarge = typeStyle(HeavyLiftsType.Display, FontWeight.ExtraBold, 56, 60, -1f),
    displayMedium = typeStyle(HeavyLiftsType.Display, FontWeight.Bold, 48, 54, -0.5f),
    displaySmall = typeStyle(HeavyLiftsType.Display, FontWeight.Bold, 40, 46),
    headlineLarge = typeStyle(HeavyLiftsType.Display, FontWeight.Bold, 32, 38),
    headlineMedium = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 28, 34),
    headlineSmall = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 24, 30),
    titleLarge = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 22, 28),
    titleMedium = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 18, 24),
    titleSmall = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 16, 22),
    bodyLarge = typeStyle(HeavyLiftsType.Body, FontWeight.Normal, 16, 24),
    bodyMedium = typeStyle(HeavyLiftsType.Body, FontWeight.Normal, 14, 20),
    bodySmall = typeStyle(HeavyLiftsType.Body, FontWeight.Normal, 12, 18),
    labelLarge = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 16, 22),
    labelMedium = typeStyle(HeavyLiftsType.Body, FontWeight.SemiBold, 14, 20),
    labelSmall = typeStyle(HeavyLiftsType.Display, FontWeight.SemiBold, 12, 16, 0.3f)
)

private val HeavyLiftsShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun Demo103Theme(darkMode: Boolean = false, content: @Composable () -> Unit) {
    Demo103Theme(palette = if (darkMode) DarkPalette else LightPalette, content = content)
}

@Composable
internal fun Demo103Theme(palette: HeavyLiftsPalette, content: @Composable () -> Unit) {
    val scheme = remember(palette) { palette.toColorScheme() }
    CompositionLocalProvider(
        LocalHeavyLiftsPalette provides palette,
        LocalRippleConfiguration provides null,
    ) {
        MaterialTheme(
            motionScheme = MotionScheme.expressive(),
            colorScheme = scheme,
            typography = HeavyLiftsTypography,
            shapes = HeavyLiftsShapes,
            content = content,
        )
    }
}
