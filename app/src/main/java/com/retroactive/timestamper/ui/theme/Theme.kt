package com.retroactive.timestamper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Canvas = Color(0xFFF8F9FA)
val CardWhite = Color(0xFFFFFFFF)
val Border = Color(0xFFE5E7EB)
val Cobalt = Color(0xFF2563EB)
val CobaltSoft = Color(0xFFDBEAFE)
val Slate900 = Color(0xFF0F172A)
val Slate600 = Color(0xFF475569)
val Amber = Color(0xFFF59E0B)
val AmberSoft = Color(0xFFFEF3C7)
val Success = Color(0xFF16A34A)

private val LightColors = lightColorScheme(
    primary = Cobalt,
    onPrimary = Color.White,
    secondary = Cobalt,
    background = Canvas,
    surface = CardWhite,
    onBackground = Slate900,
    onSurface = Slate900,
    outline = Color(0xFF94A3B8),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Slate600,
    surfaceTint = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F9FA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE2E8F0),
)

@Composable
fun TimestamperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content,
    )
}
