package com.promptplay.app.domain.model

data class GameProjectSummary(
    val id: String,
    val name: String,
    val lastModified: Long,
    val sizeBytes: Long,
    val filePath: String,
    val isPinned: Boolean = false
)
