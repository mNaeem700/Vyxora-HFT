package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Candle
import com.example.ui.theme.VyxoraGridLines
import com.example.ui.theme.VyxoraTextSecondary
import com.example.ui.theme.VyxoraGreenBull
import com.example.ui.theme.VyxoraRedBear

@Composable
fun CandlestickChart(
    candles: List<Candle>,
    modifier: Modifier = Modifier
) {
    if (candles.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .testTag("candlestick_empty_state")
        ) {
            Text(
                text = "Ingesting WebSocket live candle ticks...",
                color = VyxoraTextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    // Limit candles to last 30 to show a clean visible sliding window pane
    val visibleCandles = candles.takeLast(30)
    val maxPrice = visibleCandles.maxOfOrNull { it.high } ?: 1.0
    val minPrice = visibleCandles.minOfOrNull { it.low } ?: 0.0
    val priceDiff = (maxPrice - minPrice).coerceAtLeast(0.01)

    // Add extra padding to chart top and bottom so candles are never cut off
    val paddingFactor = 0.05
    val adjMaxPrice = maxPrice + (priceDiff * paddingFactor)
    val adjMinPrice = minPrice - (priceDiff * paddingFactor)
    val adjPriceDiff = adjMaxPrice - adjMinPrice

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("candlestick_canvas")
    ) {
        val width = size.width
        val height = size.height

        // 1. Draw Grid Lines & Prices Labels
        val divisions = 4
        val stepHeight = height / divisions
        val stepPrice = adjPriceDiff / divisions

        for (i in 0..divisions) {
            val y = i * stepHeight
            val priceVal = adjMaxPrice - (i * stepPrice)
            
            // Draw horizontal coordinate dividers
            drawLine(
                color = VyxoraGridLines,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }

        // 2. Plot Candlesticks
        val barWidthRatio = 0.65f
        val numBars = visibleCandles.size
        val colWidth = width / numBars

        for (i in visibleCandles.indices) {
            val candle = visibleCandles[i]
            
            val normHigh = height - ((candle.high - adjMinPrice) / adjPriceDiff * height).toFloat()
            val normLow = height - ((candle.low - adjMinPrice) / adjPriceDiff * height).toFloat()
            val normOpen = height - ((candle.open - adjMinPrice) / adjPriceDiff * height).toFloat()
            val normClose = height - ((candle.close - adjMinPrice) / adjPriceDiff * height).toFloat()

            val xCenter = i * colWidth + colWidth / 2
            val isBullish = candle.close >= candle.open
            val color = if (isBullish) VyxoraGreenBull else VyxoraRedBear

            // Draw shadow wick line limits
            drawLine(
                color = color,
                start = Offset(xCenter, normHigh),
                end = Offset(xCenter, normLow),
                strokeWidth = 2f
            )

            // Draw full candle solid bodies
            val candleBodyHeight = kotlin.math.abs(normClose - normOpen).coerceAtLeast(2f)
            val topBodyY = kotlin.math.min(normOpen, normClose)
            val barWidth = colWidth * barWidthRatio

            drawRect(
                color = color,
                topLeft = Offset(xCenter - barWidth / 2, topBodyY),
                size = Size(barWidth, candleBodyHeight)
            )
        }

        // 3. Highlight Horizontal Line of Latest Closing Price
        val latestCandle = visibleCandles.lastOrNull()
        if (latestCandle != null) {
            val latestY = height - ((latestCandle.close - adjMinPrice) / adjPriceDiff * height).toFloat()
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(0f, latestY),
                end = Offset(width, latestY),
                strokeWidth = 1.5f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }
    }
}
