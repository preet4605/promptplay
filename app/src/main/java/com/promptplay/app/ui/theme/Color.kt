package com.promptplay.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

// Brand Colors
val Primary = Color(0xFF00B8D4)
val OnPrimary = Color(0xFF000000)
val PrimaryContainer = Color(0xFF00363D)
val OnPrimaryContainer = Color(0xFFE3E3E8) // Not specified, so guessing

val Secondary = Color(0xFFFF6D00)
val OnSecondary = Color(0xFFFFFFFF)
val SecondaryContainer = Color(0xFF5A1A00)
val OnSecondaryContainer = Color(0xFFE3E3E8)

val Background = Color(0xFF0A0A0F)
val OnBackground = Color(0xFFE3E3E8)
val Surface = Color(0xFF14141A)
val OnSurface = Color(0xFFE3E3E8)
val SurfaceVariant = Color(0xFF1F1F27)
val OnSurfaceVariant = Color(0xFFE3E3E8)

val Error = Color(0xFFFF1744)
val OnError = Color(0xFFFFFFFF)
val ErrorContainer = Color(0xFF93000A)
val OnErrorContainer = Color(0xFFFFDAD6)

// Light Theme approximate colors (requirements say default to dark theme but provide light theme option)
val LightPrimary = Color(0xFF00687A)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFABEDFF)
val LightOnPrimaryContainer = Color(0xFF001F26)

val LightSecondary = Color(0xFFA33900)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFDBCF)
val LightOnSecondaryContainer = Color(0xFF380D00)

val LightBackground = Color(0xFFF8F9FA)
val LightOnBackground = Color(0xFF1A1C1E)
val LightSurface = Color(0xFFF8F9FA)
val LightOnSurface = Color(0xFF1A1C1E)
val LightSurfaceVariant = Color(0xFFE1E2E4)
val LightOnSurfaceVariant = Color(0xFF42474E)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

// Gradients
val PrimaryGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF00B8D4), // Cyan
        Color(0xFF0050FF)  // Blue
    )
)
