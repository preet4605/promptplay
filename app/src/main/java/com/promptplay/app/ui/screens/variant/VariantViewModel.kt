package com.promptplay.app.ui.screens.variant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.assets.VariantImageGenerator
import com.promptplay.app.domain.planner.DesignPromptBuilder
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.Variant
import com.promptplay.app.domain.session.GameDesignSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VariantUiState(
    val stage: DesignStage? = null,
    val selectedVariantId: String? = null,
    val isGenerating: Boolean = false,
    val progress: Float = 0f,
    val error: String? = null,
    val variantImages: Map<String, String> = emptyMap()
)

class VariantViewModel(
    private val sessionManager: GameDesignSessionManager,
    private val variantGenerator: VariantImageGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(VariantUiState())
    val uiState: StateFlow<VariantUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.session.collect { session ->
                val stage = session.stages.getOrNull(session.currentStageIndex)
                val choice = session.choices.find { it.stageName == stage?.name }
                val assets = session.generatedAssets[stage?.name] ?: emptyList()
                val imageMap = assets.associate { it.id to it.localPath }
                _uiState.value = _uiState.value.copy(
                    stage = stage,
                    selectedVariantId = choice?.variantId,
                    variantImages = imageMap
                )
            }
        }
    }

    fun selectVariant(variantId: String) {
        val stageName = _uiState.value.stage?.name ?: return
        sessionManager.selectVariant(stageName, variantId)
    }

    fun onContinue() {
        sessionManager.nextStage()
    }

    fun onBack() {
        sessionManager.previousStage()
    }

    fun reRoll() {
        _uiState.value = _uiState.value.copy(isGenerating = true, progress = 0f)
        viewModelScope.launch {
            val stage = _uiState.value.stage ?: return@launch
            val session = sessionManager.session.value
            
            // Just simulating generation for now since actual generation requires
            // LLM prompt building first (DesignPromptBuilder).
            // Full integration would call planner to generate new variant text, then generate parallel images.
            kotlinx.coroutines.delay(2000)
            
            _uiState.value = _uiState.value.copy(isGenerating = false, progress = 1f)
        }
    }
}
