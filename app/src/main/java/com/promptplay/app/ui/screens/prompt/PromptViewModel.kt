package com.promptplay.app.ui.screens.prompt

import androidx.lifecycle.ViewModel
import com.promptplay.app.domain.session.GameDesignSessionManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class PromptUiState(
    val promptText: String = "",
    val selectedMode: String = "Auto",
    val isLoading: Boolean = false,
    val showError: Boolean = false,
    val suggestedPrompts: List<String> = listOf(
        "A platformer where you play as a ninja cat",
        "A flappy bird clone but underwater",
        "A space shooter with geometric shapes"
    )
)


class PromptViewModel(
    private val sessionManager: GameDesignSessionManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(PromptUiState())
    val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

    fun onPromptTextChanged(text: String) {
        if (text.length <= 300) {
            _uiState.value = _uiState.value.copy(promptText = text, showError = false)
        }
    }

    fun onModeSelected(mode: String) {
        _uiState.value = _uiState.value.copy(selectedMode = mode)
    }

    fun onCreateGame(onSuccess: (String) -> Unit) {
        if (_uiState.value.promptText.isBlank()) {
            _uiState.value = _uiState.value.copy(showError = true)
            return
        }
        
        _uiState.value = _uiState.value.copy(isLoading = true, showError = false)
        
        viewModelScope.launch {
            try {
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "User tapped Create Game with prompt: ${_uiState.value.promptText}"))
                sessionManager.startNew(_uiState.value.promptText)
                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess(UUID.randomUUID().toString())
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ScriptError(message = "Silent failure in PromptViewModel.onCreateGame", throwable = e))
            }
        }
    }
}
