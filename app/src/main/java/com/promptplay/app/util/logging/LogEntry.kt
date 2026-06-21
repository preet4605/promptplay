package com.promptplay.app.util.logging

data class LogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val domain: LogDomain,
    val message: String,
    val threadName: String = Thread.currentThread().name,
    val throwable: Throwable? = null
)
