package com.promptplay.app.ui.screens.preview

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.ui.components.glassmorphism

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    sessionId: String,
    onNavigateBack: () -> Unit,
    onNavigateToEditor: (String) -> Unit = {},
    onNavigateToAssets: (String) -> Unit = {},
    onNavigateToExport: (String) -> Unit = {},
    onNavigateToPreview3D: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PreviewViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val gameInput = remember { com.promptplay.app.runtime.input.GameInput() }

    // Error Toast
    LaunchedEffect(uiState.lastError) {
        uiState.lastError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    // Fullscreen Toggle
    LaunchedEffect(uiState.isFullscreen) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, view)
            if (uiState.isFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            skipHiddenState = true
        )
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetContent = {
            ToolsPanel(
                uiState = uiState,
                viewModel = viewModel,
                sessionId = sessionId,
                onNavigateToEditor = onNavigateToEditor,
                onNavigateToAssets = onNavigateToAssets,
                onNavigateToExport = onNavigateToExport,
                onNavigateToPreview3D = onNavigateToPreview3D,
                modifier = Modifier
            )
        },
        sheetContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        sheetPeekHeight = 80.dp,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(Color.DarkGray)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { viewModel.togglePlayPause() },
                        onPress = { offset ->
                            gameInput.setTouchState(true, offset.x, offset.y)
                            tryAwaitRelease()
                            gameInput.setTouchState(false, offset.x, offset.y)
                        }
                    )
                }
                .pointerInput(Unit) {
                    var dragFired = false
                    detectHorizontalDragGestures(
                        onDragStart = { dragFired = false },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!dragFired) {
                                val threshold = 200f
                                if (dragAmount > threshold) {
                                    onNavigateToAssets(sessionId)
                                    dragFired = true
                                } else if (dragAmount < -threshold) {
                                    onNavigateToEditor(sessionId)
                                    dragFired = true
                                }
                            }
                        }
                    )
                }
        ) {
            val particleSystem = remember(uiState.restartTrigger) {
                com.promptplay.app.runtime.two.ParticleSystem()
            }
            val dummyScene = remember(uiState.restartTrigger) {
                val manifestResult = viewModel.sessionManager.toManifest()
                val manifest = manifestResult.getOrNull()
                if (manifest != null) {
                    val session = viewModel.sessionManager.session.value
                    val entities = session.choices.mapNotNull { choice ->
                        val assetId = choice.variantId
                        when (choice.stageName) {
                            "character_design" -> com.promptplay.app.domain.model.EntityData(
                                id = "player",
                                type = "player",
                                x = 200f,
                                y = 300f,
                                width = 80f,
                                height = 80f,
                                assetId = assetId
                            )
                            "background_design" -> com.promptplay.app.domain.model.EntityData(
                                id = "background",
                                type = "background",
                                x = 400f,
                                y = 300f,
                                width = 800f,
                                height = 600f,
                                assetId = assetId
                            )
                            "obstacle_design" -> com.promptplay.app.domain.model.EntityData(
                                id = "obstacle_1",
                                type = "obstacle",
                                x = 600f,
                                y = 400f,
                                width = 80f,
                                height = 80f,
                                assetId = assetId
                            )
                            "item_design" -> com.promptplay.app.domain.model.EntityData(
                                id = "item_1",
                                type = "item",
                                x = 400f,
                                y = 200f,
                                width = 40f,
                                height = 40f,
                                assetId = assetId
                            )
                            else -> null
                        }
                    }
                    val updatedManifest = manifest.copy(entities = entities)
                    com.promptplay.app.runtime.two.SceneLoader.loadFromManifest(updatedManifest)
                } else {
                    com.promptplay.app.runtime.two.Scene2D()
                }
            }

            val currentManifest = viewModel.sessionManager.toManifest().getOrNull()
            val soundPlayer = remember(uiState.restartTrigger) {
                com.promptplay.app.runtime.audio.SoundPlayer(currentManifest)
            }

            val quickJsEngine = remember(uiState.restartTrigger) {
                com.promptplay.app.runtime.script.QuickJsEngine(
                    scene = dummyScene,
                    gameInput = gameInput,
                    soundPlayer = soundPlayer,
                    particleSystem = particleSystem
                )
            }

            val collisionSystem = remember(uiState.restartTrigger) {
                com.promptplay.app.runtime.two.CollisionSystem2D(dummyScene) { a, b ->
                    quickJsEngine.triggerCollision(a, b)
                }
            }

            DisposableEffect(quickJsEngine) {
                val scriptAsset = viewModel.sessionManager.session.value.generatedAssets["script"]?.firstOrNull()
                val scriptCode = scriptAsset?.prompt ?: "/* Fallback script */"
                quickJsEngine.start(scriptCode)
                onDispose {
                    quickJsEngine.stop()
                }
            }

            val isPerformanceMode = com.promptplay.app.ui.theme.LocalPerformanceMode.current
            val blurRadius by animateDpAsState(targetValue = if (!uiState.isPlaying && !isPerformanceMode) 16.dp else 0.dp)
            val restartAlpha by animateFloatAsState(
                targetValue = if (uiState.restartTrigger % 2 == 0) 1f else 0.99f,
                animationSpec = tween(50)
            )

            com.promptplay.app.runtime.two.Game2DRenderer(
                scene = dummyScene,
                particleSystem = particleSystem,
                isPaused = !uiState.isPlaying,
                onFpsUpdated = { fps -> viewModel.updateStats(fps, uiState.entityCount) },
                onEntityCountUpdated = { count -> viewModel.updateStats(uiState.fps, count) },
                onUpdate = { dt ->
                    dummyScene.updatePhysics(dt)
                    quickJsEngine.update(dt)
                    particleSystem.update(dt)
                    collisionSystem.update()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (blurRadius > 0.dp) it.blur(blurRadius) else it }
                    .alpha(if (restartAlpha < 1f) 0.5f else 1f)
            )

            // Countdown Overlay
            if (uiState.countdown >= 0) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = uiState.countdown) { count ->
                        Text(
                            text = if (count == 0) "Go!" else count.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                    }
                }
            }

            // Stats overlay
            if (uiState.isDebugMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text("FPS: ${uiState.fps}", color = Color.Green, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    Text("ENTITIES: ${uiState.entityCount}", color = Color.White, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }

            // Back Button
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            ) {
                Icon(Icons.Default.Close, "Close", tint = Color.White)
            }
        }
    }
}

@Composable
fun ToolsPanel(
    uiState: PreviewUiState,
    viewModel: PreviewViewModel,
    sessionId: String,
    onNavigateToEditor: (String) -> Unit,
    onNavigateToAssets: (String) -> Unit,
    onNavigateToExport: (String) -> Unit,
    onNavigateToPreview3D: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .glassmorphism(
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            )
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.togglePlayPause() }) {
                    Icon(
                        if (uiState.isPlaying) Icons.Default.Warning else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = { viewModel.restart() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Restart", tint = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = { viewModel.toggleFullscreen() }) {
                    Icon(
                        if (uiState.isFullscreen) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = "Fullscreen", 
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = { onNavigateToEditor(sessionId) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Code", tint = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = { onNavigateToAssets(sessionId) }) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = "Assets", tint = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = { viewModel.toggleDebugMode() }) {
                    Icon(Icons.Default.Build, contentDescription = "Debug", tint = if (uiState.isDebugMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = { onNavigateToPreview3D(sessionId) }) {
                    Text("3D", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }

                IconButton(onClick = { onNavigateToExport(sessionId) }) {
                    Icon(Icons.Default.Share, contentDescription = "Export", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
