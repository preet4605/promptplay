package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ProviderConfig(
    val name: String,
    val baseUrl: String,
    val model: String,
    val fallbackModels: List<String> = emptyList(),
    val needsKey: Boolean = true,
    val isImageProvider: Boolean = false,
    val isLlmProvider: Boolean = true,
    val is3DProvider: Boolean = false
)
