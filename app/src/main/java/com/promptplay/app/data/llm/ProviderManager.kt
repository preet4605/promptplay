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

    suspend fun chat(messages: List<ChatMessage>, strategyOverride: RoutingStrategy? = null): Result<String> {
        var lastException: Throwable? = null
        val diagnostics = mutableListOf<com.promptplay.app.util.ProviderDiagnostic>()

        val enabledProviders = providers.filter { provider ->
            if (!provider.config.needsKey) {
                val toggleKey = "${provider.config.name.replace(" ", "")}Toggle"
                val isEnabled = keyStore.getKey(toggleKey)?.toBoolean() ?: true
                if (!isEnabled) diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(provider.config.name, com.promptplay.app.util.DiagnosticStatus.SKIPPED, "Disabled in Settings"))
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "ProviderManager check: ${provider.config.name} (Keyless) -> isEnabled=$isEnabled"))
                isEnabled
            } else {
                val key = keyStore.getKey(provider.config.name)
                val hasKey = !key.isNullOrBlank()
                if (!hasKey) diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(provider.config.name, com.promptplay.app.util.DiagnosticStatus.SKIPPED, "Missing API Key"))
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "ProviderManager check: ${provider.config.name} (NeedsKey) -> hasKey=$hasKey"))
                hasKey
            }
        }
        
        com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "ProviderManager: enabledProviders = ${enabledProviders.map { it.config.name }}"))

        val orderString = keyStore.getKey("provider_order") ?: ""
        val orderList = orderString.split(",").filter { it.isNotBlank() }

        val activeStrategy = strategyOverride ?: strategy

        val sortedProviders = enabledProviders.sortedByDescending { provider ->
            var score = 0.0
            val idx = orderList.indexOf(provider.config.name)
            if (idx >= 0) {
                // Massive priority boost for user's explicit default provider choice
                score += 10000.0 - idx
            }

            if (activeStrategy == RoutingStrategy.PRIORITY) {
                score += if (idx >= 0) (orderList.size - idx).toDouble() else -1.0
            } else {
                score += RoutingScorer.calculateScore(
                    provider.config.name, 
                    provider.config.model, 
                    activeStrategy.wRel, 
                    activeStrategy.wSpeed, 
                    activeStrategy.wIntel
                )
            }
            score
        }

        for (provider in sortedProviders) {
            val providerName = provider.config.name
            val modelName = provider.config.model

            if (KeyHealthChecker.getStatus(providerName) == KeyStatus.INVALID) {
                diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(providerName, com.promptplay.app.util.DiagnosticStatus.SKIPPED, "Permanently Invalid (Requires App Restart or Test Key)"))
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "Skipping $providerName: INVALID key status"))
                continue
            }

            if (CooldownManager.isOnCooldown(providerName, modelName)) {
                diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(providerName, com.promptplay.app.util.DiagnosticStatus.SKIPPED, "On Temporary Cooldown"))
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "Skipping $providerName: On Cooldown"))
                continue
            }

            if (!RateLimitTracker.canMakeRequest(providerName, modelName)) {
                diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(providerName, com.promptplay.app.util.DiagnosticStatus.SKIPPED, "Rate Limited"))
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "Skipping $providerName: Rate Limited"))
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
                
                diagnostics.add(com.promptplay.app.util.ProviderDiagnostic(providerName, com.promptplay.app.util.DiagnosticStatus.ATTEMPTED, ex.message ?: "Unknown Error"))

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

        return Result.failure(AppErrorException(AppError.ProviderExhausted(diagnostics)))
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
