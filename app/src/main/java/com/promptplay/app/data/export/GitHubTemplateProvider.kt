package com.promptplay.app.data.export

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * GitHubTemplateProvider
 * As per constraints from Prompt 40, we do NOT fetch the template from GitHub at runtime.
 * We rely entirely on the offline bundled `export-template` in assets.
 * This class simply verifies the existence of the template in assets to ensure
 * offline generation is guaranteed.
 */
class GitHubTemplateProvider(private val context: Context) {
    
    suspend fun verifyOfflineTemplateExists(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val assets = context.assets.list("export-template")
            val exists = !assets.isNullOrEmpty()
            if (!exists) {
                throw IllegalStateException("Offline export-template not found in APK assets.")
            }
            true
        }
    }
}
