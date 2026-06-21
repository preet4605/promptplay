package com.promptplay.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

val Void          = Color(0xFF08090D)
val PanelSurface  = Color(0x0BFFFFFF) // ~4.5% white overlay
val SurfaceBorder = Color(0x17FFFFFF) // ~9% white
val AccentCyan    = Color(0xFF4DE8E0)
val AccentViolet  = Color(0xFF8B6BFF)
val TextPrimary   = Color(0xFFF2F4F8)
val TextSecondary = Color(0xFF888EA0)
val TextTertiary  = Color(0xFF5B5F6C)
val NavBarBg      = Color(0xB80D0F16) // rgba(13,15,22,0.72)
val OnAccent      = Color(0xFF06070A) // text/icon color sitting on top of the gradient

val PrimaryGradient = Brush.linearGradient(
    colors = listOf(AccentCyan, AccentViolet)
)
