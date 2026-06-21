package com.promptplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.promptplay.app.ui.theme.*

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .let { if (glow) it.shadow(24.dp, shape, ambientColor = AccentCyan.copy(alpha = 0.25f), spotColor = AccentCyan.copy(alpha = 0.25f)) else it }
            .clip(shape)
            .background(PanelSurface)
            .border(1.dp, if (glow) AccentCyan.copy(alpha = 0.35f) else SurfaceBorder, shape),
        content = content,
    )
}
