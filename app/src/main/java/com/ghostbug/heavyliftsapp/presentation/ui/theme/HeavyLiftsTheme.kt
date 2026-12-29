package com.ghostbug.heavyliftsapp.presentation.ui.theme

import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.ghostbug.heavyLifts.R

class HeavyLiftsPalette internal constructor(
    val Bg: Color,
    val BgElevated: Color,
    val BgChip: Color,
    val SurfaceHighest: Color,
    val Navy: Color,
    val NavyStrong: Color,
    val TextSecondary: Color,
    val TextMuted: Color,
    val Outline: Color,
    val Accent: Color,
    val AccentSoft: Color,
    val AccentMuted: Color,
    val OnAccentSoft: Color,
    val Success: Color,
    val SuccessSoft: Color,
    val InfoSoft: Color,
    val OnInfoSoft: Color,
    val Danger: Color,
    val DangerSoft: Color,
    val OnDanger: Color,
    val Reward: Color,
    val OnReward: Color,
    val Regression: Color,
    val RegressionSoft: Color,
    val Neutral: Color,
    val NeutralSoft: Color,
    val BorderSubtle: Color,
    val Scrim: Color,
    val isDark: Boolean = false,
    val ExerciseCard: Color = BgElevated,
    val CategoryTile: Color = AccentSoft,
    val RecordCard: Color = AccentSoft,
    val OnRecordCard: Color = Navy,
    val RecordGain: Color = Accent,
    val RecordExerciseName: Color = OnRecordCard,
) {
    val White = Color.White
    val TrophyBadge = Color(0xFFFFDA80)
    val TrophyIcon = Color(0xFF202631)
    val OnAccent = White
    val BgOverlay = BgElevated
    val NavBackground = BgElevated
    val Fg1 = Navy
    val Fg2 = TextSecondary
    val Fg3 = TextMuted
    val Fg4 = Outline
    val AccentStrong = Accent
    val OnSuccessSoft = Success
    val Info = NavyStrong
    val Green500 = Success
    val Red500 = Danger
    val BorderDefault = Outline
    val BorderStrong = TextSecondary
}

internal val LightPalette = HeavyLiftsPalette(
    Bg = Color(0xFFEDF3FC),
    BgElevated = Color.White,
    BgChip = Color(0xFFD6E5FF),
    SurfaceHighest = Color(0xFFD6E5FF),
    Navy = Color(0xFF102A50),
    NavyStrong = Color(0xFF102A50),
    TextSecondary = Color(0xFF52647C),
    TextMuted = Color(0xFF52647C),
    Outline = Color(0xFF5C7686),
    Accent = Color(0xFF1547BA),
    AccentSoft = Color(0xFFD6E5FF),
    AccentMuted = Color(0xFFA8D4F2),
    OnAccentSoft = Color(0xFF102A50),
    Success = Color(0xFF145638),
    SuccessSoft = Color(0xFF99F5CB),
    InfoSoft = Color(0xFFFFD8CF),
    OnInfoSoft = Color(0xFF54241D),
    Danger = Color(0xFFB3261E),
    DangerSoft = Color(0xFFFFD9DE),
    OnDanger = Color(0xFFFFFFFF),
    Reward = Color(0xFF8FBF1F),
    OnReward = Color(0xFF0D2233),
    Regression = Color(0xFF7A4300),
    RegressionSoft = Color(0xFFFCEBD0),
    Neutral = Color(0xFF52647C),
    NeutralSoft = Color(0xFFDCEEF9),
    BorderSubtle = Color(0xFFC3DEEA),
    Scrim = Color(0x660D2233),
)

internal val DarkPalette = HeavyLiftsPalette(
    Bg = Color(0xFF1C1E21),
    BgElevated = Color(0xFF31353C),
    BgChip = Color(0xFF3B414B),
    SurfaceHighest = Color(0xFF1C1E21),
    Navy = Color(0xFFF3F5F9),
    NavyStrong = Color(0xFF90B8F8),
    TextSecondary = Color(0xFFA9B0BD),
    TextMuted = Color(0xFFA9B0BD),
    Outline = Color(0xFF8893A4),
    Accent = Color(0xFF4A70C8),
    AccentSoft = Color(0xFF263752),
    AccentMuted = Color(0xFF41567A),
    OnAccentSoft = Color(0xFFC9DEFF),
    Success = Color(0xFFA2E8B8),
    SuccessSoft = Color(0xFF243D32),
    InfoSoft = Color(0xFF502E29),
    OnInfoSoft = Color(0xFFFFD8CF),
    Danger = Color(0xFFFFB4AB),
    DangerSoft = Color(0xFF54221F),
    OnDanger = Color(0xFF521713),
    Reward = Color(0xFFC6F25E),
    OnReward = Color(0xFF1C1E21),
    Regression = Color(0xFFF2B35E),
    RegressionSoft = Color(0xFF483522),
    Neutral = Color(0xFFA9B0BD),
    NeutralSoft = Color(0xFF3B414B),
    BorderSubtle = Color(0xFF495260),
    Scrim = Color(0x99000000),
    isDark = true,
    ExerciseCard = Color(0xFF272D37),
    CategoryTile = Color(0xFF21262F),
    RecordCard = Color(0xFF263D63),
    OnRecordCard = Color(0xFFF4F7FF),
    RecordGain = Color(0xFFF4F7FF),
    RecordExerciseName = Color(0xFFC5D9FC),
)

