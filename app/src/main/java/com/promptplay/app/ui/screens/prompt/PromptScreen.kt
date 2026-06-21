package com.promptplay.app.ui.screens.prompt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.PromptPlayApplication
import com.promptplay.app.ui.components.GlassCard
import com.promptplay.app.ui.components.GradientButton
import com.promptplay.app.ui.components.SegmentedControl
import com.promptplay.app.ui.theme.*

@Composable
fun PromptScreen(
    onNavigateToPlanning: (String?) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PromptViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val infiniteTransition = rememberInfiniteTransition(label = "cursorTransition")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    var chipsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { chipsVisible = true }

    val context = LocalContext.current
    val application = context.applicationContext as? PromptPlayApplication
    val isOnline by (application?.container?.networkMonitor?.isOnline ?: kotlinx.coroutines.flow.MutableStateFlow(true)).collectAsStateWithLifecycle()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Void)
            .padding(top = 48.dp, bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("New Game", style = PromptPlayTypography.titleMedium, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Mode Selector
        SegmentedControl(
            options = listOf(
                com.promptplay.app.ui.components.SegmentOption("Auto", "Auto", Icons.Outlined.AutoAwesome),
                com.promptplay.app.ui.components.SegmentOption("2D", "2D"),
                com.promptplay.app.ui.components.SegmentOption("3D", "3D")
            ),
            selected = uiState.selectedMode,
            onSelect = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                viewModel.onModeSelected(it)
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Prompt Input GlassCard
        GlassCard(glow = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                // Brainstorm Button
                if (uiState.isBrainstorming) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.TopEnd).size(20.dp),
                        color = AccentCyan,
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = { 
                            if (isOnline) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                viewModel.brainstormIdea()
                            }
                        },
                        modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = "Brainstorm Idea",
                            tint = AccentCyan.copy(alpha = if (isOnline) 0.8f else 0.3f),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Input Field
                BasicTextField(
                    value = uiState.promptText,
                    onValueChange = { viewModel.onPromptTextChanged(it) },
                    modifier = Modifier.fillMaxWidth().padding(end = 24.dp, bottom = 24.dp),
                    textStyle = PromptPlayTypography.bodyMedium.copy(color = TextPrimary),
                    minLines = 3,
                    maxLines = 6,
                    cursorBrush = SolidColor(AccentCyan.copy(alpha = cursorAlpha)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isOnline) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                viewModel.onCreateGame { sessionId -> onNavigateToPlanning(sessionId) }
                            }
                        }
                    ),
                    decorationBox = { innerTextField ->
                        if (uiState.promptText.isEmpty()) {
                            Text(
                                text = "Try: \"a cyberpunk runner where light is currency\"",
                                style = PromptPlayTypography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        innerTextField()
                    }
                )

                // Character Counter
                Text(
                    text = "${uiState.promptText.length}/300",
                    style = PromptPlayTypography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }

        if (uiState.showError) {
            Text("Prompt cannot be empty", color = MaterialTheme.colorScheme.error, style = PromptPlayTypography.labelSmall, modifier = Modifier.padding(top = 8.dp).padding(horizontal = 20.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Suggested Chips
        AnimatedVisibility(
            visible = chipsVisible,
            enter = fadeIn(animationSpec = tween(500)) + slideInVertically(initialOffsetY = { 20 }),
            exit = fadeOut()
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.suggestedPrompts) { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(PanelSurface)
                            .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                viewModel.onPromptTextChanged(suggestion)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(suggestion, style = PromptPlayTypography.labelSmall, color = TextPrimary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Create Button
        GradientButton(
            text = if (!isOnline) "Offline Mode" else if (uiState.isLoading) "Planning..." else "Create Game",
            icon = Icons.Outlined.AutoAwesome,
            onClick = {
                if (!uiState.isLoading && isOnline) {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    viewModel.onCreateGame { sessionId -> onNavigateToPlanning(sessionId) }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).then(if (uiState.isLoading) Modifier.shimmerEffect() else Modifier)
        )
    }
}

fun Modifier.shimmerEffect(): Modifier = composed {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val startOffsetX by transition.animateFloat(
        initialValue = -2 * size.width.toFloat(),
        targetValue = 2 * size.width.toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(1000)),
        label = "shimmerOffset"
    )

    onGloballyPositioned { size = it.size }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent),
                    start = Offset(startOffsetX, 0f),
                    end = Offset(startOffsetX + size.width.toFloat(), size.height.toFloat())
                )
            )
        }
}
