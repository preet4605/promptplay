package com.promptplay.app.data.llm

import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.model.ChatMessage
import kotlinx.coroutines.delay

class ProviderManager(
    private val providers: List<LlmProvider>,
    private val keyStore: UserKeyStore
) {
    private val healthMap = mutableMapOf<LlmProvider, ProviderHealth>()

    init {
        providers.forEach { healthMap[it] = ProviderHealth() }
    }

    fun getHealth(provider: LlmProvider): ProviderHealth {
        return healthMap[provider] ?: ProviderHealth()
    }

    fun getAllHealth(): Map<String, ProviderHealth> {
        return healthMap.mapKeys { it.key.config.name }
    }

    suspend fun chat(messages: List<ChatMessage>): Result<String> {
        var lastException: Throwable? = null

        for (provider in providers) {
            if (provider.config.needsKey && keyStore.getKey(provider.config.name).isNullOrBlank()) {
                continue
            }

            val health = healthMap[provider]!!
            
            val backoffDelays = listOf(1000L, 2000L, 4000L)
            var attempt = 0
            var successResult: String? = null
            var rateLimitFailed = false

            com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ProviderSwitch(message = "Attempting provider: ${provider.config.name}"))

            while (attempt <= backoffDelays.size) {
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.LlmCall(message = "Sending chat request to ${provider.config.name} (Attempt ${attempt + 1})"))
                val result = provider.chat(messages)
                if (result.isSuccess) {
                    successResult = result.getOrNull()
                    health.status = ProviderStatus.HEALTHY
                    health.lastSuccessTimeMs = System.currentTimeMillis()
                    com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.LlmCall(message = "Successful response from ${provider.config.name}"))
                    break
                } else {
                    val ex = result.exceptionOrNull()
                    lastException = ex
                    com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.LlmCall(message = "Failed response from ${provider.config.name}: ${ex?.message}"))
                    if (ex is RateLimitException && attempt < backoffDelays.size) {
                        delay(backoffDelays[attempt])
                        attempt++
                    } else {
                        health.status = ProviderStatus.UNHEALTHY
                        health.lastErrorTimeMs = System.currentTimeMillis()
                        health.lastError = ex?.message
                        rateLimitFailed = true
                        break
                    }
                }
            }

            if (successResult != null) {
                return Result.success(successResult)
            }
            if (rateLimitFailed) {
                continue
            }
        }

        return Result.failure(lastException ?: Exception("All providers failed or no keys available"))
    }
}
