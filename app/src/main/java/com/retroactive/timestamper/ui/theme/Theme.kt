package com.retroactive.timestamper.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.retroactive.timestamper.domain.ThemeMode
import com.retroactive.timestamper.domain.ThemePreference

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

data class StudioColors(
    val canvas: Color,
    val card: Color,
    val border: Color,
    val cobalt: Color,
    val cobaltSoft: Color,
    val text: Color,
    val muted: Color,
    val amber: Color,
    val amberSoft: Color,
    val success: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningBorder: Color,
    val placeholder: Color,
    val onCobalt: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedBorder: Color,
    val switchUncheckedThumb: Color,
    val navBar: Color,
)

val LightStudioColors = StudioColors(
    canvas = Canvas,
    card = CardWhite,
    border = Border,
    cobalt = Cobalt,
    cobaltSoft = CobaltSoft,
    text = Slate900,
    muted = Slate600,
    amber = Amber,
    amberSoft = AmberSoft,
    success = Success,
    warningContainer = AmberSoft,
    onWarningContainer = Color(0xFF92400E),
    warningBorder = Amber.copy(alpha = 0.35f),
    placeholder = Color(0xFFE2E8F0),
    onCobalt = Color.White,
    switchUncheckedTrack = Color(0xFFE2E8F0),
    switchUncheckedBorder = Color(0xFF94A3B8),
    switchUncheckedThumb = Color.White,
    navBar = Color.White,
)

val DarkStudioColors = StudioColors(
    canvas = Color(0xFF0B1220),
    card = Color(0xFF162033),
    border = Color(0xFF334155),
    cobalt = Color(0xFF3B82F6),
    cobaltSoft = Color(0xFF1E3A5F),
    text = Color(0xFFF8FAFC),
    muted = Color(0xFF94A3B8),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF3F2E0A),
    success = Color(0xFF22C55E),
    warningContainer = Color(0xFF3F2E0A),
    onWarningContainer = Color(0xFFFDE68A),
    warningBorder = Color(0xFFFBBF24).copy(alpha = 0.45f),
    placeholder = Color(0xFF1E293B),
    onCobalt = Color.White,
    switchUncheckedTrack = Color(0xFF334155),
    switchUncheckedBorder = Color(0xFF94A3B8),
    switchUncheckedThumb = Color(0xFFF8FAFC),
    navBar = Color(0xFF111827),
)

val LocalStudioColors = staticCompositionLocalOf { LightStudioColors }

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

private val DarkColors = darkColorScheme(
    primary = DarkStudioColors.cobalt,
    onPrimary = Color.White,
    secondary = DarkStudioColors.cobalt,
    background = DarkStudioColors.canvas,
    surface = DarkStudioColors.card,
    onBackground = DarkStudioColors.text,
    onSurface = DarkStudioColors.text,
    outline = Color(0xFF64748B),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = DarkStudioColors.muted,
    surfaceTint = DarkStudioColors.card,
    surfaceContainerLowest = Color(0xFF0B1220),
    surfaceContainerLow = Color(0xFF111827),
    surfaceContainer = DarkStudioColors.card,
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF334155),
)

@Composable
fun studioColors(): StudioColors = LocalStudioColors.current

@Composable
fun TimestamperTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = ThemePreference.isDark(themeMode, isSystemInDarkTheme())
    val studio = if (dark) DarkStudioColors else LightStudioColors
    CompositionLocalProvider(LocalStudioColors provides studio) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            content = content,
        )
    }
}
