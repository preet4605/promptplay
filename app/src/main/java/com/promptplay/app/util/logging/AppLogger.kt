package com.promptplay.app.util.logging

import android.content.Context
import android.util.Log

object AppLogger {

    fun init(context: Context) {
        DiskLogDispatcher.init(context)
    }

    fun v(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.VERBOSE, domain, message, throwable)
    }

    fun d(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.DEBUG, domain, message, throwable)
    }

    fun i(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.INFO, domain, message, throwable)
    }

    fun w(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.WARN, domain, message, throwable)
    }

    fun e(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.ERROR, domain, message, throwable)
    }

    fun fatal(domain: LogDomain, message: String, throwable: Throwable? = null) {
        log(LogLevel.FATAL, domain, message, throwable)
    }

    private fun log(level: LogLevel, domain: LogDomain, message: String, throwable: Throwable?) {
        // 1. Log to logcat (always for debugging active runs)
        val tag = "PromptPlay_${domain.name}"
        when (level) {
            LogLevel.VERBOSE -> Log.v(tag, message, throwable)
            LogLevel.DEBUG -> Log.d(tag, message, throwable)
            LogLevel.INFO -> Log.i(tag, message, throwable)
            LogLevel.WARN -> Log.w(tag, message, throwable)
            LogLevel.ERROR, LogLevel.FATAL -> Log.e(tag, message, throwable)
        }

        // 2. Dispatch to disk background writer
        val entry = LogEntry(
            level = level,
            domain = domain,
            message = message,
            throwable = throwable
        )
        DiskLogDispatcher.dispatch(entry)
    }
}
