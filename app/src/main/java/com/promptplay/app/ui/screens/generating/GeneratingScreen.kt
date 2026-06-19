package com.promptplay.app.ui.screens.generating

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun GeneratingScreen(
    sessionId: String,
    modifier: Modifier = Modifier
) {
    // Similar to PlanningScreen, but for final generation phase
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Generating Game...", style = MaterialTheme.typography.titleLarge)
    }
}
