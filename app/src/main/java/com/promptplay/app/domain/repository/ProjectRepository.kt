package com.promptplay.app.domain.repository

import com.promptplay.app.domain.model.GameProject
import com.promptplay.app.domain.model.GameProjectSummary
import java.io.File

interface ProjectRepository {
    suspend fun saveProject(projectDir: File, projectId: String): Result<Unit>
    suspend fun loadProject(projectId: String): Result<GameProject>
    suspend fun listProjects(): Result<List<GameProjectSummary>>
    suspend fun deleteProject(projectId: String): Result<Unit>
    suspend fun duplicateProject(projectId: String, newName: String): Result<GameProjectSummary>
    suspend fun togglePinProject(projectId: String, isPinned: Boolean): Result<GameProjectSummary>
}
