package com.promptplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.promptplay.app.util.AppError

@Composable
fun InlineErrorView(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    lastRetryTime: Long? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = error.toUserFriendlyMessage(),
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            if (error is AppError.ProviderExhausted && error.diagnostics.isNotEmpty()) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .background(
                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.1f), 
                            androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text("Diagnostic Details:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(bottom = 8.dp))
                    error.diagnostics.forEach { diag ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            val color = if (diag.status == com.promptplay.app.util.DiagnosticStatus.ATTEMPTED) 
                                MaterialTheme.colorScheme.error 
                            else 
                                MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                            Text(
                                text = "• ${diag.providerName}: ", 
                                style = MaterialTheme.typography.labelSmall, 
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = diag.reason, 
                                style = MaterialTheme.typography.labelSmall, 
                                color = color
                            )
                        }
                    }
                }
            }
            
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Retry")
            }
            
            if (lastRetryTime != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val format = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                val timeStr = format.format(java.util.Date(lastRetryTime))
                Text(
                    text = "Last retry at $timeStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                )
            }
        }
    }
}
