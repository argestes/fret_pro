package com.fretpro.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ink = Color(0xFF101110)
val Charcoal = Color(0xFF181A18)
val Panel = Color(0xFF20231F)
val PanelRaised = Color(0xFF282C27)
val Cream = Color(0xFFF1ECDD)
val Muted = Color(0xFFA7ADA3)
val Lime = Color(0xFFB8F45D)
val LimeDark = Color(0xFF263916)
val Steel = Color(0xFF7F8B7D)
val Sky = Color(0xFF7EB6E8)
val SkyDark = Color(0xFF1C2E3F)

/**
 * The full Material 3 dark scheme, built by hand from the lime seed.
 * Every color role has a value, so stock M3 components look right without overrides.
 * Surfaces step up in lightness: lowest (the window) to highest (menus, raised chips).
 */
private val FretProColors = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF1F3700),
    primaryContainer = LimeDark,
    onPrimaryContainer = Color(0xFFD3FF9A),
    inversePrimary = Color(0xFF3D6A00),
    secondary = Color(0xFFBFCBAD),
    onSecondary = Color(0xFF2A331F),
    secondaryContainer = Color(0xFF3A4430),
    onSecondaryContainer = Color(0xFFDBE7C8),
    tertiary = Sky,
    onTertiary = Color(0xFF00325A),
    tertiaryContainer = SkyDark,
    onTertiaryContainer = Color(0xFFCFE5FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Charcoal,
    onBackground = Cream,
    surface = Charcoal,
    onSurface = Cream,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = Muted,
    surfaceTint = Lime,
    inverseSurface = Cream,
    inverseOnSurface = Charcoal,
    outline = Color(0xFF8A9184),
    outlineVariant = Color(0xFF454A43),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF363935),
    surfaceDim = Ink,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Color(0xFF1C1E1B),
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelRaised,
    surfaceContainerHighest = Color(0xFF323630),
)

private val FretProShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FretProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FretProColors,
        shapes = FretProShapes,
        content = content,
    )
}
