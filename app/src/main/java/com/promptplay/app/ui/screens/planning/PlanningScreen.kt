package com.promptplay.app.ui.screens.planning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.ui.components.DiamondGlyph
import com.promptplay.app.ui.components.GlassCard
import com.promptplay.app.ui.components.GradientProgressBar
import com.promptplay.app.ui.components.InlineErrorView
import com.promptplay.app.ui.theme.AccentCyan
import com.promptplay.app.ui.theme.AccentViolet
import com.promptplay.app.ui.theme.PromptPlayTypography
import com.promptplay.app.util.AppError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningScreen(
    sessionId: String?,
    onNavigateToVariant: (String, Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlanningViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.startPlanning()
    }

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onNavigateToVariant(sessionId ?: "default", 0)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isError) {
                InlineErrorView(
                    error = uiState.error ?: AppError.UnknownError(Exception("Planning failed")),
                    onRetry = { viewModel.retry() },
                    lastRetryTime = uiState.lastRetryTime
                )
            } else {
                LoadingState(
                    currentStep = uiState.steps.getOrNull(uiState.currentStepIndex) ?: "Compiling assets...",
                    progress = (uiState.currentStepIndex + 1).toFloat() / uiState.steps.size.coerceAtLeast(1)
                )
            }
        }
    }
}

@Composable
fun LoadingState(currentStep: String, progress: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "premium_pulse")
    
    // Smooth floating animation
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    // Slow rotation for a dynamic feel
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .offset(y = offsetY.dp),
            contentAlignment = Alignment.Center
        ) {
            // Background track for circular progress
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.size(220.dp)) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Foreground circular progress
            Canvas(modifier = Modifier.size(220.dp)) {
                val gradient = Brush.linearGradient(listOf(AccentCyan, AccentViolet))
                drawArc(
                    brush = gradient,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Glow dot
                if (progress > 0) {
                    val angle = (-90f + 360f * progress) * (Math.PI / 180f)
                    val r = size.width / 2f
                    val centerOffset = Offset(
                        x = r + (r * kotlin.math.cos(angle)).toFloat(),
                        y = r + (r * kotlin.math.sin(angle)).toFloat()
                    )
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = centerOffset)
                    drawCircle(color = AccentViolet.copy(alpha = 0.5f), radius = 12.dp.toPx(), center = centerOffset)
                }
            }

            // Inner glass disc with rotating diamond
            GlassCard(
                modifier = Modifier.size(160.dp),
                shape = CircleShape
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    DiamondGlyph(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(48.dp))
        
        // "COMPILING" Eyebrow
        Text(
            text = "COMPILING",
            style = PromptPlayTypography.labelSmall.copy(letterSpacing = 0.05.em),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                (fadeIn(animationSpec = tween(600, delayMillis = 90)) +
                        slideInVertically(animationSpec = tween(600, easing = FastOutSlowInEasing)) { 40 })
                    .togetherWith(
                        fadeOut(animationSpec = tween(300)) + 
                        slideOutVertically(animationSpec = tween(300)) { -40 }
                    )
            },
            label = "step_text"
        ) { step ->
            Text(
                text = step,
                style = PromptPlayTypography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        GradientProgressBar(progress = progress, modifier = Modifier.fillMaxWidth(0.8f))
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Estimated time: 10-15s",
            style = PromptPlayTypography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}
