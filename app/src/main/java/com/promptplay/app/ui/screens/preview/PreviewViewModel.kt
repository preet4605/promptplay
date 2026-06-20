package com.promptplay.app.ui.screens.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreviewUiState(
    val fps: Int = 60,
    val entityCount: Int = 0,
    val isPlaying: Boolean = true,
    val isDebugMode: Boolean = false,
    val toolsPanelExpanded: Boolean = false,
    val countdown: Int = -1,
    val isFullscreen: Boolean = false,
    val lastError: String? = null,
    val restartTrigger: Int = 0
)

class PreviewViewModel(
    val sessionManager: com.promptplay.app.domain.session.GameDesignSessionManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(PreviewUiState())
    val uiState: StateFlow<PreviewUiState> = _uiState.asStateFlow()

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun restart() {
        _uiState.update { it.copy(restartTrigger = it.restartTrigger + 1) }
        startCountdown()
    }

    fun toggleDebugMode() {
        _uiState.update { it.copy(isDebugMode = !it.isDebugMode) }
    }
    
    fun setToolsPanelExpanded(expanded: Boolean) {
        _uiState.update { it.copy(toolsPanelExpanded = expanded) }
    }

    fun startCountdown() {
        viewModelScope.launch {
            _uiState.update { it.copy(countdown = 3, isPlaying = false) }
            while (_uiState.value.countdown >= 0) {
                delay(1000)
                _uiState.update { it.copy(countdown = it.countdown - 1) }
            }
            _uiState.update { it.copy(isPlaying = true) }
        }
    }

    fun updateStats(fps: Int, entities: Int) {
        _uiState.update { it.copy(fps = fps, entityCount = entities) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun showError(message: String) {
        _uiState.update { it.copy(lastError = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }
}
