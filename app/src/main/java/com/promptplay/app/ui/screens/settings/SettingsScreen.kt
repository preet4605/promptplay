package com.promptplay.app.ui.screens.settings

import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.promptplay.app.data.llm.ProviderHealth
import com.promptplay.app.data.llm.ProviderStatus
import com.promptplay.app.ui.components.PromptPlayPrimaryButton
import com.promptplay.app.ui.components.GlassCard
import com.promptplay.app.ui.components.SegmentedControl
import com.promptplay.app.ui.components.SegmentOption
import com.promptplay.app.ui.components.GradientSlider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    LaunchedEffect(Unit) {
        viewModel.calculateAppVersion()
        viewModel.calculateCacheSize()
    }

    var isKeylessExpanded by remember { mutableStateOf(true) }
    var isApiKeyExpanded by remember { mutableStateOf(false) }

    if (uiState.testSummary != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearTestSummary() },
            title = { Text("Connection Test") },
            text = { Text(uiState.testSummary ?: "") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearTestSummary() }) {
                    Text("OK")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            Text(
                text = "LLM Providers",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            AccordionHeader(
                title = "Keyless Providers",
                isExpanded = isKeylessExpanded,
                onClick = { isKeylessExpanded = !isKeylessExpanded }
            )
            
            AnimatedVisibility(visible = isKeylessExpanded) {
                Column {
                    uiState.keylessProviders.forEach { provider ->
                        KeylessProviderSection(provider = provider, viewModel = viewModel)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            AccordionHeader(
                title = "API Key Providers",
                isExpanded = isApiKeyExpanded,
                onClick = { isApiKeyExpanded = !isApiKeyExpanded }
            )

            AnimatedVisibility(visible = isApiKeyExpanded) {
                Column {
                    uiState.apiKeyProviders.forEach { provider ->
                        ProviderSection(provider = provider, uiState = uiState, viewModel = viewModel)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App Theme
            Text(
                text = "App Theme",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            SegmentedControl(
                options = listOf(
                    SegmentOption("System", "System"),
                    SegmentOption("Light", "Light"),
                    SegmentOption("Dark", "Dark")
                ),
                selected = uiState.themePreference,
                onSelect = { viewModel.setThemePreference(it) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Generation Defaults
            Text(
                text = "Generation Defaults",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                // Default Provider Dropdown (Simple version using OutlinedTextField)
                OutlinedTextField(
                    value = uiState.defaultTextProvider,
                    onValueChange = { viewModel.setDefaultTextProvider(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Default Text Provider (Exact Name)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Temperature Slider
                Text(text = "Temperature: ${String.format("%.2f", uiState.llmTemperature)}")
                GradientSlider(
                    value = uiState.llmTemperature,
                    onValueChange = { viewModel.setLlmTemperature(it) },
                    valueRange = 0f..2f
                )

                // Resolution
                OutlinedTextField(
                    value = uiState.imageResolution,
                    onValueChange = { viewModel.setImageResolution(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Default Image Resolution") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Freesound Configuration
            Text(
                text = "Freesound API",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                OutlinedTextField(
                    value = uiState.freesoundApiKey,
                    onValueChange = { viewModel.updateFreesoundApiKey(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Freesound API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp)
                )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearKeys() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Keys", color = com.promptplay.app.ui.theme.AccentCyan)
                }
                PromptPlayPrimaryButton(
                    onClick = { viewModel.testProviders() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Test All")
                }
            }

            if (uiState.isTesting) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Appearance & Performance Section
            Text(
                text = "Appearance & Performance",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Performance Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = uiState.isPerformanceMode,
                        onCheckedChange = { viewModel.togglePerformanceMode(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "High Contrast Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = uiState.isHighContrastMode,
                        onCheckedChange = { viewModel.toggleHighContrastMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = com.promptplay.app.ui.theme.AccentCyan,
                            checkedTrackColor = com.promptplay.app.ui.theme.AccentViolet.copy(alpha = 0.5f)
                        )
                    )
                }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Storage Section
            Text(
                text = "Storage",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                Text(
                    text = String.format("Cache Size: %.2f MB", uiState.cacheSizeMb),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Clear Cache",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            viewModel.clearCache()
                            Toast.makeText(context, "Cache Cleared", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Logs
            PromptPlayPrimaryButton(
                onClick = {
                    viewModel.exportLogs(context) { uri ->
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_STREAM, uri)
                            type = "application/zip"
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Logs"))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = "Export icon", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Logs")
            }

            Spacer(modifier = Modifier.height(32.dp))
            
            // About Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "About PromptPlay",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.appVersion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Text(
                        text = "Privacy Policy",
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                try { uriHandler.openUri("https://promptplay.app/privacy") } catch (e: Exception) {}
                            }
                    )
                    Text(
                        text = "Terms of Service",
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                try { uriHandler.openUri("https://promptplay.app/terms") } catch (e: Exception) {}
                            }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
@Composable
fun AccordionHeader(
    title: String,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(if (isExpanded) 180f else 0f, label = "accordion_icon_rotation")
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Expand/Collapse",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.rotate(rotation)
        )
    }
}

@Composable
fun KeylessProviderSection(
    provider: KeylessProviderSetting,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = provider.name, style = MaterialTheme.typography.bodyLarge)
                HealthIndicator(provider.health)
            }
            Switch(
                checked = provider.enabled,
                onCheckedChange = { viewModel.toggleKeyless(provider.name, it) }
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "More Info",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(provider.url))
                        context.startActivity(intent)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        }
    }
}

@Composable
fun ProviderSection(
    provider: ProviderSetting,
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Avatar
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = provider.name.firstOrNull()?.toString()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                Text(text = provider.name, style = MaterialTheme.typography.titleMedium)
                
                HealthIndicator(provider.health)
                
                // Latency Display
                val latency = provider.health?.latencyMs ?: 0L
                if (latency > 0) {
                    val color = if (latency < 500) Color.Green else if (latency < 1500) Color(0xFFFFA500) else Color.Red
                    Text(
                        text = "${latency}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = color
                    )
                }
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { viewModel.moveProviderUp(provider.name) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up")
                }
                IconButton(
                    onClick = { viewModel.moveProviderDown(provider.name) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down")
                }
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (provider.key.isNotEmpty() || provider.name == "Custom API") {
                Text(
                    text = "Test Connection",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.testConnection(provider.name) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(
                text = "Get API Key",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(provider.url))
                        context.startActivity(intent)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        OutlinedTextField(
            value = provider.key,
            onValueChange = { viewModel.updateKey(provider.name, it) },
            modifier = Modifier.fillMaxWidth(),
            label = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("API Key")
                    if (provider.key.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.CheckCircle, contentDescription = "Saved", modifier = Modifier.size(16.dp), tint = Color.Green)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Saved", color = Color.Green, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            singleLine = true,
            visualTransformation = if (provider.isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(provider.key))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Copy")
                    }
                    TextButton(onClick = { viewModel.toggleVisibility(provider.name) }) {
                        Text(text = if (provider.isVisible) "Hide" else "Show")
                    }
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
        
        if (provider.name == "Cloudflare") {
            OutlinedTextField(
                value = uiState.cloudflareAccountId,
                onValueChange = { viewModel.updateCloudflareAccountId(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Account ID") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }
        
        if (provider.name == "Custom API") {
            OutlinedTextField(
                value = uiState.customApiBaseUrl,
                onValueChange = { viewModel.updateCustomApiBaseUrl(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Base URL (e.g., http://localhost:11434/v1/chat/completions)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = uiState.customApiModelName,
                onValueChange = { viewModel.updateCustomApiModelName(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Model Name (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        } else {
            OutlinedTextField(
                value = provider.modelName,
                onValueChange = { viewModel.updateProviderModel(provider.name, it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Model Override (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }
        }
    }
}
@Composable
fun HealthIndicator(health: ProviderHealth?) {
    val color by animateColorAsState(
        targetValue = when {
            health == null -> Color.Gray
            health.status == ProviderStatus.HEALTHY && health.lastSuccessTimeMs > 0 -> Color.Green
            health.status == ProviderStatus.UNHEALTHY -> Color.Red
            else -> Color.Gray
        }, label = "HealthColor"
    )

    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

fun Modifier.glassmorphism(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp)
): Modifier = this
    .clip(shape)
    .background(com.promptplay.app.ui.theme.PanelSurface)
    .border(1.dp, com.promptplay.app.ui.theme.SurfaceBorder, shape)
