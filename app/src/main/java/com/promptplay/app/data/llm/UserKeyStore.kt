package com.promptplay.app.data.llm

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class UserKeyStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "api_keys_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveKey(providerName: String, key: String) {
        sharedPreferences.edit().putString(providerName, key).apply()
    }

    fun getKey(providerName: String): String? {
        return sharedPreferences.getString(providerName, null)
    }

    fun removeKey(providerName: String) {
        sharedPreferences.edit().remove(providerName).apply()
    }
}
