package com.promptplay.app.ui.screens.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.session.GameDesignSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val code: String = "",
    val errors: List<String> = emptyList(),
    val isSaving: Boolean = false,
    val isRunning: Boolean = false,
    val isAskingAi: Boolean = false,
    val runtimeErrorLine: Int? = null,
    val findText: String = "",
    val replaceText: String = "",
    val showFindReplaceDialog: Boolean = false
)

class EditorViewModel(
    private val sessionManager: GameDesignSessionManager,
    private val providerManager: ProviderManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = mutableListOf<String>()
    private val redoStack = mutableListOf<String>()

    private val defaultFlappyScript = """
        var birdVelocityY = 0;
        var gravity = 900;
        var jumpStrength = -400;
        var isGameOver = false;

        function update(dt) {
            if (isGameOver) return;
            
            // Apply gravity
            birdVelocityY += gravity * dt;
            move("bird", 0, birdVelocityY * dt);
            
            // Tap to flap
            if (isTouchPressed()) {
                birdVelocityY = jumpStrength;
            }
        }

        onCollision(function(a, b) {
            if (a === "bird" || b === "bird") {
                isGameOver = true;
                logError("Game Over!");
                spawnParticles(0, 0, "#FF0000", 20);
            }
        });
    """.trimIndent()

    init {
        val scriptAsset = sessionManager.session.value.generatedAssets["script"]?.firstOrNull()
        val initialCode = scriptAsset?.prompt ?: defaultFlappyScript
        _uiState.update { it.copy(code = initialCode) }
        undoStack.add(initialCode)
    }

    fun onCodeChanged(newCode: String) {
        val currentCode = _uiState.value.code
        if (newCode == currentCode) return

        val indentedCode = autoIndent(currentCode, newCode)

        _uiState.update { it.copy(code = indentedCode, runtimeErrorLine = null) }
        
        if (undoStack.lastOrNull() != indentedCode) {
             undoStack.add(indentedCode)
             redoStack.clear()
        }
    }

    private fun autoIndent(oldCode: String, newCode: String): String {
        if (newCode.length == oldCode.length + 1 && newCode.endsWith("\n") && !oldCode.endsWith("\n") && newCode.startsWith(oldCode)) {
            val lines = oldCode.split("\n")
            val lastLine = lines.lastOrNull() ?: return newCode
            val indent = lastLine.takeWhile { it.isWhitespace() }
            return newCode + indent
        }
        if (newCode.length > oldCode.length) {
            var diffIdx = -1
            for (i in 0 until minOf(oldCode.length, newCode.length)) {
                if (oldCode[i] != newCode[i]) {
                    diffIdx = i
                    break
                }
            }
            if (diffIdx == -1) diffIdx = oldCode.length
            
            if (newCode[diffIdx] == '\n' && (newCode.length - oldCode.length == 1)) {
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
        _uiState.update { it.copy(isSaving = true) }
        val currentCode = _uiState.value.code
        val scriptAsset = GeneratedAsset(
            id = "main_script",
            type = AssetType.SCRIPT,
            localPath = "main.js",
            prompt = currentCode
        )
        sessionManager.setGeneratedAssets("script", listOf(scriptAsset))
        _uiState.update { it.copy(isSaving = false) }
    }

    fun runCode() {
        _uiState.update { it.copy(isRunning = true) }
        // Save script automatically before running
        saveCode()
        
        // Check for basic JS syntax errors locally before executing
        val code = _uiState.value.code
        val bracesCount = code.count { it == '{' } - code.count { it == '}' }
        val parentCount = code.count { it == '(' } - code.count { it == ')' }
        
        if (bracesCount != 0 || parentCount != 0) {
            _uiState.update { it.copy(
                isRunning = false, 
                errors = listOf("SyntaxError: Mismatched brackets or parentheses"),
                runtimeErrorLine = code.split("\n").size // Point to last line roughly
            ) }
        } else {
            _uiState.update { it.copy(isRunning = false, errors = emptyList(), runtimeErrorLine = null) }
        }
    }

    fun askAiToFix() {
        val currentCode = _uiState.value.code
        val errorText = _uiState.value.errors.joinToString("\n")
        if (errorText.isEmpty()) return

        _uiState.update { it.copy(isAskingAi = true) }
        
        viewModelScope.launch {
            val prompt = """
                The following JavaScript code has a syntax or runtime error.
                Error: $errorText
                Code:
                $currentCode
                
                Please correct the error. Output ONLY the complete corrected JavaScript code. Do not wrap in markdown fences or write any conversational text.
            """.trimIndent()
            
            val messages = listOf(ChatMessage(role = "user", content = prompt))
            val result = providerManager.chat(messages)
            
            _uiState.update { state ->
                state.copy(
                    isAskingAi = false,
                    code = result.getOrNull()?.removePrefix("```javascript")?.removePrefix("```js")?.removeSuffix("```")?.trim() ?: currentCode,
                    errors = if (result.isSuccess) emptyList() else listOf("AI failed to fix: " + (result.exceptionOrNull()?.message ?: "Unknown error")),
                    runtimeErrorLine = if (result.isSuccess) null else state.runtimeErrorLine
                )
            }
        }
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
