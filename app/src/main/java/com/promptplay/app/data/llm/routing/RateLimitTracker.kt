package com.promptplay.app.data.llm.routing

import java.util.concurrent.ConcurrentHashMap

data class ProviderModelKey(val provider: String, val model: String)

/**
 * Sliding-window rate-limit tracker.
 *
 * Requests and token counts are stored as timestamped entries per
 * (provider, model) key.  On every check, entries older than the
 * window are pruned so memory stays bounded.
 */
object RateLimitTracker {

    // ---------- request-count window ----------
    // Maps each key to a deque of timestamps (ms) at which requests were made.
    private val requestTimestamps = ConcurrentHashMap<ProviderModelKey, ArrayDeque<Long>>()

    // ---------- token-count window ----------
    // Maps each key to a deque of (timestamp, tokenCount) pairs.
    private val tokenEntries = ConcurrentHashMap<ProviderModelKey, ArrayDeque<Pair<Long, Int>>>()

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Returns `true` if the number of requests made within the last [windowMs]
     * milliseconds is strictly less than [limit].
     *
     * Calling this also prunes stale entries for the given key.
     */
    fun canMakeRequest(
        provider: String,
        model: String,
        limit: Int = Int.MAX_VALUE,
        windowMs: Long = 60_000L
    ): Boolean {
        if (limit <= 0) return false
        val key = ProviderModelKey(provider, model)
        val deque = requestTimestamps.getOrPut(key) { ArrayDeque() }
        val now = System.currentTimeMillis()
        synchronized(deque) {
            trimOldEntries(deque, now - windowMs)
            return deque.size < limit
        }
    }

    /**
     * Returns `true` if the total tokens consumed within the last [windowMs]
     * milliseconds plus [estimatedTokens] would stay under [limit].
     */
    fun canUseTokens(
        provider: String,
        model: String,
        estimatedTokens: Int,
        limit: Int = Int.MAX_VALUE,
        windowMs: Long = 60_000L
    ): Boolean {
        if (limit <= 0) return false
        val key = ProviderModelKey(provider, model)
        val deque = tokenEntries.getOrPut(key) { ArrayDeque() }
        val now = System.currentTimeMillis()
        synchronized(deque) {
            trimOldTokenEntries(deque, now - windowMs)
            val used = deque.sumOf { it.second }
            return used + estimatedTokens <= limit
        }
    }

    /**
     * Records a completed request (and optionally its token count) at the
     * current timestamp.  Call this after a request succeeds.
     */
    fun recordRequest(provider: String, model: String, tokens: Int = 0) {
        val key = ProviderModelKey(provider, model)
        val now = System.currentTimeMillis()

        val reqDeque = requestTimestamps.getOrPut(key) { ArrayDeque() }
        synchronized(reqDeque) { reqDeque.addLast(now) }

        if (tokens > 0) {
            val tokDeque = tokenEntries.getOrPut(key) { ArrayDeque() }
            synchronized(tokDeque) { tokDeque.addLast(Pair(now, tokens)) }
        }
    }

    /** Clears all recorded history (useful for testing or manual resets). */
    fun reset() {
        requestTimestamps.clear()
        tokenEntries.clear()
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Removes all entries whose timestamp is before [cutoffMs]. */
    private fun trimOldEntries(deque: ArrayDeque<Long>, cutoffMs: Long) {
        while (deque.isNotEmpty() && deque.first() < cutoffMs) {
            deque.removeFirst()
        }
    }

    private fun trimOldTokenEntries(deque: ArrayDeque<Pair<Long, Int>>, cutoffMs: Long) {
        while (deque.isNotEmpty() && deque.first().first < cutoffMs) {
            deque.removeFirst()
        }
    }
}
