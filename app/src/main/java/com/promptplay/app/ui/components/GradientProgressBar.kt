package com.promptplay.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.promptplay.app.ui.theme.AccentCyan
import com.promptplay.app.ui.theme.AccentViolet
import androidx.compose.material3.MaterialTheme

@Composable
fun GradientProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier.fillMaxWidth().height(4.dp)) {
        val width = size.width
        val height = size.height
        val progressWidth = width * progress.coerceIn(0f, 1f)

        // Background track
        drawLine(
            color = trackColor,
            start = Offset(0f, height / 2),
            end = Offset(width, height / 2),
            strokeWidth = height,
            cap = StrokeCap.Round
        )

        // Gradient fill
        if (progressWidth > 0) {
            val gradient = Brush.horizontalGradient(
                colors = listOf(AccentCyan, AccentViolet),
                startX = 0f,
                endX = progressWidth
            )
            drawLine(
                brush = gradient,
                start = Offset(0f, height / 2),
                end = Offset(progressWidth, height / 2),
                strokeWidth = height,
                cap = StrokeCap.Round
            )

            // Glowing dot at the leading edge
            drawCircle(
                color = Color.White,
                radius = height * 1.5f,
                center = Offset(progressWidth, height / 2)
            )
            drawCircle(
                color = AccentViolet.copy(alpha = 0.5f),
                radius = height * 2.5f,
                center = Offset(progressWidth, height / 2)
            )
        }
    }
}
