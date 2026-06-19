package com.promptplay.app.data.llm.routing

import java.util.concurrent.ConcurrentHashMap

data class ProviderModelKey(val provider: String, val model: String)

object RateLimitTracker {
    private val rpmCounts = ConcurrentHashMap<ProviderModelKey, Int>()
    private val rpdCounts = ConcurrentHashMap<ProviderModelKey, Int>()
    private val tpmCounts = ConcurrentHashMap<ProviderModelKey, Int>()
    private val tpdCounts = ConcurrentHashMap<ProviderModelKey, Int>()
    
    fun canMakeRequest(provider: String, model: String): Boolean {
        return true
    }

    fun canUseTokens(provider: String, model: String, estimatedTokens: Int): Boolean {
        return true
    }
    
    fun recordRequest(provider: String, model: String, tokens: Int = 0) {
        val key = ProviderModelKey(provider, model)
        rpmCounts[key] = (rpmCounts[key] ?: 0) + 1
        rpdCounts[key] = (rpdCounts[key] ?: 0) + 1
        if (tokens > 0) {
            tpmCounts[key] = (tpmCounts[key] ?: 0) + tokens
            tpdCounts[key] = (tpdCounts[key] ?: 0) + tokens
        }
    }
}
