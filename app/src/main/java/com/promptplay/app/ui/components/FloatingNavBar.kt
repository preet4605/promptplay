package com.promptplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptplay.app.ui.theme.*

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

@Composable
fun FloatingNavBar(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf(
        Triple("home", "Home", Icons.Outlined.Home),
        Triple("create", "Create", Icons.Outlined.Build),
        Triple("library", "Library", Icons.AutoMirrored.Outlined.List),
        Triple("settings", "Settings", Icons.Outlined.Settings),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(NavBarBg)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(28.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (key, label, icon) ->
            val active = key == selected
            val bgColor by animateColorAsState(
                targetValue = if (active) AccentCyan.copy(alpha = 0.12f) else Color.Transparent,
                animationSpec = tween(150),
                label = "nav_bg"
            )
            val fgColor by animateColorAsState(
                targetValue = if (active) AccentCyan else TextTertiary,
                animationSpec = tween(150),
                label = "nav_fg"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .clickable { onSelect(key) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(icon, contentDescription = label, tint = fgColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(2.dp))
                Text(label, fontFamily = Inter, fontSize = 10.sp, color = fgColor)
            }
        }
    }
}
