package com.promptplay.app.data.llm.routing

import java.util.concurrent.ConcurrentHashMap

enum class KeyStatus {
    HEALTHY, INVALID, ERROR
}

object KeyHealthChecker {
    private val keyStatuses = ConcurrentHashMap<String, KeyStatus>()
    private val failureCounts = ConcurrentHashMap<String, Int>()
    private val keyLatencies = ConcurrentHashMap<String, Long>()

    fun getStatus(provider: String): KeyStatus {
        return keyStatuses[provider] ?: KeyStatus.HEALTHY
    }

    fun getLatency(provider: String): Long {
        return keyLatencies[provider] ?: 0L
    }

    fun markHealthy(provider: String, latencyMs: Long? = null) {
        keyStatuses[provider] = KeyStatus.HEALTHY
        failureCounts[provider] = 0
        if (latencyMs != null) {
            keyLatencies[provider] = latencyMs
        }
    }

    fun markInvalid(provider: String) {
        keyStatuses[provider] = KeyStatus.INVALID
    }

    fun recordFailure(provider: String, isTransportError: Boolean) {
        if (isTransportError) {
            keyStatuses[provider] = KeyStatus.ERROR
            return
        }
        
        val fails = (failureCounts[provider] ?: 0) + 1
        failureCounts[provider] = fails
        if (fails >= 3) {
            keyStatuses[provider] = KeyStatus.INVALID
        } else {
            keyStatuses[provider] = KeyStatus.ERROR
        }
    }
}
