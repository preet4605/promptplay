package com.promptplay.app.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class DebugEvent {
    abstract val timestamp: Long
    abstract val message: String
    
    data class LlmCall(
        override val timestamp: Long = System.currentTimeMillis(),
        override val message: String,
        val details: String? = null
    ) : DebugEvent()

    data class ProviderSwitch(
        override val timestamp: Long = System.currentTimeMillis(),
        override val message: String
    ) : DebugEvent()

    data class AssetDownload(
        override val timestamp: Long = System.currentTimeMillis(),
        override val message: String,
        val success: Boolean
    ) : DebugEvent()

    data class ScriptError(
        override val timestamp: Long = System.currentTimeMillis(),
        override val message: String,
        val throwable: Throwable? = null
    ) : DebugEvent()

    data class RuntimeEvent(
        override val timestamp: Long = System.currentTimeMillis(),
        override val message: String
    ) : DebugEvent()
}

object DebugLogger {
    private val _events = MutableSharedFlow<DebugEvent>(replay = 200, extraBufferCapacity = 50)
    val events: SharedFlow<DebugEvent> = _events.asSharedFlow()

    fun log(event: DebugEvent) {
        _events.tryEmit(event)
        when (event) {
            is DebugEvent.ScriptError -> {
                com.promptplay.app.util.logging.AppLogger.e(com.promptplay.app.util.logging.LogDomain.APP, event.message, event.throwable)
            }
            else -> {
                val domain = when (event) {
                    is DebugEvent.LlmCall -> com.promptplay.app.util.logging.LogDomain.LLM
                    is DebugEvent.ProviderSwitch -> com.promptplay.app.util.logging.LogDomain.LLM
                    is DebugEvent.AssetDownload -> com.promptplay.app.util.logging.LogDomain.ASSET
                    is DebugEvent.RuntimeEvent -> com.promptplay.app.util.logging.LogDomain.SYSTEM
                    else -> com.promptplay.app.util.logging.LogDomain.APP
                }
                com.promptplay.app.util.logging.AppLogger.d(domain, event.message)
            }
        }
    }
}
