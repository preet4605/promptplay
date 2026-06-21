package com.promptplay.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val PromptPlayScheme = darkColorScheme(
    background = Void,
    surface = Void,
    primary = AccentCyan,
    secondary = AccentViolet,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
)

val LocalPerformanceMode = staticCompositionLocalOf { false }

@Composable
fun PromptPlayTheme(
    darkTheme: Boolean = true,
    isHighContrastMode: Boolean = false,
    isPerformanceMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Void.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    CompositionLocalProvider(
        LocalPerformanceMode provides isPerformanceMode
    ) {
        MaterialTheme(colorScheme = PromptPlayScheme, typography = PromptPlayTypography, content = content)
    }
}
