package com.networkanalyzer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary

@Composable
fun RealtimeLineChart(
    data: List<Float>,
    maxValue: Float,
    lineColor: Color = Primary,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val width = size.width
        val height = size.height
        val safeMax = if (maxValue > 0f) maxValue else 1f

        // 5 horizontal grid lines
        val gridStep = height / 4f
        for (i in 0..4) {
            val y = i * gridStep
            drawLine(
                color = Card,
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (data.size < 2) return@Canvas

        val xStep = width / (data.size - 1).toFloat()

        val path = Path()
        data.forEachIndexed { index, value ->
            val x = index * xStep
            val y = height - (value.coerceIn(0f, safeMax) / safeMax) * height
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun RealtimeBarChart(
    data: List<Float>,
    maxValue: Float,
    barColor: Color = Primary,
    errorColor: Color = Error,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        val width = size.width
        val height = size.height
        val safeMax = if (maxValue > 0f) maxValue else 1f

        val gap = 2f
        val totalGaps = (data.size - 1) * gap
        val rawBarWidth = (width - totalGaps) / data.size
        val barWidth = rawBarWidth.coerceAtMost(12f)

        // Center the bars if barWidth was capped
        val totalBarsWidth = barWidth * data.size + gap * (data.size - 1)
        val startX = (width - totalBarsWidth) / 2f

        data.forEachIndexed { index, value ->
            val x = startX + index * (barWidth + gap)
            if (value < 0f) {
                // Timeout indicator: short red bar at bottom
                val barHeight = (height * 0.15f).coerceAtLeast(4f)
                drawRect(
                    color = errorColor,
                    topLeft = androidx.compose.ui.geometry.Offset(x, height - barHeight),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                )
            } else {
                val barHeight = (value.coerceIn(0f, safeMax) / safeMax) * height
                if (barHeight > 0f) {
                    drawRect(
                        color = barColor,
                        topLeft = androidx.compose.ui.geometry.Offset(x, height - barHeight),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                    )
                }
            }
        }
    }
}
