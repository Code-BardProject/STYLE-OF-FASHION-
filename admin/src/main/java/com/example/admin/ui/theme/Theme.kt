package com.example.admin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KronaDarkColorScheme = darkColorScheme(
    primary = CreamInk,
    onPrimary = CharcoalBg,
    primaryContainer = SlateVariant,
    onPrimaryContainer = CreamInk,
    secondary = TerracottaGlow,
    onSecondary = CharcoalBg,
    secondaryContainer = Color(0xFF422318),
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = ChampagneGold,
    onTertiary = CharcoalBg,
    tertiaryContainer = Color(0xFF3A2E1B),
    onTertiaryContainer = Color(0xFFF6E3C3),
    background = CharcoalBg,
    onBackground = CreamInk,
    surface = EspressoSurface,
    onSurface = CreamInk,
    surfaceVariant = SlateVariant,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = Color(0xFF0E110F),
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = SlateVariant,
    surfaceContainerHigh = Color(0xFF2F3831),
    outline = DarkOutline,
    outlineVariant = Color(0xFF28302A),
    error = Color(0xFFF28B82),
    onError = CharcoalBg
)

private val KronaLightColorScheme = lightColorScheme(
    primary = ForestObsidian,
    onPrimary = AlabasterBg,
    primaryContainer = SandstoneVariant,
    onPrimaryContainer = ForestObsidian,
    secondary = TerracottaCognac,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E2DA),
    onSecondaryContainer = Color(0xFF5A210D),
    tertiary = BrushedBrass,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3EAD8),
    onTertiaryContainer = Color(0xFF473419),
    background = AlabasterBg,
    onBackground = ForestObsidian,
    surface = CardWhiteWarm,
    onSurface = ForestObsidian,
    surfaceVariant = LinenSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CardWhiteWarm,
    surfaceContainer = LinenSurface,
    surfaceContainerHigh = SandstoneVariant,
    outline = WarmOutline,
    outlineVariant = Color(0xFFE7E1D6),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorLightBg,
    onErrorContainer = ErrorCrimson
)

val KronaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KronaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KronaDarkColorScheme else KronaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KronaTypography,
        shapes = KronaShapes,
        content = content
    )
}
