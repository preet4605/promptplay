package com.promptplay.app.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.domain.repository.ProjectRepository
import com.promptplay.app.domain.model.GameProjectSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val projects: List<GameProjectSummary> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class LibraryViewModel(
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    fun loadProjects() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            projectRepository.listProjects()
                .onSuccess { projects ->
                    _uiState.update { it.copy(projects = projects, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
                .onSuccess {
                    loadProjects()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(error = "Failed to delete: \${error.message}") }
                }
        }
    }

    fun duplicateProject(projectId: String, newName: String) {
        viewModelScope.launch {
            projectRepository.duplicateProject(projectId, newName)
                .onSuccess {
                    loadProjects()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(error = "Failed to duplicate: \${error.message}") }
                }
        }
    }
}
