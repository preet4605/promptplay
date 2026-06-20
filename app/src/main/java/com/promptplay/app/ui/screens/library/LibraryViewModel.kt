package com.promptplay.app.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.domain.model.GameProjectSummary
import com.promptplay.app.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortMode {
    RECENT, NAME
}

data class LibraryUiState(
    val projects: List<GameProjectSummary> = emptyList(),
    val searchQuery: String = "",
    val sortMode: SortMode = SortMode.RECENT,
    val isLoading: Boolean = false,
    val error: String? = null
)

class LibraryViewModel(
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _allProjects = MutableStateFlow<List<GameProjectSummary>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _sortMode = MutableStateFlow(SortMode.RECENT)
    private val _deletedProjects = MutableStateFlow<Set<String>>(emptySet())
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val deleteJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    val uiState: StateFlow<LibraryUiState> = combine(
        combine(_allProjects, _searchQuery, _sortMode) { all, query, sort -> Triple(all, query, sort) },
        combine(_deletedProjects, _isLoading, _error) { del, load, err -> Triple(del, load, err) }
    ) { (all, query, sort), (deleted, loading, err) ->
        val filtered = all.filter {
            it.id !in deleted && it.name.contains(query, ignoreCase = true)
        }.let { list ->
            when (sort) {
                SortMode.RECENT -> list.sortedByDescending { it.lastModified }
                SortMode.NAME -> list.sortedBy { it.name.lowercase() }
            }
        }.sortedByDescending { it.isPinned }

        LibraryUiState(
            projects = filtered,
            searchQuery = query,
            sortMode = sort,
            isLoading = loading,
            error = err
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    fun loadProjects() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            projectRepository.listProjects()
                .onSuccess { projects ->
                    _allProjects.value = projects
                    _isLoading.value = false
                }
                .onFailure { error ->
                    _isLoading.value = false
                    _error.value = error.message
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortMode(mode: SortMode) {
        _sortMode.value = mode
    }

    fun togglePin(projectId: String) {
        viewModelScope.launch {
            val project = _allProjects.value.find { it.id == projectId } ?: return@launch
            _allProjects.value = _allProjects.value.map {
                if (it.id == projectId) it.copy(isPinned = !it.isPinned) else it
            }
            projectRepository.togglePinProject(projectId, !project.isPinned)
                .onFailure {
                    _allProjects.value = _allProjects.value.map {
                        if (it.id == projectId) it.copy(isPinned = project.isPinned) else it
                    }
                    _error.value = "Failed to pin project"
                }
        }
    }

    fun duplicateProject(projectId: String, newName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            projectRepository.duplicateProject(projectId, newName)
                .onSuccess {
                    loadProjects()
                }
                .onFailure { error ->
                    _isLoading.value = false
                    _error.value = "Failed to duplicate: ${error.message}"
                }
        }
    }

    fun tempDeleteProject(projectId: String) {
        _deletedProjects.value += projectId
        deleteJobs[projectId]?.cancel()
        deleteJobs[projectId] = viewModelScope.launch {
            kotlinx.coroutines.delay(4000L)
            commitDelete(projectId)
        }
    }

    fun undoDelete(projectId: String) {
        deleteJobs[projectId]?.cancel()
        deleteJobs.remove(projectId)
        _deletedProjects.value -= projectId
    }

    fun commitDelete(projectId: String) {
        deleteJobs[projectId]?.cancel()
        deleteJobs.remove(projectId)
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            _allProjects.value = _allProjects.value.filter { it.id != projectId }
            _deletedProjects.value -= projectId
        }
    }

    override fun onCleared() {
        super.onCleared()
        deleteJobs.forEach { (projectId, job) ->
            job.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                projectRepository.deleteProject(projectId)
            }
        }
        deleteJobs.clear()
    }

    fun clearError() {
        _error.value = null
    }
}

fun formatRelativeTime(timeMs: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timeMs
    return when {
        diff < 60_000 -> "Just now"
        diff < 3600_000 -> "${diff / 60_000} mins ago"
        diff < 86400_000 -> "${diff / 3600_000} hours ago"
        diff < 2 * 86400_000 -> "Yesterday"
        else -> java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(java.util.Date(timeMs))
    }
}
