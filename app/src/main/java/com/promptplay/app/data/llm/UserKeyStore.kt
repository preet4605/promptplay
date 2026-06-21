package com.promptplay.app.data.llm

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import com.promptplay.app.util.logging.AppLogger
import com.promptplay.app.util.logging.LogDomain

class UserKeyStore(context: Context) {

    /** Emits `true` when encrypted prefs had to be wiped and re-created.
     *  The UI should observe this and prompt the user to re-enter their API keys. */
    private val _keysWiped = MutableStateFlow(false)
    val keysWiped: StateFlow<Boolean> = _keysWiped.asStateFlow()

    private val sharedPreferences = try {
        createEncryptedPrefs(context)
    } catch (e: Exception) {
        AppLogger.e(
            LogDomain.STORAGE,
            "Failed to initialize EncryptedSharedPreferences — will attempt recovery.",
            e
        )
        try {
            // ---- RECOVERY: delete corrupted prefs + stale keystore entry ----
            val prefsFile = java.io.File(context.filesDir.parentFile, "shared_prefs/api_keys_prefs.xml")
            if (prefsFile.exists()) {
                AppLogger.w(
                    LogDomain.STORAGE,
                    "WIPING all stored API keys: deleting ${prefsFile.absolutePath} due to encryption failure. " +
                        "User will need to re-enter API keys."
                )
                prefsFile.delete()
            }
            val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            keyStore.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)

            val freshPrefs = createEncryptedPrefs(context)
            // Signal that all keys have been wiped
            _keysWiped.value = true
            freshPrefs
        } catch (recoverEx: Exception) {
            AppLogger.fatal(
                LogDomain.STORAGE,
                "Recovery also failed — falling back to unencrypted SharedPreferences.",
                recoverEx
            )
            _keysWiped.value = true
            context.getSharedPreferences("api_keys_prefs_fallback", Context.MODE_PRIVATE)
        }
    }

    /** Call from the UI after the user has acknowledged the wipe notification. */
    fun acknowledgeKeysWiped() {
        _keysWiped.value = false
    }

    fun saveKey(providerName: String, key: String) {
        AppLogger.i(LogDomain.STORAGE, "Saving API Key for $providerName")
        sharedPreferences.edit().putString(providerName, key).apply()
    }

    fun getKey(providerName: String): String? {
        return sharedPreferences.getString(providerName, null)
    }

    fun removeKey(providerName: String) {
        AppLogger.i(LogDomain.STORAGE, "Removing API Key for $providerName")
        sharedPreferences.edit().remove(providerName).apply()
    }

    // --- New Settings Preferences ---

    private val _themePreference = MutableStateFlow(sharedPreferences.getString("theme_preference", "System") ?: "System")
    val themePreference: StateFlow<String> = _themePreference.asStateFlow()

    fun setThemePreference(theme: String) {
        sharedPreferences.edit().putString("theme_preference", theme).apply()
        _themePreference.value = theme
    }

    private val _defaultTextProvider = MutableStateFlow(sharedPreferences.getString("default_text_provider", "") ?: "")
    val defaultTextProvider: StateFlow<String> = _defaultTextProvider.asStateFlow()

    fun setDefaultTextProvider(providerName: String) {
        sharedPreferences.edit().putString("default_text_provider", providerName).apply()
        _defaultTextProvider.value = providerName
        // Also update provider_order for ProviderManager priority strategy
        sharedPreferences.edit().putString("provider_order", providerName).apply()
    }

    private val _llmTemperature = MutableStateFlow(sharedPreferences.getFloat("llm_temperature", 0.7f))
    val llmTemperature: StateFlow<Float> = _llmTemperature.asStateFlow()

    fun setLlmTemperature(temp: Float) {
        sharedPreferences.edit().putFloat("llm_temperature", temp).apply()
        _llmTemperature.value = temp
    }

    private val _imageResolution = MutableStateFlow(sharedPreferences.getString("image_resolution", "1024x1024") ?: "1024x1024")
    val imageResolution: StateFlow<String> = _imageResolution.asStateFlow()

    fun setImageResolution(res: String) {
        sharedPreferences.edit().putString("image_resolution", res).apply()
        _imageResolution.value = res
    }

    fun getProviderModel(providerName: String): String? {
        return sharedPreferences.getString("${providerName}_Model", null)
    }

    fun setProviderModel(providerName: String, model: String) {
        sharedPreferences.edit().putString("${providerName}_Model", model).apply()
    }

    companion object {
        private fun createEncryptedPrefs(context: Context): android.content.SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            return EncryptedSharedPreferences.create(
                context,
                "api_keys_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }
}
