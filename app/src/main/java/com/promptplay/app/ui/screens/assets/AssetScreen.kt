package com.promptplay.app.ui.screens.assets

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.ui.components.PromptPlayPrimaryButton
import coil3.compose.SubcomposeAsyncImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetScreen(
    sessionId: String,
    onNavigateToExport: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssetViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tabs = AssetType.entries

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Asset Manager", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { /* Handle back if needed */ }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.importAsset() }) {
                        Icon(Icons.Default.Add, contentDescription = "Import Asset")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        bottomBar = {
            Box(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                PromptPlayPrimaryButton(
                    onClick = { onNavigateToExport(sessionId) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Export Project")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = modifier.fillMaxSize().padding(paddingValues)) {
            Column(modifier = Modifier.fillMaxSize()) {
                ScrollableTabRow(
                    selectedTabIndex = tabs.indexOf(uiState.selectedTab),
                    containerColor = Color.Transparent,
                    indicator = { tabPositions ->
                        if (tabs.indexOf(uiState.selectedTab) < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[tabs.indexOf(uiState.selectedTab)]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    divider = {}
                ) {
                    tabs.forEach { tab ->
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { 
                                val tabName = when(tab) {
                                    AssetType.IMAGE -> "Images"
                                    AssetType.AUDIO -> "Audio"
                                    AssetType.MODEL_3D -> "3D Models"
                                    AssetType.SCRIPT -> "Scripts"
                                }
                                Text(
                                    tabName,
                                    color = if (uiState.selectedTab == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val currentAssets = uiState.assets[uiState.selectedTab] ?: emptyList()

                if (currentAssets.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No assets generated yet.", style = MaterialTheme.typography.bodyLarge)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(120.dp),
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(currentAssets) { asset ->
                            AssetThumbnailCard(
                                asset = asset,
                                onClick = { viewModel.previewAsset(asset) }
                            )
                        }
                    }
                }
            }

            // Preview Overlay
            if (uiState.previewAsset != null) {
                AssetPreviewOverlay(
                    asset = uiState.previewAsset!!,
                    onClose = { viewModel.closePreview() },
                    onReplace = { 
                        viewModel.replaceAsset(it)
                        viewModel.closePreview()
                    },
                    onDelete = { 
                        viewModel.deleteAsset(it)
                        viewModel.closePreview()
                    }
                )
            }
        }
    }
}

@Composable
fun AssetThumbnailCard(
    asset: GeneratedAsset,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (asset.type == AssetType.IMAGE) {
                val modelUri = if (asset.localPath.startsWith("file://") || asset.localPath.startsWith("http")) asset.localPath else "file://${asset.localPath}"
                SubcomposeAsyncImage(
                    model = modelUri,
                    contentDescription = asset.prompt ?: "Asset Thumbnail",
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerPlaceholder() },
                    error = { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) }
                )
            } else {
                Text(
                    text = "ID:\n${asset.id.take(4)}...",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun AssetPreviewOverlay(
    asset: GeneratedAsset,
    onClose: () -> Unit,
    onReplace: (GeneratedAsset) -> Unit,
    onDelete: (GeneratedAsset) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clickable { /* Prevent closing when clicking card */ },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Asset Preview", style = MaterialTheme.typography.titleLarge)
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (asset.type == AssetType.IMAGE) {
                        val modelUri = if (asset.localPath.startsWith("file://") || asset.localPath.startsWith("http")) asset.localPath else "file://${asset.localPath}"
                        SubcomposeAsyncImage(
                            model = modelUri,
                            contentDescription = asset.prompt ?: "Asset Preview",
                            modifier = Modifier.fillMaxSize(),
                            loading = { ShimmerPlaceholder() },
                            error = { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) }
                        )
                    } else {
                        Text("Type: ${asset.type.name}\nPath: ${asset.localPath}", textAlign = TextAlign.Center)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = { onReplace(asset) },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Replace", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(
                        onClick = { onDelete(asset) },
                        modifier = Modifier.background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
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
