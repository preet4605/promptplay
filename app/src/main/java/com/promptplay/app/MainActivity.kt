package com.promptplay.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.promptplay.app.ui.theme.PromptPlayTheme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val prefs = EncryptedSharedPreferences.create(
            this,
            "api_keys_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        setContent {
            val isHighContrastMode = remember { mutableStateOf(prefs.getString("pref_high_contrast_mode", "false")?.toBoolean() ?: false) }
            val isPerformanceMode = remember { mutableStateOf(prefs.getString("pref_performance_mode", "false")?.toBoolean() ?: false) }
            val themePreference = remember { mutableStateOf(prefs.getString("theme_preference", "System") ?: "System") }

            val listener = remember {
                SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
                    when (key) {
                        "pref_high_contrast_mode" -> isHighContrastMode.value = sharedPreferences.getString(key, "false")?.toBoolean() ?: false
                        "pref_performance_mode" -> isPerformanceMode.value = sharedPreferences.getString(key, "false")?.toBoolean() ?: false
                        "theme_preference" -> themePreference.value = sharedPreferences.getString(key, "System") ?: "System"
                    }
                }
            }
            DisposableEffect(prefs, listener) {
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose {
                    prefs.unregisterOnSharedPreferenceChangeListener(listener)
                }
            }

            val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (themePreference.value) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemDark
            }

            PromptPlayTheme(
                darkTheme = darkTheme,
                isHighContrastMode = isHighContrastMode.value,
                isPerformanceMode = isPerformanceMode.value
            ) {
                PromptPlayApp()
            }
        }
    }
}
