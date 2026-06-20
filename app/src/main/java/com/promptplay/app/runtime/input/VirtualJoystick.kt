package com.promptplay.app.runtime.input

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun VirtualJoystick(
    modifier: Modifier = Modifier,
    radius: Float = 150f,
    onJoystickMoved: (x: Float, y: Float) -> Unit
) {
    var thumbPosition by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        // Immediately position knob at touch point so there is no
                        // one-frame snap to center before the first onDrag event fires.
                        thumbPosition = Offset(dx, dy)
                        updateThumb(dx, dy, radius, onJoystickMoved) { thumbPosition = it }
                    },
                    onDragEnd = {
                        thumbPosition = Offset.Zero
                        onJoystickMoved(0f, 0f)
                    },
                    onDragCancel = {
                        thumbPosition = Offset.Zero
                        onJoystickMoved(0f, 0f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = change.position.x - center.x
                        val dy = change.position.y - center.y
                        updateThumb(dx, dy, radius, onJoystickMoved) { thumbPosition = it }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            
            // Base
            drawCircle(
                color = Color.White.copy(alpha = 0.2f),
                radius = radius,
                center = center
            )
            
            // Thumb
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = radius / 3f,
                center = center + thumbPosition
            )
        }
    }
}

private fun updateThumb(
    dx: Float,
    dy: Float,
    maxRadius: Float,
    onMoved: (Float, Float) -> Unit,
    updatePosition: (Offset) -> Unit
) {
    val distance = sqrt(dx * dx + dy * dy)
    if (distance <= maxRadius) {
        updatePosition(Offset(dx, dy))
        onMoved(dx / maxRadius, dy / maxRadius)
    } else {
        val angle = atan2(dy, dx)
        val clampedX = cos(angle) * maxRadius
        val clampedY = sin(angle) * maxRadius
        updatePosition(Offset(clampedX, clampedY))
        onMoved(cos(angle), sin(angle))
    }
}
