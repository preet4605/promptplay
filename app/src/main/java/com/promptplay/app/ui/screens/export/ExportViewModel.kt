package com.promptplay.app.ui.screens.export

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.export.AndroidStudioExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class ExportType {
    SAVE, SHARE, ANDROID_STUDIO, GITHUB_ACTIONS, NONE
}

sealed class ExportState {
    object Idle : ExportState()
    data class InProgress(val type: ExportType, val progress: Float, val message: String) : ExportState()
    data class Success(val type: ExportType, val file: File?, val message: String) : ExportState()
    data class Error(val type: ExportType, val error: String) : ExportState()
}

class ExportViewModel(
    private val projectRepository: com.promptplay.app.domain.repository.ProjectRepository,
    private val applicationContext: android.content.Context
) : ViewModel() {
    private val _state = MutableStateFlow<ExportState>(ExportState.Idle)
    val state: StateFlow<ExportState> = _state.asStateFlow()

    private val _estimatedSize = MutableStateFlow("~ 2.5 MB")
    val estimatedSize = _estimatedSize.asStateFlow()

    fun resetState() {
        _state.value = ExportState.Idle
    }

    fun exportSave(sessionId: String, outputFile: File) {
        viewModelScope.launch {
            _state.value = ExportState.InProgress(ExportType.SAVE, 0f, "Preparing to save...")
            val projectResult = projectRepository.loadProject(sessionId)
            val gameFolder = projectResult.map { it.workingDirectory }.getOrNull()
            if (gameFolder == null || !gameFolder.exists() || !gameFolder.isDirectory) {
                _state.value = ExportState.Error(ExportType.SAVE, "Project folder not found")
                return@launch
            }
            val exporter = AndroidStudioExporter(applicationContext)
            val result = exporter.exportProject(gameFolder, outputFile) { progress ->
                _state.value = ExportState.InProgress(ExportType.SAVE, progress, "Saving...")
            }
            result.onSuccess {
                _state.value = ExportState.Success(ExportType.SAVE, outputFile, "Saved successfully!")
            }.onFailure {
                _state.value = ExportState.Error(ExportType.SAVE, it.message ?: "Unknown error")
            }
        }
    }

    fun exportShare(sessionId: String, outputFile: File) {
        viewModelScope.launch {
            _state.value = ExportState.InProgress(ExportType.SHARE, 0f, "Preparing to share...")
            val projectResult = projectRepository.loadProject(sessionId)
            val gameFolder = projectResult.map { it.workingDirectory }.getOrNull()
            if (gameFolder == null || !gameFolder.exists() || !gameFolder.isDirectory) {
                _state.value = ExportState.Error(ExportType.SHARE, "Project folder not found")
                return@launch
            }
            val exporter = AndroidStudioExporter(applicationContext)
            val result = exporter.exportProject(gameFolder, outputFile) { progress ->
                _state.value = ExportState.InProgress(ExportType.SHARE, progress, "Packaging...")
            }
            result.onSuccess {
                _state.value = ExportState.Success(ExportType.SHARE, outputFile, "Ready to share!")
            }.onFailure {
                _state.value = ExportState.Error(ExportType.SHARE, it.message ?: "Unknown error")
            }
        }
    }

    fun exportAndroidStudio(sessionId: String, outputFile: File) {
        viewModelScope.launch {
            _state.value = ExportState.InProgress(ExportType.ANDROID_STUDIO, 0f, "Exporting to Android Studio...")
            val projectResult = projectRepository.loadProject(sessionId)
            val gameFolder = projectResult.map { it.workingDirectory }.getOrNull()
            if (gameFolder == null || !gameFolder.exists() || !gameFolder.isDirectory) {
                _state.value = ExportState.Error(ExportType.ANDROID_STUDIO, "Project folder not found")
                return@launch
            }
            val exporter = AndroidStudioExporter(applicationContext)
            val result = exporter.exportProject(gameFolder, outputFile) { progress ->
                _state.value = ExportState.InProgress(ExportType.ANDROID_STUDIO, progress, "Exporting...")
            }
            result.onSuccess {
                _state.value = ExportState.Success(ExportType.ANDROID_STUDIO, outputFile, "Exported successfully!")
            }.onFailure {
                _state.value = ExportState.Error(ExportType.ANDROID_STUDIO, it.message ?: "Unknown error")
            }
        }
    }

    fun copyGitHubActions() {
        _state.value = ExportState.Success(ExportType.GITHUB_ACTIONS, null, "GitHub Actions workflow copied to clipboard.")
    }
}
