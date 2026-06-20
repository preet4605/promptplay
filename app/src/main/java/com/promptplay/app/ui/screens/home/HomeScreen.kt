package com.promptplay.app.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.promptplay.app.R
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.ui.components.PromptPlayCard
import com.promptplay.app.ui.components.PromptPlayPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToPrompt: () -> Unit,
    onNavigateToPreview: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PromptPlay", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToPrompt,
                containerColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = "New Game")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("New Game")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Text(
                "Recent Projects",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (uiState.recentProjects.isEmpty()) {
                EmptyStateIllustration()
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.recentProjects) { project ->
                        ProjectCard(project, onClick = { onNavigateToPreview(project.id) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Templates",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(uiState.templates) { template ->
                    TemplateCard(template, onClick = onNavigateToPrompt)
                }
            }
        }
    }
}

@Composable
fun EmptyStateIllustration() {
    val transition = rememberInfiniteTransition(label = "floating")
    val floatY by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "yOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_state),
                contentDescription = "No projects illustration",
                modifier = Modifier
                    .size(160.dp)
                    .graphicsLayer { translationY = floatY }
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("No projects yet. Let's build something!", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProjectCard(
    project: ProjectItem,
    onClick: () -> Unit
) {
    PromptPlayCard(
        onClick = onClick,
        modifier = Modifier.width(200.dp).height(120.dp)
    ) {
        Column {
            if (project.thumbnail != null) {
                val modelUri = if (project.thumbnail.startsWith("file://") || project.thumbnail.startsWith("http")) project.thumbnail else "file://${project.thumbnail}"
                SubcomposeAsyncImage(
                    model = modelUri,
                    contentDescription = project.title,
                    modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                    loading = { ShimmerPlaceholder() },
                    error = { Box(modifier=Modifier.fillMaxSize(), contentAlignment=Alignment.Center) { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            if (project.thumbnail == null) {
                Spacer(modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(project.mode, style = MaterialTheme.typography.labelSmall)
                Text(project.lastEdited, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun TemplateCard(template: TemplateItem, onClick: () -> Unit) {
    PromptPlayCard(
        onClick = onClick,
        modifier = Modifier.width(160.dp).height(100.dp)
    ) {
        Column {
            if (template.thumbnail != null) {
                val modelUri = if (template.thumbnail.startsWith("file://") || template.thumbnail.startsWith("http")) template.thumbnail else "file://${template.thumbnail}"
                SubcomposeAsyncImage(
                    model = modelUri,
                    contentDescription = template.title,
                    modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                    loading = { ShimmerPlaceholder() },
                    error = { Box(modifier=Modifier.fillMaxSize(), contentAlignment=Alignment.Center) { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(template.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            if (template.thumbnail == null) {
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(template.genre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ShimmerPlaceholder() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "translate"
    )

    val brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    )
}
