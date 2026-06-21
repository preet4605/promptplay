package com.promptplay.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import com.promptplay.app.ui.theme.AccentCyan
import com.promptplay.app.ui.theme.AccentViolet
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HeroGlyph(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(176.dp).blur(60.dp)
                .background(Brush.radialGradient(listOf(AccentCyan.copy(alpha = 0.25f), Color.Transparent)), CircleShape)
        )
        Canvas(modifier = Modifier.size(104.dp)) {
            val gradient = Brush.linearGradient(listOf(AccentCyan, AccentViolet))
            val c = size.width / 2
            val outer = Path().apply { moveTo(c, 0f); lineTo(size.width, c); lineTo(c, size.height); lineTo(0f, c); close() }
            drawPath(outer, brush = gradient, style = Stroke(width = 2.dp.toPx()))
            val r = c * 0.45f
            val inner = Path().apply { moveTo(c, c - r); lineTo(c + r, c); lineTo(c, c + r); lineTo(c - r, c); close() }
            drawPath(inner, brush = gradient, alpha = 0.22f)
            drawPath(inner, brush = gradient, style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(AccentCyan, radius = 3.dp.toPx(), center = Offset(c, c))
            repeat(6) { i ->
                val angle = (i / 6f) * (2 * Math.PI)
                val orbitR = c * 0.92f
                drawCircle(
                    AccentCyan.copy(alpha = 0.55f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(c + (cos(angle) * orbitR).toFloat(), c + (sin(angle) * orbitR).toFloat()),
                )
            }
        }
    }
}

@Composable
fun DiamondGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gradient = Brush.linearGradient(listOf(AccentCyan, AccentViolet))
        val c = size.width / 2
        val outer = Path().apply { moveTo(c, 0f); lineTo(size.width, c); lineTo(c, size.height); lineTo(0f, c); close() }
        drawPath(outer, brush = gradient, style = Stroke(width = 2.dp.toPx()))
        val r = c * 0.45f
        val inner = Path().apply { moveTo(c, c - r); lineTo(c + r, c); lineTo(c, c + r); lineTo(c - r, c); close() }
        drawPath(inner, brush = gradient, alpha = 0.22f)
        drawPath(inner, brush = gradient, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(AccentCyan, radius = 2.dp.toPx(), center = Offset(c, c))
    }
}
