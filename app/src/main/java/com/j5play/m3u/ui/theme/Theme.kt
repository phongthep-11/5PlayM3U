package com.j5play.m3u.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Flagship Obsidian / Automotive Glass Palette
val EvBgDeep = Color(0xFF06090F)
val EvSurface = Color(0xFF0E1420)
val EvSurfaceElevated = Color(0xFF141C2B)
val EvSurfaceHigh = Color(0xFF1B263B)
val EvBorderSubtle = Color(0x16FFFFFF)
val EvBorderHighlight = Color(0x2E38BDF8)

val EvCyan = Color(0xFF38BDF8)
val EvBlue = Color(0xFF60A5FA)
val EvIndigo = Color(0xFF6366F1)
val EvEmerald = Color(0xFF10B981)
val EvAmber = Color(0xFFF59E0B)
val EvRose = Color(0xFFF43F5E)

val EvTextPrimary = Color(0xFFF8FAFC)
val EvTextSecondary = Color(0xFF94A3B8)
val EvTextMuted = Color(0xFF64748B)

private val J5DarkColorScheme = darkColorScheme(
    primary = EvCyan,
    onPrimary = Color(0xFF031926),
    primaryContainer = Color(0xFF0C2D42),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = EvBlue,
    onSecondary = Color(0xFF041D2E),
    secondaryContainer = EvSurfaceHigh,
    onSecondaryContainer = EvTextPrimary,
    tertiary = EvEmerald,
    background = EvBgDeep,
    onBackground = EvTextPrimary,
    surface = EvSurface,
    onSurface = EvTextPrimary,
    surfaceVariant = EvSurfaceHigh,
    onSurfaceVariant = EvTextSecondary,
    error = EvRose,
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
fun J5PlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = J5DarkColorScheme,
        typography = J5Typography,
        content = content
    )
}
