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
import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.data.llm.routing.RoutingStrategy

data class PromptUiState(
    val promptText: String = "",
    val selectedMode: String = "Auto",
    val isLoading: Boolean = false,
    val isBrainstorming: Boolean = false,
    val showError: Boolean = false,
    val suggestedPrompts: List<String> = listOf(
        "A platformer where you play as a ninja cat",
        "A flappy bird clone but underwater",
        "A space shooter with geometric shapes"
    )
)


class PromptViewModel(
    private val sessionManager: GameDesignSessionManager,
    private val providerManager: ProviderManager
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
                val sessionId = sessionManager.startNew(_uiState.value.promptText)
                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess(sessionId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ScriptError(message = "Silent failure in PromptViewModel.onCreateGame", throwable = e))
            }
        }
    }

    fun brainstormIdea() {
        if (_uiState.value.isBrainstorming) return
        _uiState.value = _uiState.value.copy(isBrainstorming = true)

        viewModelScope.launch {
            try {
                val messages = listOf(
                    ChatMessage(
                        role = "system",
                        content = "You are an expert, creative indie game designer. Generate a single, highly creative 1-2 sentence prompt for a unique, juicy, and fun web game. Focus on unique mechanics or aesthetic mashups. Respond ONLY with the prompt, no quotes, no extra text."
                    )
                )
                
                // Leverage intelligent fallback routing
                val result = providerManager.chat(messages, strategyOverride = RoutingStrategy.SMARTEST)
                
                if (result.isSuccess) {
                    val idea = result.getOrThrow()
                    _uiState.value = _uiState.value.copy(promptText = idea.trim(), isBrainstorming = false, showError = false)
                } else {
                    _uiState.value = _uiState.value.copy(isBrainstorming = false)
                    com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ScriptError(message = "Brainstorming failed", throwable = result.exceptionOrNull()))
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isBrainstorming = false)
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.ScriptError(message = "Exception during brainstorming", throwable = e))
            }
        }
    }
}
