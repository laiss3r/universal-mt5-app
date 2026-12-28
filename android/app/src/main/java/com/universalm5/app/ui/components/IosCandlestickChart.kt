package com.universalm5.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

data class OhlcCandle(
    val open: Float,
    val high: Float,
    val low: Float,
    val close: Float
)

/**
 * Monochrome iOS Liquid Glass OHLC candlestick chart renderer.
 * Displays an honest empty state when no real MT5 rates have been received.
 */
@Composable
fun IosCandlestickChart(
    candles: List<OhlcCandle>,
    modifier: Modifier = Modifier
) {
    val c = UniversalTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .liquidGlassSurface(cornerRadius = 22.dp)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (candles.isEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(
                    text = "No Live Chart Data",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "Connect an MT5 terminal to stream real OHLC candles.",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().height(182.dp)) {
                val minP = candles.minOf { it.low }
                val maxP = candles.maxOf { it.high }
                val range = (maxP - minP).takeIf { it > 0f } ?: 1f

                // Horizontal hairline grid
                for (i in 0..4) {
                    val y = size.height * (i / 4f)
                    drawLine(
                        color = c.separator,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }

                val step = size.width / candles.size
                val bodyWidth = (step * 0.62f).coerceAtLeast(3f)

                candles.forEachIndexed { idx, candle ->
                    val cx = idx * step + step / 2f
                    val yHigh = size.height * (1f - (candle.high - minP) / range)
                    val yLow = size.height * (1f - (candle.low - minP) / range)
                    val yOpen = size.height * (1f - (candle.open - minP) / range)
                    val yClose = size.height * (1f - (candle.close - minP) / range)
                    val bullish = candle.close >= candle.open
                    val color = if (bullish) c.textPrimary else c.textTertiary

                    drawLine(
                        color = color,
                        start = Offset(cx, yHigh),
                        end = Offset(cx, yLow),
                        strokeWidth = 1.5f
                    )
                    val top = minOf(yOpen, yClose)
                    val height = kotlin.math.abs(yClose - yOpen).coerceAtLeast(2f)
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - bodyWidth / 2f, top),
                        size = Size(bodyWidth, height)
                    )
                }
            }
        }
    }
}
