package com.promptplay.app

import android.app.Application
import com.promptplay.app.di.AppContainer

import android.os.Build
import com.promptplay.app.util.logging.AppLogger
import com.promptplay.app.util.logging.LogDomain
import android.content.ComponentCallbacks2

class PromptPlayApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        
        // Environment Logging
        AppLogger.init(this)
        val maxMemory = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        AppLogger.i(LogDomain.SYSTEM, "App Started. OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), Device: ${Build.MODEL}, Max Heap: ${maxMemory}MB")
        
        // Global Exception Handler
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLogger.fatal(LogDomain.APP, "Uncaught Exception on ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val levelStr = when (level) {
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "RUNNING_MODERATE"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "RUNNING_LOW"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "RUNNING_CRITICAL"
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "UI_HIDDEN"
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
            ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "MODERATE"
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "COMPLETE"
            else -> "UNKNOWN ($level)"
        }
        AppLogger.w(LogDomain.SYSTEM, "onTrimMemory called with level: $levelStr")
    }

    override fun onTerminate() {
        super.onTerminate()
        AppLogger.i(LogDomain.LIFECYCLE, "App Terminated")
        container.destroy()
    }
}
