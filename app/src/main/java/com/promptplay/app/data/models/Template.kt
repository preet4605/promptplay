package com.promptplay.app.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Template(
    val id: String,
    val title: String,
    val description: String,
    val content: String
)
