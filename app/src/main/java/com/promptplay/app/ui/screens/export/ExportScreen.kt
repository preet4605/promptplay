package com.promptplay.app.ui.screens.export

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ExportScreen(
    sessionId: String,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Export Screen", style = MaterialTheme.typography.displaySmall)
            Text(text = "Session: $sessionId")
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onNavigateHome) {
                Text("Done (Home)")
            }
        }
    }
}
