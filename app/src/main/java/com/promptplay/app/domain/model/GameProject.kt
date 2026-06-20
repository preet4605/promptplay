package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class ProjectManifest(
    val id: String,
    val name: String,
    val version: String = "1.0",
    val engineVersion: String = "1.0",
    val isPinned: Boolean = false
)

@Serializable
data class ProjectSession(
    val lastOpened: Long,
    val activeScene: String? = null
)

data class GameProject(
    val id: String,
    val name: String,
    val manifest: ProjectManifest,
    val session: ProjectSession,
    val workingDirectory: File
)
