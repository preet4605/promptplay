package com.promptplay.app.ui.screens.assets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AssetScreen(
    sessionId: String,
    onNavigateToExport: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssetViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tabs = AssetType.entries
    val snackbarHostState = remember { SnackbarHostState() }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importAsset(uri, "Imported File")
        }
    }

    LaunchedEffect(uiState.deletedAssetMessage) {
        uiState.deletedAssetMessage?.let { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
            viewModel.clearDeletedMessage()
        }
    }

    var fullScreenAsset by remember { mutableStateOf<GeneratedAsset?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Asset Manager", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { launcher.launch("*/*") }) {
                            Icon(Icons.Default.Add, contentDescription = "Import Asset")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Search assets...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }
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

                val currentAssets = uiState.filteredAssets[uiState.selectedTab] ?: emptyList()

                if (currentAssets.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = when(uiState.selectedTab) {
                                    AssetType.IMAGE -> Icons.Default.Person
                                    AssetType.AUDIO -> Icons.Default.PlayArrow
                                    AssetType.MODEL_3D -> Icons.Default.Build
                                    AssetType.SCRIPT -> Icons.Default.List
                                },
                                contentDescription = "Empty",
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (uiState.searchQuery.isBlank()) "No assets generated yet." else "No assets found matching '${uiState.searchQuery}'.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                                onClick = { viewModel.previewAsset(asset) },
                                onLongClick = { fullScreenAsset = asset }
                            )
                        }
                    }
                }
            }

            if (uiState.previewAsset != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { viewModel.closePreview() },
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    if (uiState.assetToReplace != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Select a Replacement", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(16.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.height(300.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.replacementVariants) { variant ->
                                    Card(
                                        modifier = Modifier.aspectRatio(1f).clickable(enabled = !variant.isGenerating) {
                                            viewModel.confirmReplaceAsset(variant)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (variant.isGenerating) {
                                            ShimmerPlaceholder()
                                        } else {
                                            if (variant.type == AssetType.IMAGE) {
                                                val modelData: Any = when {
                                                    variant.localPath.startsWith("http") -> variant.localPath
                                                    variant.localPath.startsWith("file:///android_asset/") -> android.net.Uri.parse(variant.localPath)
                                                    else -> java.io.File(variant.localPath.removePrefix("file://"))
                                                }
                                                SubcomposeAsyncImage(
                                                    model = ImageRequest.Builder(LocalContext.current)
                                                        .data(modelData)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = variant.prompt,
                                                    modifier = Modifier.fillMaxSize(),
                                                    loading = { ShimmerPlaceholder() },
                                                    error = { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) }
                                                )
                                            } else {
                                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    Text("Variant generated", textAlign = TextAlign.Center)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    } else {
                        val asset = uiState.previewAsset!!
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (asset.type == AssetType.IMAGE) {
                                    val modelData: Any = when {
                                        asset.localPath.startsWith("http") -> asset.localPath
                                        asset.localPath.startsWith("file:///android_asset/") -> android.net.Uri.parse(asset.localPath)
                                        else -> java.io.File(asset.localPath.removePrefix("file://"))
                                    }
                                    SubcomposeAsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(modelData)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = asset.prompt ?: "Asset Preview",
                                        modifier = Modifier.fillMaxSize(),
                                        loading = { ShimmerPlaceholder() },
                                        error = { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) }
                                    )
                                } else {
                                    Text("Type: ${asset.type.name}\nPath: ${asset.localPath}", textAlign = TextAlign.Center)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(asset.prompt ?: "No Prompt", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            val details = listOfNotNull(
                                asset.dimensions?.let { "Dimensions: $it" },
                                asset.sizeBytes?.let { "Size: ${it / 1024} KB" }
                            ).joinToString(" • ")
                            
                            if (details.isNotEmpty()) {
                                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            
                            Spacer(modifier = Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Button(onClick = { viewModel.startReplaceAsset(asset) }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Replace")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Replace")
                                }
                                if (asset.type == AssetType.IMAGE) {
                                    Button(onClick = { 
                                        viewModel.generate3DAsset(asset)
                                        viewModel.closePreview() 
                                    }) {
                                        Icon(Icons.Default.Build, contentDescription = "Convert to 3D")
                                        Spacer(Modifier.width(8.dp))
                                        Text("Convert to 3D")
                                    }
                                }
                                FilledTonalButton(onClick = { viewModel.deleteAsset(asset) }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Delete")
                                }
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }
            
            if (fullScreenAsset != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { fullScreenAsset = null },
                    contentAlignment = Alignment.Center
                ) {
                    if (fullScreenAsset!!.type == AssetType.IMAGE) {
                        val modelData: Any = when {
                            fullScreenAsset!!.localPath.startsWith("http") -> fullScreenAsset!!.localPath
                            fullScreenAsset!!.localPath.startsWith("file:///android_asset/") -> android.net.Uri.parse(fullScreenAsset!!.localPath)
                            else -> java.io.File(fullScreenAsset!!.localPath.removePrefix("file://"))
                        }
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(modelData)
                                .crossfade(true)
                                .build(),
                            contentDescription = fullScreenAsset!!.prompt ?: "Asset Preview",
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            loading = { ShimmerPlaceholder() },
                            error = { Icon(Icons.Default.Refresh, "Error", tint = MaterialTheme.colorScheme.error) }
                        )
                    } else {
                        Text(
                            text = "No full screen preview for ${fullScreenAsset!!.type.name}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AssetThumbnailCard(
    asset: GeneratedAsset,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (asset.type == AssetType.IMAGE) {
                val modelData: Any = when {
                    asset.localPath.startsWith("http") -> asset.localPath
                    asset.localPath.startsWith("file:///android_asset/") -> android.net.Uri.parse(asset.localPath)
                    else -> java.io.File(asset.localPath.removePrefix("file://"))
                }
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(modelData)
                        .crossfade(true)
                        .build(),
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
