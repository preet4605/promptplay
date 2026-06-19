package com.promptplay.app.data.llm.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class JsonSchema(
    @SerialName("name")
    val name: String,
    @SerialName("description")
    val description: String? = null,
    @SerialName("schema")
    val schema: JsonObject? = null,
    @SerialName("strict")
    val strict: Boolean? = null
)
