package com.promptplay.app.data.llm.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatRequest(
    @SerialName("model")
    val model: String,
    @SerialName("messages")
    val messages: List<ChatMessage>,
    @SerialName("temperature")
    val temperature: Double? = null,
    @SerialName("max_tokens")
    val maxTokens: Int? = null,
    @SerialName("response_format")
    val responseFormat: ResponseFormat? = null,
    @SerialName("stream")
    val stream: Boolean? = false
)

@Serializable
data class ChatMessage(
    @SerialName("role")
    val role: String,
    @SerialName("content")
    val content: String
)

@Serializable
sealed class ResponseFormat

@Serializable
@SerialName("text")
object TextResponseFormat : ResponseFormat()

@Serializable
@SerialName("json_object")
object JsonModeResponseFormat : ResponseFormat()

@Serializable
@SerialName("json_schema")
data class JsonSchemaResponseFormat(
    @SerialName("json_schema")
    val jsonSchema: JsonSchema
) : ResponseFormat()
