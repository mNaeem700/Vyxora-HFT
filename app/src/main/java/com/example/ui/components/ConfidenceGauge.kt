package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VyxoraGridLines
import com.example.ui.theme.VyxoraAccentBlue
import com.example.ui.theme.VyxoraGreenBull
import com.example.ui.theme.VyxoraRedBear
import com.example.ui.theme.VyxoraTextSecondary
import java.util.Locale

@Composable
fun ConfidenceGauge(
    confidence: Double, // 0.0 to 100.0
    direction: String, // "UP", "DOWN", "HOLD", "HALTED"
    modifier: Modifier = Modifier
) {
    val accentColor = when (direction) {
        "UP" -> VyxoraGreenBull
        "DOWN" -> VyxoraRedBear
        "HALTED" -> Color.Gray
        else -> VyxoraAccentBlue
    }

    Box(
        modifier = modifier
            .testTag("confidence_gauge_box")
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        // 1. Draw glowing background circle arc representation
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val center = Offset(width / 2f, height / 2f)
            val radius = (kotlin.math.min(width, height) / 2f) - 10f

            // Background Ring
            drawCircle(
                color = VyxoraGridLines,
                radius = radius,
                center = center,
                style = Stroke(width = 8f)
            )

            // Active Glowing Circle Arc
            val pct = (confidence / 100.0).coerceIn(0.0, 1.0).toFloat()
            val sweepAngle = 360f * pct

            // Underneath glow layer (drawn wider with opacity)
            drawArc(
                color = accentColor.copy(alpha = 0.15f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )

            // Dynamic Accent Arc
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
        }

        // 2. Clear centered display metrics (perfectly matching Immersive UI HTML details)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format(Locale.US, "%.1f%%", confidence),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "CONFIDENCE",
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}
