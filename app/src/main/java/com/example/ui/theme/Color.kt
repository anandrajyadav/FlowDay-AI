package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Editorial Sunlit Palette
val WarmAlabaster = Color(0xFFF9F7F2)
val CrispIvory = Color(0xFFFFFFFF)
val SoftSand = Color(0xFFF1ECE3)
val WarmDivider = Color(0xFFE4DDD1)
val DeepSlateInk = Color(0xFF1A222B)
val MutedSlate = Color(0xFF5A6572)

val TerracottaPrimary = Color(0xFFD95D39)
val TerracottaContainer = Color(0xFFFDE9E2)
val OnTerracottaContainer = Color(0xFF5C1F0C)

val SlateSecondary = Color(0xFF2B3A4A)
val SlateSecondaryContainer = Color(0xFFE3EAF2)
val OnSlateSecondaryContainer = Color(0xFF152230)

// Dark Obsidian Studio Palette
val ObsidianCanvas = Color(0xFF111519)
val GraphiteSurface = Color(0xFF1A2027)
val ElevatedSlate = Color(0xFF232B34)
val DarkDivider = Color(0xFF2F3945)
val CloudInk = Color(0xFFF3F5F7)
val MistMuted = Color(0xFFA0ACB9)

val LuminousCoral = Color(0xFFFF8A65)
val CoralDarkContainer = Color(0xFF4A2115)
val OnCoralDarkContainer = Color(0xFFFFDDD2)

val MistSecondary = Color(0xFF9FB4CC)
val MistSecondaryContainer = Color(0xFF253445)
val OnMistSecondaryContainer = Color(0xFFD9E6F5)

@Immutable
data class FlowDayExtendedColors(
    val deepWorkAccent: Color,
    val deepWorkContainer: Color,
    val healthAccent: Color,
    val healthContainer: Color,
    val errandsAccent: Color,
    val errandsContainer: Color,
    val restAccent: Color,
    val restContainer: Color,
    val energyHigh: Color,
    val energyMedium: Color,
    val energyLow: Color,
    val warningAmberAccent: Color,
    val warningAmberContainer: Color,
    val warningAmberOnContainer: Color,
    val dangerRedAccent: Color,
    val dangerRedContainer: Color,
    val dangerRedOnContainer: Color,
    val successGreen: Color,
    val timelineRail: Color,
    val cardBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

val LightFlowDayExtendedColors = FlowDayExtendedColors(
    deepWorkAccent = Color(0xFF3B4CCA),
    deepWorkContainer = Color(0xFFEEF0FD),
    healthAccent = Color(0xFF1B8A63),
    healthContainer = Color(0xFFE6F6F0),
    errandsAccent = Color(0xFFC47312),
    errandsContainer = Color(0xFFFDF3E1),
    restAccent = Color(0xFF7B4E96),
    restContainer = Color(0xFFF4ECF9),
    energyHigh = Color(0xFFD95D39),
    energyMedium = Color(0xFFC47312),
    energyLow = Color(0xFF4A7C8C),
    warningAmberAccent = Color(0xFFB45309),
    warningAmberContainer = Color(0xFFFEF3C7),
    warningAmberOnContainer = Color(0xFF78350F),
    dangerRedAccent = Color(0xFFB91C1C),
    dangerRedContainer = Color(0xFFFEE2E2),
    dangerRedOnContainer = Color(0xFF7F1D1D),
    successGreen = Color(0xFF15803D),
    timelineRail = Color(0xFFD9D2C5),
    cardBorder = Color(0xFFE7E0D4),
    heroGradientStart = Color(0xFFFFFBF4),
    heroGradientEnd = Color(0xFFF4EDE1)
)

val DarkFlowDayExtendedColors = FlowDayExtendedColors(
    deepWorkAccent = Color(0xFF8C9BFF),
    deepWorkContainer = Color(0xFF1E2448),
    healthAccent = Color(0xFF4ADEA8),
    healthContainer = Color(0xFF14352A),
    errandsAccent = Color(0xFFFBBF54),
    errandsContainer = Color(0xFF3D2B10),
    restAccent = Color(0xFFD0A3EB),
    restContainer = Color(0xFF321E3E),
    energyHigh = Color(0xFFFF8A65),
    energyMedium = Color(0xFFFBBF54),
    energyLow = Color(0xFF7EC4D8),
    warningAmberAccent = Color(0xFFFBBF24),
    warningAmberContainer = Color(0xFF3D2B0D),
    warningAmberOnContainer = Color(0xFFFDE68A),
    dangerRedAccent = Color(0xFFF87171),
    dangerRedContainer = Color(0xFF3F1616),
    dangerRedOnContainer = Color(0xFFFECACA),
    successGreen = Color(0xFF4ADE80),
    timelineRail = Color(0xFF35404D),
    cardBorder = Color(0xFF2D3743),
    heroGradientStart = Color(0xFF181F26),
    heroGradientEnd = Color(0xFF12171D)
)

val LocalFlowDayColors = staticCompositionLocalOf { LightFlowDayExtendedColors }
