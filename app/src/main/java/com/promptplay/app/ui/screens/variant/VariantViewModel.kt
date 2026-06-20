package com.promptplay.app.ui.screens.variant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.assets.VariantImageGenerator
import com.promptplay.app.domain.planner.DesignPromptBuilder
import com.promptplay.app.domain.planner.GamePlanner
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.Variant
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.session.GameDesignSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val variantGenerator: VariantImageGenerator,
    private val planner: GamePlanner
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

    fun initStage(stageIndex: Int) {
        viewModelScope.launch {
            val session = sessionManager.session.value
            
            if (stageIndex >= session.stages.size) {
                _uiState.update { it.copy(isGenerating = true, progress = 0.1f) }
                val stageNames = listOf("character_design", "background_design", "obstacle_design", "item_design", "ui_design")
                val stageName = stageNames.getOrNull(stageIndex) ?: "design_stage_$stageIndex"
                
                val result = planner.generateStage(session, stageName)
                val stage = result.getOrElse {
                    generateFallbackStage(stageName, stageIndex)
                }
                
                sessionManager.nextStage(stage)
                generateImagesForStage(stage)
            } else {
                while (sessionManager.session.value.currentStageIndex > stageIndex) {
                    sessionManager.previousStage()
                }
                while (sessionManager.session.value.currentStageIndex < stageIndex) {
                    sessionManager.nextStage(null)
                }
                
                val stage = session.stages[stageIndex]
                val assets = session.generatedAssets[stage.name] ?: emptyList()
                if (assets.isEmpty()) {
                    generateImagesForStage(stage)
                }
            }
        }
    }

    private fun generateFallbackStage(stageName: String, stageIndex: Int): DesignStage {
        val nameMap = mapOf(
            "character_design" to "Character Design",
            "background_design" to "Background Design",
            "obstacle_design" to "Obstacle Design",
            "item_design" to "Item Design",
            "ui_design" to "UI Design"
        )
        val readableName = nameMap[stageName] ?: "Design Stage"
        return DesignStage(
            name = stageName,
            question = "Select style for $readableName:",
            variants = listOf(
                Variant(id = "${stageName}_1", name = "Classic / Retro", prompt = "Classic retro pixel art style for $stageName, transparent background, front view"),
                Variant(id = "${stageName}_2", name = "Modern / Vector", prompt = "Modern clean flat vector style for $stageName, transparent background, front view"),
                Variant(id = "${stageName}_3", name = "Cyberpunk / Neon", prompt = "Vibrant glowing neon cyberpunk style for $stageName, transparent background, front view"),
                Variant(id = "${stageName}_4", name = "Fantasy / Painted", prompt = "Hand-painted soft watercolor fantasy style for $stageName, transparent background, front view")
            )
        )
    }

    private fun generateImagesForStage(stage: DesignStage) {
        _uiState.update { it.copy(isGenerating = true, progress = 0.2f) }
        viewModelScope.launch {
            val imageResult = variantGenerator.generateParallel(stage.variants) { progressInfo ->
                _uiState.update { it.copy(progress = progressInfo.progress) }
            }
            val assets = imageResult.getOrElse { emptyList() }
            sessionManager.setGeneratedAssets(stage.name, assets)
            _uiState.update { it.copy(isGenerating = false) }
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
        val stage = _uiState.value.stage ?: return
        generateImagesForStage(stage)
    }
}
