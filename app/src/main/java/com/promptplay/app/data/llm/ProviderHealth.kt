package com.promptplay.app.data.llm

enum class ProviderStatus {
    HEALTHY, UNHEALTHY
}

data class ProviderHealth(
    var status: ProviderStatus = ProviderStatus.HEALTHY,
    var lastSuccessTimeMs: Long = 0,
    var lastErrorTimeMs: Long = 0,
    var lastError: String? = null,
    var latencyMs: Long = 0
)
