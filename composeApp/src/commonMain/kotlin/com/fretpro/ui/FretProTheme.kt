package com.fretpro.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

private val FretProColors = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    primaryContainer = LimeDark,
    onPrimaryContainer = Lime,
    background = Charcoal,
    onBackground = Cream,
    surface = Panel,
    onSurface = Cream,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = Muted,
    outline = Color(0xFF454A43),
)

@Composable
fun FretProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FretProColors,
        content = content,
    )
}
