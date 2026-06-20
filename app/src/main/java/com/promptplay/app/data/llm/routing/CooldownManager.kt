package com.promptplay.app.data.llm.routing

import java.util.concurrent.ConcurrentHashMap
import com.promptplay.app.domain.api.RateLimitException

object CooldownManager {
    data class CooldownState(
        val hits: Int,
        val expiresAtMs: Long
    )
    
    private val cooldowns = ConcurrentHashMap<ProviderModelKey, CooldownState>()

    fun isOnCooldown(provider: String, model: String): Boolean {
        val state = cooldowns[ProviderModelKey(provider, model)] ?: return false
        if (System.currentTimeMillis() > state.expiresAtMs) {
            return false
        }
        return true
    }

    @Synchronized
    fun recordRateLimit(provider: String, model: String, exception: Throwable? = null) {
        val key = ProviderModelKey(provider, model)
        val currentState = cooldowns[key]
        val hits = if (currentState == null || System.currentTimeMillis() > currentState.expiresAtMs + 3600_000) {
            1
        } else {
            currentState.hits + 1
        }
        
        val baseCooldownMs = when (hits) {
            1 -> 2 * 60 * 1000L
            2 -> 10 * 60 * 1000L
            3 -> 60 * 60 * 1000L
            else -> 24 * 60 * 60 * 1000L
        }

        var retryAfterMs = 0L
        if (exception is RateLimitException && exception.retryAfterSeconds != null) {
            retryAfterMs = exception.retryAfterSeconds * 1000L
        }
        
        val finalCooldownMs = maxOf(baseCooldownMs, retryAfterMs)
        
        cooldowns[key] = CooldownState(
            hits = hits,
            expiresAtMs = System.currentTimeMillis() + finalCooldownMs
        )
    }

    fun recordPaymentRequired(provider: String, model: String) {
        val key = ProviderModelKey(provider, model)
        cooldowns[key] = CooldownState(
            hits = 4,
            expiresAtMs = System.currentTimeMillis() + 24 * 60 * 60 * 1000L
        )
    }
}
