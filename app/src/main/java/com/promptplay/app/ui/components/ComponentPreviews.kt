package com.promptplay.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.promptplay.app.ui.theme.PromptPlayTheme

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0F)
@Composable
fun PromptPlayComponentsPreview() {
    PromptPlayTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PromptPlayPrimaryButton(onClick = {}) {
                Text("Primary Button")
            }
            PromptPlaySecondaryButton(onClick = {}) {
                Text("Secondary Button")
            }
            PromptPlayOutlinedButton(onClick = {}) {
                Text("Outlined Button")
            }
            PromptPlayCard(onClick = {}) {
                Text("Glassmorphism Card")
            }
        }
    }
}
