package com.promptplay.app.util.logging

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object DiskLogDispatcher {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val logChannel = Channel<LogEntry>(Channel.UNLIMITED)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    
    private var isInitialized = AtomicBoolean(false)
    private var isEnabled = true
    private var currentLogFile: File? = null
    private var logDir: File? = null

    private const val MAX_FILE_SIZE = 5 * 1024 * 1024L // 5 MB
    private const val MAX_RETENTION_DAYS = 5
    private const val BUFFER_FLUSH_INTERVAL_MS = 500L
    private const val MAX_BUFFER_SIZE = 100

    fun init(context: Context) {
        if (isInitialized.getAndSet(true)) return

        val prefs = context.getSharedPreferences("PromptPlayLogging", Context.MODE_PRIVATE)
        val isDebug = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        isEnabled = prefs.getBoolean("FileLoggingEnabled", isDebug)
        
        if (isEnabled) {
            setupLogDir()
            cleanOldLogs()
            startDispatcher()
        }
    }

    private fun setupLogDir() {
        try {
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            logDir = File(documentsDir, "PromptPlay/logs").apply {
                if (!exists()) mkdirs()
            }
            updateCurrentLogFile()
        } catch (e: Exception) {
            Log.e("DiskLogDispatcher", "Failed to setup log dir", e)
        }
    }

    private fun updateCurrentLogFile() {
        val dir = logDir ?: return
        val today = dateFormat.format(Date())
        var file = File(dir, "app_log_$today.txt")
        
        var part = 1
        while (file.exists() && file.length() >= MAX_FILE_SIZE) {
            file = File(dir, "app_log_${today}_part$part.txt")
            part++
        }
        
        if (!file.exists()) {
            file.createNewFile()
        }
        currentLogFile = file
    }

    private fun cleanOldLogs() {
        val dir = logDir ?: return
        val cutoff = System.currentTimeMillis() - (MAX_RETENTION_DAYS * 24 * 60 * 60 * 1000L)
        
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith("app_log_") && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    fun dispatch(entry: LogEntry) {
        if (!isEnabled || !isInitialized.get()) return
        logChannel.trySend(entry)
    }

    private fun startDispatcher() {
        scope.launch {
            val buffer = mutableListOf<LogEntry>()
            var lastFlushTime = System.currentTimeMillis()

            while (true) {
                val entry = logChannel.tryReceive().getOrNull()
                
                if (entry != null) {
                    buffer.add(entry)
                }

                val now = System.currentTimeMillis()
                val shouldFlush = buffer.isNotEmpty() && 
                    (buffer.size >= MAX_BUFFER_SIZE || (now - lastFlushTime >= BUFFER_FLUSH_INTERVAL_MS))

                if (shouldFlush) {
                    flushBuffer(buffer)
                    buffer.clear()
                    lastFlushTime = now
                }

                if (entry == null) {
                    delay(50) // Short delay to prevent busy waiting
                }
            }
        }
    }

    private fun flushBuffer(entries: List<LogEntry>) {
        val file = currentLogFile ?: return
        
        if (file.length() >= MAX_FILE_SIZE) {
            updateCurrentLogFile()
        }
        
        val actualFile = currentLogFile ?: return

        try {
            FileOutputStream(actualFile, true).use { fos ->
                OutputStreamWriter(fos).use { writer ->
                    for (entry in entries) {
                        val timestampStr = timeFormat.format(Date(entry.timestamp))
                        val levelStr = entry.level.name
                        val domainStr = entry.domain.name
                        val threadStr = entry.threadName
                        
                        writer.append("[$timestampStr] [$levelStr] [$domainStr] [$threadStr] ${entry.message}\n")
                        
                        entry.throwable?.let {
                            writer.append(Log.getStackTraceString(it))
                            writer.append("\n")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("DiskLogDispatcher", "Failed to flush logs to disk", e)
        }
    }

    fun getCurrentLogFile(): File? = currentLogFile
}
