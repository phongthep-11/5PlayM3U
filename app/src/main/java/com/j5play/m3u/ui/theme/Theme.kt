package com.j5play.m3u.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Unified OEM EV Cockpit Palette supporting:
 * - Frost-Pearl Light OEM (default): crisp white cards on #EEF2F7 pearl canvas, cobalt/emerald/gold accents
 * - Obsidian Dark OEM (toggleable): deep automotive night-cabin glass surfaces
 */
@Immutable
data class J5Palette(
    val isLight: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val borderSubtle: Color,
    val borderHighlight: Color,
    val accent: Color,
    val blue: Color,
    val blueDark: Color,
    val indigo: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberDark: Color,
    val rose: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val trackBg: Color,
    val headerBg: Color,
    val headerPillTrack: Color,
    val activePillBg: Color,
    val activePillText: Color,
    val activeTintBg: Color,
    val divider: Color,
    val overlayScrim: Color,
    val toastBg: Color,
    val toastText: Color
)

val J5LightPalette = J5Palette(
    isLight = true,
    bg = Color(0xFFEEF2F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF4F7FB),
    surfaceHigh = Color(0xFFE7EDF6),
    borderSubtle = Color(0xFFDCE3EE),
    borderHighlight = Color(0xFF93C5FD),
    accent = Color(0xFF2563EB),
    blue = Color(0xFF2563EB),
    blueDark = Color(0xFF1D4ED8),
    indigo = Color(0xFF4F46E5),
    emerald = Color(0xFF16A34A),
    emeraldSoft = Color(0xFFE7F8EE),
    amber = Color(0xFFD97706),
    amberDark = Color(0xFFB45309),
    rose = Color(0xFFE11D48),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    trackBg = Color(0xFFE2E8F0),
    headerBg = Color(0xFFFFFFFF),
    headerPillTrack = Color(0xFFEEF2F7),
    activePillBg = Color(0xFF2563EB),
    activePillText = Color(0xFFFFFFFF),
    activeTintBg = Color(0xFFEFF6FF),
    divider = Color(0xFFE2E8F0),
    overlayScrim = Color(0x8A0F172A),
    toastBg = Color(0xF50F172A),
    toastText = Color(0xFFFFFFFF)
)

val J5DarkPalette = J5Palette(
    isLight = false,
    bg = Color(0xFF06090F),
    surface = Color(0xFF0E1420),
    surfaceElevated = Color(0xFF141C2B),
    surfaceHigh = Color(0xFF1B263B),
    borderSubtle = Color(0x18FFFFFF),
    borderHighlight = Color(0x3838BDF8),
    accent = Color(0xFF38BDF8),
    blue = Color(0xFF60A5FA),
    blueDark = Color(0xFF2563EB),
    indigo = Color(0xFF6366F1),
    emerald = Color(0xFF10B981),
    emeraldSoft = Color(0x2610B981),
    amber = Color(0xFFF59E0B),
    amberDark = Color(0xFFB45309),
    rose = Color(0xFFF43F5E),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    trackBg = Color(0xFF1E2D45),
    headerBg = Color(0xFF0B101B),
    headerPillTrack = Color(0xFF171F2E),
    activePillBg = Color(0xFF2563EB),
    activePillText = Color(0xFFFFFFFF),
    activeTintBg = Color(0xFF10283E),
    divider = Color(0x14FFFFFF),
    overlayScrim = Color(0xCC04070D),
    toastBg = Color(0xF015243A),
    toastText = Color(0xFFFFFFFF)
)

val LocalJ5Palette = staticCompositionLocalOf { J5LightPalette }

// Reactive semantic color tokens — automatically reflect OEM Frost-Pearl Light or Obsidian Dark
val EvBgDeep: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.bg
val EvSurface: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.surface
val EvSurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.surfaceElevated
val EvSurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.surfaceHigh
val EvBorderSubtle: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.borderSubtle
val EvBorderHighlight: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.borderHighlight

val EvCyan: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.accent
val EvBlue: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.blue
val EvIndigo: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.indigo
val EvEmerald: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.emerald
val EvAmber: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.amber
val EvRose: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.rose

val EvTextPrimary: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.textPrimary
val EvTextSecondary: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.textSecondary
val EvTextMuted: Color @Composable @ReadOnlyComposable get() = LocalJ5Palette.current.textMuted

private val J5LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EDF6),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF16A34A),
    onTertiary = Color.White,
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF4F7FB),
    surfaceVariant = Color(0xFFE7EDF6),
    onSurfaceVariant = Color(0xFF475569),
    error = Color(0xFFE11D48),
    onError = Color.White,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFDCE3EE)
)

private val J5DarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF031926),
    primaryContainer = Color(0xFF0C2D42),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF041D2E),
    secondaryContainer = Color(0xFF1B263B),
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = Color(0xFF10B981),
    background = Color(0xFF06090F),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0E1420),
    onSurface = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFF141C2B),
    surfaceContainer = Color(0xFF0E1420),
    surfaceVariant = Color(0xFF1B263B),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFF43F5E),
    outline = Color(0xFF233046),
    outlineVariant = Color(0xFF182233)
)

private val J5Typography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun J5PlayTheme(
    lightTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (lightTheme) J5LightPalette else J5DarkPalette
    val colorScheme = if (lightTheme) J5LightColorScheme else J5DarkColorScheme

    CompositionLocalProvider(LocalJ5Palette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = J5Typography,
            content = content
        )
    }
}
