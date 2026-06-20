package com.promptplay.app.ui.screens.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptplay.app.data.export.GitHubActionsExporter
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    sessionId: String,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExportViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val outputZipFile = remember { File(context.cacheDir, "export_$sessionId.zip") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export Project") },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Export your game or share the source code.",
                style = MaterialTheme.typography.bodyLarge
            )
            
            Text(
                text = "Estimated size: ${viewModel.estimatedSize.collectAsStateWithLifecycle().value}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Save Card
            ExportOptionCard(
                title = "Save ZIP",
                description = "Save the complete Android Studio project as a ZIP file.",
                icon = { Icon(Icons.Default.ArrowDropDown, contentDescription = "Save ZIP") },
                onClick = { viewModel.exportSave(sessionId, outputZipFile) },
                isLoading = state is ExportState.InProgress && (state as ExportState.InProgress).type == ExportType.SAVE
            )
            
            // Share Card
            ExportOptionCard(
                title = "Share",
                description = "Share the ZIP file via Android Sharesheet.",
                icon = { Icon(Icons.Default.Share, contentDescription = "Share") },
                onClick = { viewModel.exportShare(sessionId, outputZipFile) },
                isLoading = state is ExportState.InProgress && (state as ExportState.InProgress).type == ExportType.SHARE
            )

            // Android Studio Card
            ExportOptionCard(
                title = "Export to Android Studio",
                description = "Export directly for Android Studio.",
                icon = { Icon(Icons.Default.Settings, contentDescription = "Export to Android Studio") },
                onClick = { viewModel.exportAndroidStudio(sessionId, outputZipFile) },
                isLoading = state is ExportState.InProgress && (state as ExportState.InProgress).type == ExportType.ANDROID_STUDIO
            )

            // GitHub Actions Card
            ExportOptionCard(
                title = "Copy GitHub Actions",
                description = "Copy the CI/CD workflow for building your game APK.",
                icon = { Icon(Icons.Default.Settings, contentDescription = "Copy GitHub Actions") },
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("GitHub Actions Workflow", GitHubActionsExporter.generateWorkflowYaml())
                    clipboard.setPrimaryClip(clip)
                    viewModel.copyGitHubActions()
                },
                isLoading = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            // State Handling
            when (val currentState = state) {
                is ExportState.Idle -> { /* Nothing */ }
                is ExportState.InProgress -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(currentState.message)
                        LinearProgressIndicator(
                            progress = { currentState.progress },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                }
                is ExportState.Success -> {
                    AnimatedVisibility(visible = true) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(currentState.message, style = MaterialTheme.typography.bodyLarge)
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            when (currentState.type) {
                                ExportType.SHARE -> {
                                    Button(onClick = {
                                        currentState.file?.let { file ->
                                            shareFile(context, file)
                                        }
                                    }) {
                                        Text("Open Sharesheet")
                                    }
                                }
                                ExportType.SAVE, ExportType.ANDROID_STUDIO -> {
                                    Button(onClick = {
                                        currentState.file?.let { file ->
                                            openFile(context, file)
                                        }
                                    }) {
                                        Text("Open File")
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }
                is ExportState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Error: ${currentState.error}",
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.resetState() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Dismiss", color = MaterialTheme.colorScheme.onError)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = onNavigateHome, modifier = Modifier.fillMaxWidth()) {
                Text("Done (Home)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportOptionCard(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = !isLoading
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }
    }
}

private fun shareFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Project"))
}

private fun openFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/zip")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Open Project"))
}
