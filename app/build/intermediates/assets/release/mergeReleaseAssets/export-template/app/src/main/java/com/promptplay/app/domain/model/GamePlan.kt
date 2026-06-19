package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameMode { MODE_2D, MODE_3D, AUTO }

@Serializable
data class GamePlan(
    val title: String,
    val genre: String,
    val theme: String,
    val mode: GameMode,
    val description: String
)
