package com.promptplay.app.ui.screens.editor

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EditorUiState(
    val code: String = "function update(dt) {\n    // Write code here\n}",
    val errors: List<String> = emptyList(),
    val isSaving: Boolean = false,
    val isRunning: Boolean = false,
    val isAskingAi: Boolean = false
)

class EditorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun onCodeChanged(newCode: String) {
        _uiState.update { it.copy(code = newCode) }
    }

    fun saveCode() {
        // Mock save
        _uiState.update { it.copy(isSaving = true) }
        // ... delay and reset
        _uiState.update { it.copy(isSaving = false) }
    }

    fun runCode() {
        // Mock run
        _uiState.update { it.copy(isRunning = true) }
        // ... compile, load into engine
        _uiState.update { it.copy(isRunning = false, errors = listOf("Uncaught SyntaxError: Invalid token")) }
    }

    fun askAiToFix() {
        // Mock AI fix
        _uiState.update { it.copy(isAskingAi = true) }
        // ... invoke LLM
        _uiState.update { it.copy(isAskingAi = false) }
    }
}
