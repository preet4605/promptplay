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
    val isAskingAi: Boolean = false,
    val runtimeErrorLine: Int? = null,
    val findText: String = "",
    val replaceText: String = "",
    val showFindReplaceDialog: Boolean = false
)

class EditorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = mutableListOf<String>()
    private val redoStack = mutableListOf<String>()

    init {
        undoStack.add(_uiState.value.code)
    }

    fun onCodeChanged(newCode: String) {
        val currentCode = _uiState.value.code
        if (newCode == currentCode) return

        val indentedCode = autoIndent(currentCode, newCode)

        _uiState.update { it.copy(code = indentedCode, runtimeErrorLine = null) }
        
        // Basic undo implementation: avoid saving every keystroke
        if (undoStack.lastOrNull() != indentedCode) {
             undoStack.add(indentedCode)
             redoStack.clear() // clear redo on new edits
        }
    }

    private fun autoIndent(oldCode: String, newCode: String): String {
        // If a new line was added
        if (newCode.length == oldCode.length + 1 && newCode.endsWith("\n") && !oldCode.endsWith("\n") && newCode.startsWith(oldCode)) {
            val lines = oldCode.split("\n")
            val lastLine = lines.lastOrNull() ?: return newCode
            val indent = lastLine.takeWhile { it.isWhitespace() }
            return newCode + indent
        }
        // More robust checking for newline anywhere
        if (newCode.length > oldCode.length) {
            // Find the index where they differ
            var diffIdx = -1
            for (i in 0 until minOf(oldCode.length, newCode.length)) {
                if (oldCode[i] != newCode[i]) {
                    diffIdx = i
                    break
                }
            }
            if (diffIdx == -1) diffIdx = oldCode.length
            
            // Check if the difference starts with a newline
            if (newCode[diffIdx] == '\n' && (newCode.length - oldCode.length == 1)) {
                // Find the previous line
                val beforeNewline = newCode.substring(0, diffIdx)
                val lastNewlineIdx = beforeNewline.lastIndexOf('\n')
                val prevLine = if (lastNewlineIdx == -1) beforeNewline else beforeNewline.substring(lastNewlineIdx + 1)
                val indent = prevLine.takeWhile { it.isWhitespace() }
                return newCode.substring(0, diffIdx + 1) + indent + newCode.substring(diffIdx + 1)
            }
        }
        
        return newCode
    }

    fun undo() {
        if (undoStack.size > 1) {
            val current = undoStack.removeLast()
            redoStack.add(current)
            val previous = undoStack.last()
            _uiState.update { it.copy(code = previous, runtimeErrorLine = null) }
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeLast()
            undoStack.add(next)
            _uiState.update { it.copy(code = next, runtimeErrorLine = null) }
        }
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
        _uiState.update { it.copy(
            isRunning = false, 
            errors = listOf("Uncaught SyntaxError: Invalid token at line 2"),
            runtimeErrorLine = 2 // mock error line
        ) }
    }

    fun askAiToFix() {
        // Mock AI fix
        _uiState.update { it.copy(isAskingAi = true) }
        // ... invoke LLM
        _uiState.update { it.copy(isAskingAi = false) }
    }

    fun toggleFindReplaceDialog() {
        _uiState.update { it.copy(showFindReplaceDialog = !it.showFindReplaceDialog) }
    }

    fun onFindTextChanged(text: String) {
        _uiState.update { it.copy(findText = text) }
    }

    fun onReplaceTextChanged(text: String) {
        _uiState.update { it.copy(replaceText = text) }
    }

    fun performReplaceAll() {
        val state = _uiState.value
        if (state.findText.isNotEmpty()) {
            val newCode = state.code.replace(state.findText, state.replaceText)
            onCodeChanged(newCode)
        }
    }
}
