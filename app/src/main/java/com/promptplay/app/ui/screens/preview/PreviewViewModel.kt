package com.promptplay.app.ui.screens.preview

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PreviewUiState(
    val fps: Int = 60,
    val entityCount: Int = 142,
    val isPlaying: Boolean = true,
    val isDebugMode: Boolean = false,
    val toolsPanelExpanded: Boolean = false
)

class PreviewViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PreviewUiState())
    val uiState: StateFlow<PreviewUiState> = _uiState.asStateFlow()

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun restart() {
        // Logic to restart the game
    }

    fun toggleDebugMode() {
        _uiState.update { it.copy(isDebugMode = !it.isDebugMode) }
    }
    
    fun setToolsPanelExpanded(expanded: Boolean) {
        _uiState.update { it.copy(toolsPanelExpanded = expanded) }
    }
}
