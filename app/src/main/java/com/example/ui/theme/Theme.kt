package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FlowDayLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SlateSecondary,
    onSecondary = Color.White,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = OnSlateSecondaryContainer,
    background = WarmAlabaster,
    onBackground = DeepSlateInk,
    surface = CrispIvory,
    onSurface = DeepSlateInk,
    surfaceVariant = SoftSand,
    onSurfaceVariant = MutedSlate,
    outline = WarmDivider,
    outlineVariant = WarmDivider,
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val FlowDayDarkColorScheme = darkColorScheme(
    primary = LuminousCoral,
    onPrimary = Color(0xFF2B1007),
    primaryContainer = CoralDarkContainer,
    onPrimaryContainer = OnCoralDarkContainer,
    secondary = MistSecondary,
    onSecondary = Color(0xFF101D2B),
    secondaryContainer = MistSecondaryContainer,
    onSecondaryContainer = OnMistSecondaryContainer,
    background = ObsidianCanvas,
    onBackground = CloudInk,
    surface = GraphiteSurface,
    onSurface = CloudInk,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MistMuted,
    outline = DarkDivider,
    outlineVariant = DarkDivider,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3F1616),
    onErrorContainer = Color(0xFFFECACA)
)

private val FlowDayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FlowDayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FlowDayDarkColorScheme else FlowDayLightColorScheme
    val extendedColors = if (darkTheme) DarkFlowDayExtendedColors else LightFlowDayExtendedColors

    CompositionLocalProvider(LocalFlowDayColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FlowDayTypography,
            shapes = FlowDayShapes,
            content = content
        )
    }
}
