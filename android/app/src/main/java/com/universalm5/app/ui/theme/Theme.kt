package com.universalm5.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Custom iOS 27-inspired Liquid Glass design system.
 * Zero Google Material dependency; pure monochrome glass hierarchy with no mixed accent colors.
 */
data class UniversalColors(
    val background: Color,
    val backgroundHighlight: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassInnerHighlight: Color,
    val separator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val actionBg: Color,
    val actionFg: Color
)

object UniversalTypography {
    val largeTitle = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
    val title2 = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
    val headline = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
    val body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.1).sp)
    val subheadline = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium)
    val footnote = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal)
    val caption = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)
}

private val DarkPalette = UniversalColors(
    background = Color(0xFF000000),
    backgroundHighlight = Color(0xFF111216),
    glassSurface = Color(0xB81C1C1E),
    glassElevated = Color(0xCC2C2C2E),
    glassBorder = Color(0x24FFFFFF),
    glassInnerHighlight = Color(0x14FFFFFF),
    separator = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF98989D),
    textTertiary = Color(0xFF636366),
    actionBg = Color(0xFFFFFFFF),
    actionFg = Color(0xFF000000)
)

private val LightPalette = UniversalColors(
    background = Color(0xFFF2F2F7),
    backgroundHighlight = Color(0xFFFFFFFF),
    glassSurface = Color(0xCCFFFFFF),
    glassElevated = Color(0xE6F2F2F7),
    glassBorder = Color(0x18000000),
    glassInnerHighlight = Color(0x80FFFFFF),
    separator = Color(0x14000000),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6C6C70),
    textTertiary = Color(0xFF8E8E93),
    actionBg = Color(0xFF000000),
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
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.backgroundHighlight, palette.background)
                    )
                )
        ) {
            content()
        }
    }
}
