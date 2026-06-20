package com.promptplay.app.data.llm

import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.data.llm.routing.*
import com.promptplay.app.util.AppError
import com.promptplay.app.util.AppErrorException

class ProviderManager(
    private val providers: List<LlmProvider>,
    private val keyStore: UserKeyStore,
    private val strategy: RoutingStrategy = RoutingStrategy.FASTEST
) {

    fun getHealth(provider: LlmProvider): ProviderHealth {
        val status = KeyHealthChecker.getStatus(provider.config.name)
        val providerHealth = ProviderHealth()
        providerHealth.status = when (status) {
            KeyStatus.HEALTHY -> ProviderStatus.HEALTHY
            KeyStatus.INVALID -> ProviderStatus.UNHEALTHY
            KeyStatus.ERROR -> ProviderStatus.UNHEALTHY
        }
        providerHealth.latencyMs = KeyHealthChecker.getLatency(provider.config.name)
        return providerHealth
    }

    fun getAllHealth(): Map<String, ProviderHealth> {
        return providers.associate { it.config.name to getHealth(it) }
    }

    suspend fun chat(messages: List<ChatMessage>): Result<String> {
        var lastException: Throwable? = null

        val enabledProviders = providers.filter { provider ->
            if (!provider.config.needsKey) {
                val toggleKey = "${provider.config.name.replace(" ", "")}Toggle"
                keyStore.getKey(toggleKey)?.toBoolean() ?: true
            } else {
                !keyStore.getKey(provider.config.name).isNullOrBlank()
            }
        }

        val orderString = keyStore.getKey("provider_order") ?: ""
        val orderList = orderString.split(",").filter { it.isNotBlank() }

        val sortedProviders = enabledProviders.sortedByDescending { provider ->
            if (strategy == RoutingStrategy.PRIORITY) {
                val idx = orderList.indexOf(provider.config.name)
                if (idx >= 0) {
                    (orderList.size - idx).toDouble()
                } else {
                    -1.0
                }
            } else {
                RoutingScorer.calculateScore(
                    provider.config.name, 
                    provider.config.model, 
                    strategy.wRel, 
                    strategy.wSpeed, 
                    strategy.wIntel
                )
            }
        }

        for (provider in sortedProviders) {
            val providerName = provider.config.name
            val modelName = provider.config.model

            if (KeyHealthChecker.getStatus(providerName) == KeyStatus.INVALID) {
                continue
            }

            if (CooldownManager.isOnCooldown(providerName, modelName)) {
                continue
            }

            if (!RateLimitTracker.canMakeRequest(providerName, modelName)) {
                continue
            }

            com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ProviderSwitch(message = "Attempting provider: $providerName"))
            
            RateLimitTracker.recordRequest(providerName, modelName)
            val startTime = System.currentTimeMillis()
            val result = provider.chat(messages)
            val latency = System.currentTimeMillis() - startTime

            if (result.isSuccess) {
                KeyHealthChecker.markHealthy(providerName, latency)
                return result
            } else {
                val ex = result.exceptionOrNull() ?: Exception("Unknown error")
                lastException = ex

                if (ErrorClassifier.isInvalidKeyError(ex)) {
                    KeyHealthChecker.markInvalid(providerName)
                    continue
                }

                if (ErrorClassifier.isPaymentRequiredError(ex) || ErrorClassifier.isModelAccessForbiddenError(ex)) {
                    CooldownManager.recordPaymentRequired(providerName, modelName)
                    continue
                }

                if (ErrorClassifier.isModelNotFoundError(ex)) {
                    continue
                }

                if (ErrorClassifier.isRetryableError(ex)) {
                    CooldownManager.recordRateLimit(providerName, modelName, ex)
                    KeyHealthChecker.recordFailure(providerName, isTransportError = ErrorClassifier.isTransportError(ex))
                    continue
                }
                
                KeyHealthChecker.recordFailure(providerName, isTransportError = false)
            }
        }

        if (enabledProviders.isEmpty()) {
            return Result.failure(AppErrorException(AppError.ApiKeyMissing))
        }

        return Result.failure(AppErrorException(AppError.UnknownError(lastException ?: Exception("All providers exhausted or failed"))))
    }

    suspend fun testProvider(name: String, messages: List<ChatMessage>): Result<String> {
        val provider = providers.find { it.config.name == name } ?: return Result.failure(Exception("Provider not found"))
        val startTime = System.currentTimeMillis()
        val result = provider.chat(messages)
        val latency = System.currentTimeMillis() - startTime
        if (result.isSuccess) {
            KeyHealthChecker.markHealthy(name, latency)
        } else {
            val ex = result.exceptionOrNull() ?: Exception("Unknown error")
            if (ErrorClassifier.isInvalidKeyError(ex)) {
                KeyHealthChecker.markInvalid(name)
            } else {
                KeyHealthChecker.recordFailure(name, isTransportError = ErrorClassifier.isTransportError(ex))
            }
        }
        return result
    }
}
