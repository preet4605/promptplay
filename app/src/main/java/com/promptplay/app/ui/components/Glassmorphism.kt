package com.promptplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

fun Modifier.glassmorphism(
    shape: Shape,
    containerColor: Color = Color(0xFFFFFFFF).copy(alpha = 0.05f),
    borderColor: Color = Color(0xFFFFFFFF).copy(alpha = 0.1f)
): Modifier = composed {
    this
        .background(containerColor, shape)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderColor.copy(alpha = borderColor.alpha * 1.5f),
                    borderColor.copy(alpha = borderColor.alpha * 0.5f)
                )
            ),
            shape = shape
        )
}
