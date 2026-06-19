package com.promptplay.app.data.llm.routing

enum class RoutingStrategy(val wRel: Double, val wSpeed: Double, val wIntel: Double) {
    PRIORITY(0.0, 0.0, 0.0),
    BALANCED(0.50, 0.25, 0.25),
    SMARTEST(0.35, 0.10, 0.55),
    FASTEST(0.35, 0.55, 0.10),
    RELIABLE(0.70, 0.15, 0.15),
    CUSTOM(0.33, 0.33, 0.33)
}
