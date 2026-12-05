package io.appfactory.solararc.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Observatory Midnight (Dark Theme)
private val ObsidianNight = Color(0xFF0B1020)
private val ObservatorySlate = Color(0xFF11182C)
private val ObservatorySurfaceVar = Color(0xFF1A233D)
private val ObservatoryElevated = Color(0xFF202B48)
private val MoltenSolarGold = Color(0xFFF59E0B)
private val DarkAmberContainer = Color(0xFF4A3000)
private val WarmGoldText = Color(0xFFFDE68A)
private val TwilightCoral = Color(0xFFFB7185)
private val DarkCoralContainer = Color(0xFF4C1121)
private val SoftCoralText = Color(0xFFFECDD3)
private val BlueHourSky = Color(0xFF93C5FD)
private val SlateBlueContainer = Color(0xFF1E293B)
private val CrispStarWhite = Color(0xFFF1F5F9)
private val CoolStarMuted = Color(0xFFCBD5E1)
private val DarkHairline = Color(0xFF334155)

// Parchment Star-Chart (Light Theme)
private val StarChartParchment = Color(0xFFFBF8F1)
private val WarmChartPaper = Color(0xFFF5EFE2)
private val ChartBorderSurface = Color(0xFFEAE1CE)
private val BurnishedAmber = Color(0xFF92400E)
private val PaleSunContainer = Color(0xFFFEF3C7)
private val DeepUmberText = Color(0xFF451A03)
private val DawnCrimson = Color(0xFFBE123C)
private val PaleRoseContainer = Color(0xFFFFE4E6)
private val DeepRoseText = Color(0xFF4C0519)
private val TwilightCobalt = Color(0xFF1E40AF)
private val PaleBlueContainer = Color(0xFFDBEAFE)
private val DeepCobaltText = Color(0xFF1E3A8A)
private val InkCharcoal = Color(0xFF111827)
private val InkMuted = Color(0xFF475569)
private val ParchmentOutline = Color(0xFFCBD5E1)

val ObservatoryDarkColors =
    darkColorScheme(
        primary = MoltenSolarGold,
        onPrimary = Color(0xFF1F1300),
        primaryContainer = DarkAmberContainer,
        onPrimaryContainer = WarmGoldText,
        secondary = TwilightCoral,
        onSecondary = Color(0xFF3B0714),
        secondaryContainer = DarkCoralContainer,
        onSecondaryContainer = SoftCoralText,
        tertiary = BlueHourSky,
        onTertiary = Color(0xFF082F49),
        tertiaryContainer = SlateBlueContainer,
        onTertiaryContainer = Color(0xFFE2E8F0),
        background = ObsidianNight,
        onBackground = CrispStarWhite,
        surface = ObservatorySlate,
        onSurface = CrispStarWhite,
        surfaceVariant = ObservatorySurfaceVar,
        onSurfaceVariant = CoolStarMuted,
        surfaceContainerHigh = ObservatoryElevated,
        outline = DarkHairline,
        outlineVariant = Color(0xFF233050),
    )

val ParchmentLightColors =
    lightColorScheme(
        primary = BurnishedAmber,
        onPrimary = Color.White,
        primaryContainer = PaleSunContainer,
        onPrimaryContainer = DeepUmberText,
        secondary = DawnCrimson,
        onSecondary = Color.White,
        secondaryContainer = PaleRoseContainer,
        onSecondaryContainer = DeepRoseText,
        tertiary = TwilightCobalt,
        onTertiary = Color.White,
        tertiaryContainer = PaleBlueContainer,
        onTertiaryContainer = DeepCobaltText,
        background = StarChartParchment,
        onBackground = InkCharcoal,
        surface = WarmChartPaper,
        onSurface = InkCharcoal,
        surfaceVariant = ChartBorderSurface,
        onSurfaceVariant = InkMuted,
        surfaceContainerHigh = Color(0xFFE2D7C0),
        outline = ParchmentOutline,
        outlineVariant = Color(0xFFE2D8C5),
    )

@Immutable
data class SolarArcExtras(
    val solarGold: Color,
    val solarGoldText: Color,
    val goldenHourBand: Color,
    val blueHourBand: Color,
    val twilightCoral: Color,
    val lunarSilver: Color,
    val compassBrass: Color,
    val horizonGrid: Color,
    val nightSkyTint: Color,
)

val DarkSolarExtras =
    SolarArcExtras(
        solarGold = Color(0xFFF59E0B),
        solarGoldText = Color(0xFFF59E0B),
        goldenHourBand = Color(0x40FBBF24),
        blueHourBand = Color(0x3D60A5FA),
        twilightCoral = Color(0xFFFB7185),
        lunarSilver = Color(0xFF94A3B8),
        compassBrass = Color(0xFFD97706),
        horizonGrid = Color(0xFF334155),
        nightSkyTint = Color(0xFF070B16),
    )

val LightSolarExtras =
    SolarArcExtras(
        solarGold = Color(0xFFB45309),
        solarGoldText = Color(0xFF92400E),
        goldenHourBand = Color(0x38F59E0B),
        blueHourBand = Color(0x333B82F6),
        twilightCoral = Color(0xFFBE123C),
        lunarSilver = Color(0xFF64748B),
        compassBrass = Color(0xFF92400E),
        horizonGrid = Color(0xFFCBD5E1),
        nightSkyTint = Color(0xFFE9E2D0),
    )

val LocalSolarArcExtras = staticCompositionLocalOf { DarkSolarExtras }
