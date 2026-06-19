package com.promptplay.app.runtime.two

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlinx.coroutines.isActive

@Composable
fun Game2DRenderer(
    scene: Scene2D,
    modifier: Modifier = Modifier,
    onUpdate: (Float) -> Unit = {}
) {
    var fps by remember { mutableIntStateOf(0) }
    var frameCount by remember { mutableIntStateOf(0) }
    var lastFpsTime by remember { mutableStateOf(System.nanoTime()) }

    // State object to force recomposition for the canvas
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(scene) {
        var lastFrameTime = System.nanoTime()
        while (isActive) {
            withFrameNanos { frameTime ->
                val dtNanos = frameTime - lastFrameTime
                val dtSeconds = dtNanos / 1_000_000_000f
                lastFrameTime = frameTime

                // Calculate FPS
                frameCount++
                if (frameTime - lastFpsTime >= 1_000_000_000L) {
                    fps = frameCount
                    frameCount = 0
                    lastFpsTime = frameTime
                }

                // Call update callback
                onUpdate(dtSeconds)

                // Trigger recomposition
                tick++
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read tick to trigger recomposition
        tick.hashCode()

        // Background color
        drawRect(Color.Black)

        // Draw entities
        for (entity in scene.entities) {
            if (!entity.isVisible) continue
            val worldTransform = entity.getWorldTransform()

            withTransform({
                // Apply camera (very basic)
                translate(-scene.cameraX, -scene.cameraY)
                scale(scene.cameraZoom, scene.cameraZoom)

                // Apply entity transform
                translate(worldTransform.x, worldTransform.y)
                rotate(worldTransform.rotation)
                scale(worldTransform.scale, worldTransform.scale)
            }) {
                val w = if (entity.width > 0) entity.width else 50f
                val h = if (entity.height > 0) entity.height else 50f
                
                val bitmap = entity.assetId?.let { scene.bitmaps[it] }
                if (bitmap != null) {
                    drawImage(
                        image = bitmap,
                        dstOffset = androidx.compose.ui.unit.IntOffset((-w / 2f).toInt(), (-h / 2f).toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt())
                    )
                } else {
                    drawRect(
                        color = Color.Cyan,
                        topLeft = androidx.compose.ui.geometry.Offset(-w / 2f, -h / 2f),
                        size = androidx.compose.ui.geometry.Size(w, h)
                    )
                }
            }
        }
    }
}
