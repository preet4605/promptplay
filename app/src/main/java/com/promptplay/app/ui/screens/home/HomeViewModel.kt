package com.promptplay.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.domain.repository.ProjectRepository
import com.promptplay.app.data.assets.TemplateRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProjectItem(
    val id: String,
    val title: String,
    val mode: String,
    val lastEdited: String,
    val thumbnail: String? = null
)

data class TemplateItem(
    val id: String,
    val title: String,
    val genre: String,
    val thumbnail: String? = null
)

data class HomeUiState(
    val recentProjects: List<ProjectItem> = emptyList(),
    val templates: List<TemplateItem> = emptyList()
)

class HomeViewModel(
    private val projectRepository: ProjectRepository,
    private val templateRepository: TemplateRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val result = projectRepository.listProjects()
            val projectItems = if (result.isSuccess) {
                result.getOrThrow().map { ProjectItem(it.id, it.name, "Offline", "Just now", null) }.take(5) // Just taking 5 recent
            } else {
                emptyList()
            }
            
            _uiState.value = HomeUiState(
                recentProjects = projectItems,
                templates = templateRepository.getOfflineTemplates().map {
                    TemplateItem(it.id, it.title, "Template", null)
                }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            loadData()
        }
    }
}
