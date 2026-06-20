package com.promptplay.app.data.llm

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserKeyStore(context: Context) {

    /** Emits `true` when encrypted prefs had to be wiped and re-created.
     *  The UI should observe this and prompt the user to re-enter their API keys. */
    private val _keysWiped = MutableStateFlow(false)
    val keysWiped: StateFlow<Boolean> = _keysWiped.asStateFlow()

    private val sharedPreferences = try {
        createEncryptedPrefs(context)
    } catch (e: Exception) {
        android.util.Log.e(
            "UserKeyStore",
            "Failed to initialize EncryptedSharedPreferences — will attempt recovery.",
            e
        )
        try {
            // ---- RECOVERY: delete corrupted prefs + stale keystore entry ----
            val prefsFile = java.io.File(context.filesDir.parentFile, "shared_prefs/api_keys_prefs.xml")
            if (prefsFile.exists()) {
                android.util.Log.w(
                    "UserKeyStore",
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
            android.util.Log.e(
                "UserKeyStore",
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
        sharedPreferences.edit().putString(providerName, key).apply()
    }

    fun getKey(providerName: String): String? {
        return sharedPreferences.getString(providerName, null)
    }

    fun removeKey(providerName: String) {
        sharedPreferences.edit().remove(providerName).apply()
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
