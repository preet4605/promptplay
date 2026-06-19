package com.promptplay.app.data.assets

import android.content.Context
import com.promptplay.app.data.models.Template
import com.promptplay.app.util.AppError
import com.promptplay.app.util.AppErrorException
import com.promptplay.app.util.DebugEvent
import com.promptplay.app.util.DebugLogger
import com.promptplay.app.util.runCatchingAppError
import kotlinx.serialization.json.Json
import java.io.IOException

class TemplateRepository(private val context: Context) {
    private var offlineTemplatesCache: List<Template>? = null
    
    fun getOfflineTemplates(): List<Template> {
        return offlineTemplatesCache ?: try {
            val jsonString = context.assets.open("templates.json").bufferedReader().use { it.readText() }
            val templates = Json.decodeFromString<List<Template>>(jsonString)
            offlineTemplatesCache = templates
            templates
        } catch (e: Exception) {
            DebugLogger.log(DebugEvent.ScriptError(message = "Failed to load offline templates", throwable = e))
            emptyList()
        }
    }
    
    suspend fun getTemplates(): List<Template> {
        val result = runCatchingAppError {
            // Simulated API call that fails to trigger the offline fallback, 
            // as specified in the plan for verifying the fallback mechanism.
            throw IOException("Simulated network failure")
        }
        
        return result.getOrElse { throwable ->
            val appError = (throwable as? AppErrorException)?.error ?: AppError.UnknownError(throwable)
            DebugLogger.log(DebugEvent.RuntimeEvent(message = "Falling back to offline templates due to $appError"))
            getOfflineTemplates()
        }
    }
}
