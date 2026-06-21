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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun Game2DRenderer(
    scene: Scene2D,
    modifier: Modifier = Modifier,
    particleSystem: ParticleSystem? = null,
    isPaused: Boolean = false,
    onFpsUpdated: (Int) -> Unit = {},
    onEntityCountUpdated: (Int) -> Unit = {},
    onUpdate: (Float) -> Unit = {}
) {
    var fps by remember { mutableIntStateOf(0) }
    var frameCount by remember { mutableIntStateOf(0) }
    var lastFpsTime by remember { mutableStateOf(System.nanoTime()) }
    var targetFps by remember { mutableIntStateOf(60) }

    // State object to force recomposition for the canvas
    var tick by remember { mutableIntStateOf(0) }

    var lifecyclePaused by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                lifecyclePaused = true
            } else if (event == Lifecycle.Event.ON_RESUME) {
                lifecyclePaused = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(scene, isPaused, lifecyclePaused) {
        var lastFrameTime = System.nanoTime()
        while (isActive) {
            withFrameNanos { frameTime ->
                val dtNanos = frameTime - lastFrameTime
                var dtSeconds = dtNanos / 1_000_000_000f
                if (dtSeconds > 0.1f) {
                    dtSeconds = 0.016f
                }
                lastFrameTime = frameTime

                // Calculate FPS
                frameCount++
                if (frameTime - lastFpsTime >= 1_000_000_000L) {
                    fps = frameCount
                    frameCount = 0
                    lastFpsTime = frameTime
                    onFpsUpdated(fps)
                    onEntityCountUpdated(scene.entities.size)
                    
                    if (fps < 45 && targetFps == 60) {
                        targetFps = 30
                    } else if (fps >= 55 && targetFps == 30) {
                        targetFps = 60
                    }
                }

                // Call update callback
                if (!isPaused && !lifecyclePaused) {
                    onUpdate(dtSeconds)
                }

                // Trigger recomposition
                tick++
            }
            if (targetFps < 60) {
                delay(1000L / targetFps)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read tick to trigger recomposition
        tick.hashCode()

        scene.screenWidth = size.width
        scene.screenHeight = size.height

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
                if (entity.text != null) {
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 40f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawContext.canvas.nativeCanvas.drawText(entity.text!!, 0f, 0f, paint)
                }
            }
        }
        particleSystem?.render(this, Camera2D(x = scene.cameraX, y = scene.cameraY, zoom = scene.cameraZoom))
    }
}
