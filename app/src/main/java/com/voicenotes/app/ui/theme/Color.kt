package com.voicenotes.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    primaryContainer = Color(0xFF4F46E5),
    secondary = Color(0xFF22D3EE),
    surface = Color(0xFF1F2937),
    surfaceVariant = Color(0xFF374151),
    background = Color(0xFF111827),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onSurface = Color(0xFFF9FAFB),
    onSurfaceVariant = Color(0xFFD1D5DB),
    error = Color(0xFFF87171),
    outline = Color(0xFF6B7280)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6366F1),
    primaryContainer = Color(0xFFEEF2FF),
    secondary = Color(0xFF06B6D4),
    surface = Color.White,
    surfaceVariant = Color(0xFFF3F4F6),
    background = Color(0xFFFAFAFA),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onSurface = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFF4B5563),
    error = Color(0xFFEF4444),
    outline = Color(0xFFD1D5DB)
)

@Composable
fun AppColorScheme(
    darkTheme: Boolean = androidx.compose.material3.isSystemInDarkTheme(),
    content: @Composable (colorScheme: androidx.compose.material3.ColorScheme) -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    content(colorScheme)
}