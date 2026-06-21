package com.promptplay.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.SubcomposeAsyncImage
import com.promptplay.app.ui.components.GlassCard
import com.promptplay.app.ui.components.GradientButton
import com.promptplay.app.ui.components.HeroGlyph
import com.promptplay.app.ui.theme.*

@Composable
fun HomeScreen(
    onNavigateToPrompt: () -> Unit,
    onNavigateToPreview: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Void)
            .verticalScroll(rememberScrollState())
            .padding(top = 48.dp, bottom = 120.dp, start = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Top row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI GAME STUDIO", style = PromptPlayTypography.labelSmall, color = AccentCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text("PromptPlay", style = PromptPlayTypography.headlineSmall, color = TextPrimary)
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = TextPrimary)
            }
        }



        // Hero GlassCard
        GlassCard(glow = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HeroGlyph(modifier = Modifier.padding(vertical = 16.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("No projects yet", style = PromptPlayTypography.bodyMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Describe a game in plain words. Watch it compile.",
                    style = PromptPlayTypography.bodySmall,
                    color = TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                GradientButton("New Game", Icons.Outlined.Add, onClick = onNavigateToPrompt)
            }
        }



        // Templates Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Templates", style = PromptPlayTypography.titleMedium, color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { }) {
                Text("See all", style = PromptPlayTypography.bodySmall, color = TextSecondary)
                Icon(Icons.Outlined.ChevronRight, contentDescription = "See all", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }



        // Templates grid (simulated as horizontal row for now, or LazyRow)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(uiState.templates) { template ->
                val isWelcome = template.title.contains("Welcome", ignoreCase = true)
                val icon = if (isWelcome) Icons.Filled.AutoAwesome else Icons.Filled.Build
                val color = if (isWelcome) AccentCyan else AccentViolet

                GlassCard(modifier = Modifier.width(160.dp).clickable { onNavigateToPrompt() }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(color.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(template.title, style = PromptPlayTypography.titleSmall, color = TextPrimary, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("TEMPLATE", style = PromptPlayTypography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
