package com.promptplay.app.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

        // Providers
        ProviderSection("Groq", uiState.groqKey, uiState.groqKeyVisible, uiState.providerHealths["Groq"], viewModel)
        ProviderSection("Gemini", uiState.geminiKey, uiState.geminiKeyVisible, uiState.providerHealths["Gemini"], viewModel)
        ProviderSection("OpenRouter", uiState.openRouterKey, uiState.openRouterKeyVisible, uiState.providerHealths["OpenRouter"], viewModel)
        ProviderSection("HuggingFace", uiState.hfToken, uiState.hfTokenVisible, uiState.providerHealths["HuggingFace"], viewModel)

        // Pollinations
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassmorphism(shape = RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Enable Pollinations (No Key)", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = uiState.usePollinations,
                onCheckedChange = { viewModel.togglePollinations(it) }
            )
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
                Text("Test Providers")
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
fun ProviderSection(
    name: String,
    key: String,
    isVisible: Boolean,
    health: ProviderHealth?,
    viewModel: SettingsViewModel
) {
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
            Text(text = name, style = MaterialTheme.typography.titleMedium)
            HealthIndicator(health)
        }

        OutlinedTextField(
            value = key,
            onValueChange = { viewModel.updateKey(name, it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                val label = if (isVisible) "Hide" else "Show"
                TextButton(onClick = { viewModel.toggleVisibility(name) }) {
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
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
    )
}
