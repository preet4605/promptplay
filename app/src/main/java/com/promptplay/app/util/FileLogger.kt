package com.promptplay.app.util

import com.promptplay.app.util.logging.AppLogger
import com.promptplay.app.util.logging.DiskLogDispatcher
import com.promptplay.app.util.logging.LogDomain
import java.io.File

object FileLogger {

    var isEnabled: Boolean = true
        set(value) {
            field = value
            prefs?.edit()?.putBoolean("FileLoggingEnabled", value)?.apply()
        }

    private var prefs: android.content.SharedPreferences? = null

    fun init(context: android.content.Context) {
        prefs = context.getSharedPreferences("PromptPlayLogging", android.content.Context.MODE_PRIVATE)
        val isDebug = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        isEnabled = prefs?.getBoolean("FileLoggingEnabled", isDebug) ?: isDebug
        
        AppLogger.init(context)
    }

    fun getCurrentLogFile(): File? {
        return DiskLogDispatcher.getCurrentLogFile()
    }

    fun log(tag: String, message: String, throwable: Throwable? = null) {
        if (!isEnabled) return
        AppLogger.d(LogDomain.APP, "[$tag] $message", throwable)
    }
}
