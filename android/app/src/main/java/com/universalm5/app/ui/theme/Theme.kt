package com.universalm5.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandPrimary = Color(0xFF00C281)
val BrandPrimaryDark = Color(0xFF009966)
val BrandAccent = Color(0xFF2F80ED)
val DangerRed = Color(0xFFEB5757)
val WarningAmber = Color(0xFFF2C94C)

private val DarkColors = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color(0xFF042117),
    secondary = BrandAccent,
    background = Color(0xFF0B1016),
    surface = Color(0xFF131B24),
    surfaceVariant = Color(0xFF1B2633),
    onBackground = Color(0xFFF0F4F8),
    onSurface = Color(0xFFF0F4F8),
    onSurfaceVariant = Color(0xFF9FB0C3),
    error = DangerRed
)

private val LightColors = lightColorScheme(
    primary = BrandPrimaryDark,
    onPrimary = Color.White,
    secondary = BrandAccent,
    background = Color(0xFFF4F6F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EEF4),
    onBackground = Color(0xFF101820),
    onSurface = Color(0xFF101820),
    onSurfaceVariant = Color(0xFF5A6B7D),
    error = DangerRed
)

@Composable
fun UniversalMT5Theme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
