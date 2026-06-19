package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val role: String,
    val content: String
)

@Serializable
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val response_format: Map<String, String>? = null
)

@Serializable
data class ChoiceDto(
    val message: ChatMessage,
    val finish_reason: String? = null
)

@Serializable
data class ChatResponse(
    val choices: List<ChoiceDto>
)
