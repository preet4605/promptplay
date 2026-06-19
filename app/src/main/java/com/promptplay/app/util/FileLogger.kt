package com.promptplay.app.util

import android.os.Environment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileLogger {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    
    // Whether logging to file is enabled. Default depends on build variant.
    var isEnabled: Boolean = true // Will be initialized correctly in init()
        set(value) {
            field = value
            prefs?.edit()?.putBoolean("FileLoggingEnabled", value)?.apply()
        }

    private var prefs: android.content.SharedPreferences? = null

    fun init(context: android.content.Context) {
        prefs = context.getSharedPreferences("PromptPlayLogging", android.content.Context.MODE_PRIVATE)
        val isDebug = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        isEnabled = prefs?.getBoolean("FileLoggingEnabled", isDebug) ?: isDebug
    }

    fun getCurrentLogFile(): File? {
        return getLogFile()
    }

    private fun getLogFile(): File? {
        if (!isEnabled) return null
        
        return try {
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val logDir = File(documentsDir, "PromptPlay/logs")
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            
            val today = dateFormat.format(Date())
            val logFile = File(logDir, "app_log_$today.txt")
            if (!logFile.exists()) {
                logFile.createNewFile()
            }
            logFile
        } catch (e: Exception) {
            android.util.Log.e("PromptPlayDebug", "Failed to access log directory", e)
            null
        }
    }

    fun log(tag: String, message: String, throwable: Throwable? = null) {
        if (!isEnabled) return
        
        scope.launch {
            val file = getLogFile() ?: return@launch
            try {
                val timestamp = timeFormat.format(Date())
                val threadName = Thread.currentThread().name
                val errorStr = throwable?.let { "\n${android.util.Log.getStackTraceString(it)}" } ?: ""
                val formattedMessage = "[$timestamp] [$threadName] [$tag] $message$errorStr\n"
                
                file.appendText(formattedMessage)
            } catch (e: Exception) {
                android.util.Log.e("PromptPlayDebug", "Failed to write to file log", e)
            }
        }
    }
}
