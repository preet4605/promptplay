package com.promptplay.app.data.llm.routing

object RoutingScorer {
    fun calculateScore(
        provider: String, 
        model: String, 
        wRel: Double, 
        wSpeed: Double, 
        wIntel: Double
    ): Double {
        val status = KeyHealthChecker.getStatus(provider)
        val reliability = when (status) {
            KeyStatus.HEALTHY -> 1.0
            KeyStatus.ERROR -> 0.4
            KeyStatus.INVALID -> 0.0
        }
        
        val latency = KeyHealthChecker.getLatency(provider)
        val speed = if (latency > 0L) {
            (1.0 - (latency.toDouble() / 6000.0)).coerceIn(0.1, 1.0)
        } else {
            0.7
        }
        
        val intelligence = when {
            provider.contains("Gemini", ignoreCase = true) -> 0.95
            provider.contains("OpenRouter", ignoreCase = true) -> 0.85
            provider.contains("Groq", ignoreCase = true) -> 0.80
            provider.contains("Mistral", ignoreCase = true) -> 0.75
            provider.contains("Cerebras", ignoreCase = true) -> 0.70
            else -> 0.60
        }
        
        val baseScore = (wRel * reliability) + (wSpeed * speed) + (wIntel * intelligence)
        val headroom = 1.0
        val rateLimitFactor = 1.0
        
        return baseScore * headroom * rateLimitFactor
    }
}
