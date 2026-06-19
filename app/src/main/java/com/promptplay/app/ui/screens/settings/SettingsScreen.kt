package com.promptplay.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.promptplay.app.data.llm.ProviderHealth
import com.promptplay.app.data.llm.ProviderStatus
import com.promptplay.app.ui.components.PromptPlayPrimaryButton
import com.promptplay.app.ui.components.glassmorphism

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    var isKeylessExpanded by remember { mutableStateOf(true) }
    var isApiKeyExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        
        Text(
            text = "LLM Providers",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        // Keyless Providers Accordion
        AccordionHeader(
            title = "Keyless Providers",
            isExpanded = isKeylessExpanded,
            onClick = { isKeylessExpanded = !isKeylessExpanded }
        )
        
        AnimatedVisibility(visible = isKeylessExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.keylessProviders.forEach { provider ->
                    KeylessProviderSection(provider = provider, viewModel = viewModel)
                }
            }
        }

        // API Key Providers Accordion
        AccordionHeader(
            title = "API Key Providers",
            isExpanded = isApiKeyExpanded,
            onClick = { isApiKeyExpanded = !isApiKeyExpanded }
        )

        AnimatedVisibility(visible = isApiKeyExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.apiKeyProviders.forEach { provider ->
                    ProviderSection(provider = provider, viewModel = viewModel)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PromptPlayPrimaryButton(
                onClick = { viewModel.clearKeys() },
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear Keys")
            }
            PromptPlayPrimaryButton(
                onClick = { viewModel.testProviders() },
                modifier = Modifier.weight(1f)
            ) {
                Text("Test")
            }
        }

        if (uiState.isTesting) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        uiState.testResult?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassmorphism(shape = RoundedCornerShape(16.dp))
            .padding(16.dp),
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
}

@Composable
fun ProviderSection(
    provider: ProviderSetting,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassmorphism(shape = RoundedCornerShape(16.dp))
            .padding(16.dp),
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
                Text(text = provider.name, style = MaterialTheme.typography.titleMedium)
                HealthIndicator(provider.health)
            }
            
            Text(
                text = "Get API Key",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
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
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (provider.isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                val label = if (provider.isVisible) "Hide" else "Show"
                TextButton(onClick = { viewModel.toggleVisibility(provider.name) }) {
                    Text(text = label)
                }
            },
            shape = RoundedCornerShape(12.dp)
        )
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