internal val LightBluePalette = HeavyLiftsPalette(
    Bg = Color(0xFFB9E5F9),
    BgElevated = Color(0xFFEEF8FE),
    BgChip = Color(0xFFD4ECFB),
    SurfaceHighest = Color(0xFFD4ECFB),
    Navy = Color(0xFF0D2233),
    NavyStrong = Color(0xFF102D46),
    TextSecondary = Color(0xFF4A6173),
    TextMuted = Color(0xFF4A6173),
    Outline = LightPalette.Outline,
    Accent = Color(0xFF1F43BE),
    AccentSoft = Color(0xFFD4ECFB),
    AccentMuted = LightPalette.AccentMuted,
    OnAccentSoft = Color(0xFF102D46),
    Success = LightPalette.Success,
    SuccessSoft = LightPalette.SuccessSoft,
    InfoSoft = LightPalette.InfoSoft,
    OnInfoSoft = LightPalette.OnInfoSoft,
    Danger = LightPalette.Danger,
    DangerSoft = LightPalette.DangerSoft,
    OnDanger = LightPalette.OnDanger,
    Reward = LightPalette.Reward,
    OnReward = LightPalette.OnReward,
    Regression = LightPalette.Regression,
    RegressionSoft = LightPalette.RegressionSoft,
    Neutral = Color(0xFF4A6173),
    NeutralSoft = LightPalette.NeutralSoft,
    BorderSubtle = LightPalette.BorderSubtle,
    Scrim = LightPalette.Scrim,
    RecordCard = DarkPalette.RecordCard,
    OnRecordCard = DarkPalette.OnRecordCard,
    RecordGain = DarkPalette.RecordGain,
    RecordExerciseName = DarkPalette.RecordExerciseName,
)

internal val LocalHeavyLiftsPalette = staticCompositionLocalOf { LightPalette }

val HeavyLiftsColors: HeavyLiftsPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalHeavyLiftsPalette.current

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val bricolageGrotesque = GoogleFont("Bricolage Grotesque")
private val dmSans = GoogleFont("DM Sans")

private fun variableFontFamily(
    @FontRes resource: Int,
    vararg axes: FontVariation.Setting,
): FontFamily = FontFamily(
    listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
    ).map { weight ->
        Font(
            resId = resource,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), *axes),
        )
    }
)

enum class AppFont(
    val Display: FontFamily,
    val Body: FontFamily,
    val RoundedDisplay: FontFamily = Display,
) {
    DEFAULT(
        Display = FontFamily(
            Font(googleFont = bricolageGrotesque, fontProvider = fontProvider, weight = FontWeight.Medium),
            Font(googleFont = bricolageGrotesque, fontProvider = fontProvider, weight = FontWeight.SemiBold),
            Font(googleFont = bricolageGrotesque, fontProvider = fontProvider, weight = FontWeight.Bold),
            Font(googleFont = bricolageGrotesque, fontProvider = fontProvider, weight = FontWeight.ExtraBold),
        ),
        Body = FontFamily(
            Font(googleFont = dmSans, fontProvider = fontProvider, weight = FontWeight.Normal),
            Font(googleFont = dmSans, fontProvider = fontProvider, weight = FontWeight.Medium),
            Font(googleFont = dmSans, fontProvider = fontProvider, weight = FontWeight.SemiBold),
            Font(googleFont = dmSans, fontProvider = fontProvider, weight = FontWeight.Bold),
        ),
    ),
    FLEX(
        Display = variableFontFamily(R.font.google_sans_flex),
        Body = variableFontFamily(R.font.genre_variable),
        RoundedDisplay = variableFontFamily(R.font.google_sans_flex, FontVariation.Setting("ROND", 100f)),
    ),
}

internal val LocalAppFont = staticCompositionLocalOf { AppFont.DEFAULT }

val HeavyLiftsType: AppFont
    @Composable
    @ReadOnlyComposable
    get() = LocalAppFont.current
