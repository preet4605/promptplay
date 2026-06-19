package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable

/**
 * Represents the result of exporting a game project.
 * @property fileUri The URI where the exported project file is located.
 * @property sizeBytes The size of the exported file in bytes.
 */
@Serializable
data class ExportedProject(
    val fileUri: String,
    val sizeBytes: Long
)
