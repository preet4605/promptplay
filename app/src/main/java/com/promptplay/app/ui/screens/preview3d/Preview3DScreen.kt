package com.promptplay.app.ui.screens.preview3d

import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.promptplay.app.runtime.three.Game3DRenderer

import java.io.File

@Composable
fun Preview3DScreen(
    sessionId: String,
    onBack: () -> Unit,
    onSwitchTo2D: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var rotationX by remember { mutableStateOf(0f) }
    var rotationY by remember { mutableStateOf(0f) }
    
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var glbFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(sessionId) {
        val container = (context.applicationContext as? com.promptplay.app.PromptPlayApplication)?.container
        if (container != null) {
            val session = container.gameDesignSessionManager.session.value
            val modelAsset = session.generatedAssets.values.flatten()
                .find { it.type == com.promptplay.app.domain.model.AssetType.MODEL_3D }
            if (modelAsset != null) {
                glbFile = container.model3DCache.getModel(modelAsset.id)
            }
        }
    }
    
    val surfaceView = remember { SurfaceView(context) }

    DisposableEffect(lifecycleOwner, glbFile, surfaceView) {
        val renderer = Game3DRenderer(context, surfaceView, glbFile)
        lifecycleOwner.lifecycle.addObserver(renderer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(renderer)
            renderer.onDestroy(lifecycleOwner)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.DarkGray)) {
        AndroidView(
            factory = { surfaceView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale *= zoom
                        rotationX += pan.y * 0.1f
                        rotationY += pan.x * 0.1f
                        // The renderer would observe these values to move the camera.
                    }
                }
        )

        // TODO: Implement virtual joystick using real input events
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 100.dp, start = 32.dp)
                .size(100.dp)
                .background(Color.White.copy(alpha = 0.2f), shape = CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        // Update character movement
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.5f), shape = CircleShape)
            )
        }

        // Bottom control bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = Color.Black.copy(alpha = 0.7f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("Back", color = Color.White)
                }
                Text("3D Preview", color = Color.White)
                Button(onClick = onSwitchTo2D) {
                    Text("Switch to 2D")
                }
            }
        }
    }
}
