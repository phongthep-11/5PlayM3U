package com.j5play.m3u.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EvBgDeep = Color(0xFF0B1220)
val EvSurface = Color(0xFF121C2E)
val EvSurfaceHigh = Color(0xFF1A2842)
val EvCyan = Color(0xFF22D3EE)
val EvBlue = Color(0xFF38BDF8)
val EvEmerald = Color(0xFF34D399)
val EvAmber = Color(0xFFFBBF24)
val EvRose = Color(0xFFFB7185)
val EvTextPrimary = Color(0xFFF1F5F9)
val EvTextSecondary = Color(0xFF94A3B8)

private val J5DarkColorScheme = darkColorScheme(
    primary = EvCyan,
    onPrimary = Color(0xFF04222B),
    primaryContainer = Color(0xFF0E3A4A),
    onPrimaryContainer = Color(0xFFA5F3FC),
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
    outline = Color(0xFF2C3E5C)
)

@Composable
fun J5PlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = J5DarkColorScheme,
        content = content
    )
}
