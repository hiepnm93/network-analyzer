package com.networkanalyzer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import kotlin.math.min

@Composable
fun GaugeSpeedometer(
    value: Double,
    maxValue: Double = 100.0,
    unit: String = "Mbps",
    modifier: Modifier = Modifier
) {
    val strokeWidth = 12.dp
    val canvasSize = 180.dp
    val sweepAngle = (value / maxValue).coerceIn(0.0, 1.0).toFloat() * 240f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(200.dp)
    ) {
        Canvas(modifier = Modifier.size(canvasSize)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val diameter = min(size.width, size.height) - strokeWidth.toPx()
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)

            // Background arc
            drawArc(
                color = Card,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )

            // Value arc
            drawArc(
                color = Primary,
                startAngle = 150f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
        }

        // Center text
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (value == value.toLong().toDouble()) {
                    value.toLong().toString()
                } else {
                    "%.1f".format(value)
                },
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = unit,
                fontSize = 14.sp,
                color = TextSecondary
            )
        }
    }
}
