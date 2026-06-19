package com.promptplay.app.data.llm.routing

object RoutingScorer {
    fun calculateScore(
        provider: String, 
        model: String, 
        wRel: Double, 
        wSpeed: Double, 
        wIntel: Double
    ): Double {
        val reliability = 0.9
        val speed = 0.8
        val intelligence = 0.7
        
        val baseScore = (wRel * reliability) + (wSpeed * speed) + (wIntel * intelligence)
        val headroom = 1.0
        val rateLimitFactor = 1.0
        
        return baseScore * headroom * rateLimitFactor
    }
}
