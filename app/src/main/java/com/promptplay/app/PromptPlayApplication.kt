package com.promptplay.app

import android.app.Application
import com.promptplay.app.di.AppContainer

import android.os.Build
import com.promptplay.app.util.FileLogger

class PromptPlayApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        
        // Environment Logging
        FileLogger.init(this)
        val maxMemory = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        FileLogger.log("SYS", "App Started. OS: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), Device: ${Build.MODEL}, Max Heap: ${maxMemory}MB")
        
        // Global Exception Handler
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            FileLogger.log("CRASH", "Uncaught Exception on ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        container.destroy()
    }
}
