package com.universalm5.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Custom monochrome-first design palette for Universal MT5.
 * Zero Google Material dependency; avoids mixing multiple accent colors.
 */
data class UniversalColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val actionBg: Color,
    val actionFg: Color
)

private val DarkPalette = UniversalColors(
    background = Color(0xFF0B0E11),
    surface = Color(0xFF14191F),
    surfaceElevated = Color(0xFF1C232B),
    border = Color(0xFF2A333D),
    textPrimary = Color(0xFFF2F5F8),
    textSecondary = Color(0xFF8C99A6),
    actionBg = Color(0xFFF2F5F8),
    actionFg = Color(0xFF0B0E11)
)

private val LightPalette = UniversalColors(
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFECEFF2),
    border = Color(0xFFD5DBE1),
    textPrimary = Color(0xFF0E1318),
    textSecondary = Color(0xFF5A6572),
    actionBg = Color(0xFF0E1318),
    actionFg = Color(0xFFFFFFFF)
)

val LocalUniversalColors = staticCompositionLocalOf { DarkPalette }

object UniversalTheme {
    val colors: UniversalColors
        @Composable get() = LocalUniversalColors.current
}

@Composable
fun UniversalMT5Theme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalUniversalColors provides palette) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            content()
        }
    }
}
