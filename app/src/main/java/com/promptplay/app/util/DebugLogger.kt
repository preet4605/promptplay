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
                android.util.Log.e("PromptPlayDebug", event.message, event.throwable)
                FileLogger.log("ERROR", event.message, event.throwable)
            }
            else -> {
                android.util.Log.d("PromptPlayDebug", event.message)
                val tag = when (event) {
                    is DebugEvent.LlmCall -> "LLM"
                    is DebugEvent.ProviderSwitch -> "Provider"
                    is DebugEvent.AssetDownload -> "Asset"
                    is DebugEvent.RuntimeEvent -> "Runtime"
                    else -> "App"
                }
                FileLogger.log(tag, event.message)
            }
        }
    }
}
