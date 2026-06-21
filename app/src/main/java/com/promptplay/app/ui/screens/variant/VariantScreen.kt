package com.promptplay.app.ui.screens.variant

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.PromptPlayApplication
import androidx.compose.ui.platform.LocalContext
import android.media.MediaPlayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import com.promptplay.app.ui.components.GlassCard
import com.promptplay.app.ui.components.GradientButton
import com.promptplay.app.ui.components.GradientProgressBar
import com.promptplay.app.ui.theme.PromptPlayTypography
import com.promptplay.app.ui.theme.SurfaceBorder
import com.promptplay.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VariantScreen(
    sessionId: String,
    stageIndex: Int,
    onNavigateBack: () -> Unit,
    onContinue: () -> Unit,
    viewModel: VariantViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    val context = LocalContext.current
    val application = context.applicationContext as? PromptPlayApplication
    val isOnline by (application?.container?.networkMonitor?.isOnline ?: kotlinx.coroutines.flow.MutableStateFlow(true)).collectAsStateWithLifecycle()

    LaunchedEffect(stageIndex) {
        viewModel.initStage(stageIndex)
    }

    val mediaPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { mediaPlayer.release() }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.isFallback) {
        if (uiState.isFallback) {
            snackbarHostState.showSnackbar(
                message = "You are currently offline. Using offline fallback templates.",
                duration = SnackbarDuration.Long
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Design Stage", style = PromptPlayTypography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { 
                        viewModel.onBack()
                        onNavigateBack() 
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Stage progress
            val progress = (stageIndex + 1) / 5f
            GradientProgressBar(
                progress = progress,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            if (uiState.error != null) {
                Text(
                    text = uiState.error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = PromptPlayTypography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                )
            }

            // Question
            Text(
                text = uiState.stage?.question ?: "Loading question...",
                style = PromptPlayTypography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Selected Style Summary
            val selectedVariantName = uiState.stage?.variants?.find { it.id == uiState.selectedVariantId }?.name ?: "Select a style"
            AnimatedContent(
                targetState = selectedVariantName,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "summaryAnimation"
            ) { text ->
                Text(
                    text = text,
                    style = PromptPlayTypography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid
            AnimatedContent(
                targetState = uiState.isGenerating,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "gridAnimation"
            ) { generating ->
                if (generating) {
                    // Show shimmers
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(4) { index ->
                            ShimmerCard(index = index)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(uiState.stage?.variants ?: emptyList()) { index, variant ->
                            val isSelected = uiState.selectedVariantId == variant.id
                            VariantCard(
                                variant = variant,
                                imagePath = uiState.variantImages[variant.id],
                                isSelected = isSelected,
                                index = index,
                                onClick = { viewModel.selectVariant(variant.id) },
                                onPlayPreview = { path ->
                                    try {
                                        mediaPlayer.reset()
                                        val cleanPath = path.removePrefix("file://")
                                        mediaPlayer.setDataSource(cleanPath)
                                        mediaPlayer.prepareAsync()
                                        mediaPlayer.setOnPreparedListener { it.start() }
                                    } catch (e: Exception) {
                                        android.util.Log.e("VariantScreen", "Error playing audio", e)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
            ) {
                // Random Pick Button
                OutlinedButton(
                    onClick = {
                        val variants = uiState.stage?.variants
                        if (!variants.isNullOrEmpty()) {
                            val randomIndex = kotlin.random.Random.nextInt(variants.size)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.selectVariant(variants[randomIndex].id)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    enabled = !uiState.isGenerating && !uiState.stage?.variants.isNullOrEmpty(),
                    border = BorderStroke(1.dp, SurfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = TextSecondary,
                        disabledContentColor = TextSecondary.copy(alpha = 0.5f)
                    )
                ) {
                    Text("Pick for me", style = PromptPlayTypography.labelMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Re-roll button
                    val infiniteTransition = rememberInfiniteTransition(label = "reroll")
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = if (uiState.isGenerating) 360f else 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "rotation"
                    )

                    GlassCard(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = isOnline && !uiState.isGenerating) { viewModel.reRoll() }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Re-roll",
                                tint = TextSecondary,
                                modifier = Modifier.rotate(rotation)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Continue button
                    GradientButton(
                        text = "Continue",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = { 
                            val isLast = stageIndex >= 4
                            viewModel.onContinue(isLast) {
                                if (!isLast) {
                                    onContinue()
                                } else {
                                    onContinue()
                                }
                            }
                        },
                        enabled = uiState.selectedVariantId != null && !uiState.isGenerating,
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }
        }
    }
}
