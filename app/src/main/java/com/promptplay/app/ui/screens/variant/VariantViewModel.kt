package com.promptplay.app.ui.screens.variant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.assets.VariantImageGenerator
import com.promptplay.app.domain.api.SfxGenerator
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

data class VariantUiState(
    val stage: DesignStage? = null,
    val selectedVariantId: String? = null,
    val isGenerating: Boolean = false,
    val progress: Float = 0f,
    val error: String? = null,
    val isFallback: Boolean = false,
    val variantImages: Map<String, String> = emptyMap()
)

class VariantViewModel(
    private val sessionManager: GameDesignSessionManager,
    private val variantGenerator: VariantImageGenerator,
    private val sfxGenerator: SfxGenerator,
    private val planner: GamePlanner,
    private val model3DGenerator: com.promptplay.app.data.assets3d.HuggingFace3DGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(VariantUiState())
    val uiState: StateFlow<VariantUiState> = _uiState.asStateFlow()

    private var initializedStageIndex: Int = -1
    private var sessionCollectorJob: kotlinx.coroutines.Job? = null

    fun initStage(stageIndex: Int) {
        if (initializedStageIndex == stageIndex) return
        initializedStageIndex = stageIndex

        sessionCollectorJob?.cancel()
        sessionCollectorJob = viewModelScope.launch {
            sessionManager.session.collect { session ->
                val stage = session.stages.getOrNull(stageIndex)
                val choice = session.choices.find { it.stageName == stage?.name }
                val assets = session.generatedAssets[stage?.name] ?: emptyList()
                val imageMap = assets.associate { it.id to it.localPath }
                _uiState.update { it.copy(
                    stage = stage,
                    selectedVariantId = choice?.variantId,
                    variantImages = imageMap
                )}
            }
        }

        viewModelScope.launch {
            val session = sessionManager.session.value
            
            if (stageIndex >= session.stages.size) {
                _uiState.update { it.copy(isGenerating = true, progress = 0.1f) }
                val stageNames = listOf("character_design", "background_design", "obstacle_design", "item_design", "ui_design", "audio_design")
                val stageName = stageNames.getOrNull(stageIndex) ?: "design_stage_$stageIndex"
                
                val result = planner.generateStage(session, stageName)
                val stage = result.getOrElse {
                    _uiState.update { state -> state.copy(isFallback = true) }
                    generateFallbackStage(stageName, stageIndex)
                }
                
                sessionManager.addStage(stage)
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
            "ui_design" to "UI Design",
            "audio_design" to "Audio & Sound Effects"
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
            val assets = if (stage.name == "audio_design") {
                val deferredAssets = stage.variants.mapIndexed { index, variant ->
                    async {
                        val progress = 0.2f + (0.8f * (index + 1) / stage.variants.size)
                        _uiState.update { it.copy(progress = progress) }
                        val result = sfxGenerator.generateSfx(variant.prompt)
                        if (result.isFailure) {
                            _uiState.update { it.copy(error = result.exceptionOrNull()?.message ?: "Audio generation failed") }
                            null
                        } else {
                            result.getOrNull()?.copy(id = variant.id)
                        }
                    }
                }
                deferredAssets.awaitAll().mapIndexed { index, asset ->
                    asset ?: GeneratedAsset(
                        id = stage.variants[index].id,
                        type = com.promptplay.app.domain.model.AssetType.AUDIO,
                        localPath = "file:///android_asset/error.mp3",
                        prompt = stage.variants[index].prompt
                    )
                }
            } else {
                val imageResult = variantGenerator.generateParallel(stage.variants) { progressInfo ->
                    _uiState.update { it.copy(progress = progressInfo.progress) }
                }
                imageResult.getOrElse { emptyList() }
            }
            
            sessionManager.setGeneratedAssets(stage.name, assets)
            _uiState.update { it.copy(isGenerating = false) }
        }
    }

    fun selectVariant(variantId: String) {
        val stageName = _uiState.value.stage?.name ?: return
        sessionManager.selectVariant(stageName, variantId)
    }

    fun onContinue(isLastStage: Boolean, onComplete: () -> Unit) {
        val currentStage = _uiState.value.stage
        val selectedVariantId = _uiState.value.selectedVariantId
        val session = sessionManager.session.value
        val is3D = session.gamePlan?.mode == com.promptplay.app.domain.model.GameMode.MODE_3D

        sessionManager.nextStage()

        val jobs = mutableListOf<kotlinx.coroutines.Job>()
        
        if (currentStage != null && currentStage.name != "audio_design" && selectedVariantId != null) {
            val selectedVariant = currentStage.variants.find { it.id == selectedVariantId }
            val asset = session.generatedAssets[currentStage.name]?.find { it.id == selectedVariantId }
            
            if (selectedVariant != null && asset != null) {
                val job = viewModelScope.launch {
                    try {
                        // 1. Re-generate High Quality Image
                        val hqResult = variantGenerator.generateHighQuality(selectedVariant)
                        val finalAsset = hqResult.getOrNull() ?: asset
                        
                        // Update session with HQ asset replacing the preview asset
                        val existing = sessionManager.session.value.generatedAssets[currentStage.name]?.toMutableList() ?: mutableListOf()
                        val assetIndex = existing.indexOfFirst { it.id == selectedVariantId }
                        if (assetIndex != -1) {
                            existing[assetIndex] = finalAsset
                            sessionManager.setGeneratedAssets(currentStage.name, existing)
                        }

                        // 2. If 3D, generate 3D model from the High Quality Image
                        if (is3D) {
                            val imageFile = java.io.File(java.net.URI(finalAsset.localPath))
                            val outputFile = java.io.File(imageFile.parentFile, "${finalAsset.id}.glb")
                            val result = model3DGenerator.generate3DFromImage(imageFile, outputFile)
                            if (result.isSuccess) {
                                val model3DAsset = finalAsset.copy(
                                    id = "${finalAsset.id}_3d",
                                    type = com.promptplay.app.domain.model.AssetType.MODEL_3D,
                                    localPath = outputFile.toURI().toString()
                                )
                                val currentAssets = sessionManager.session.value.generatedAssets[currentStage.name] ?: emptyList()
                                sessionManager.setGeneratedAssets(currentStage.name, currentAssets + model3DAsset)
                            } else {
                                android.util.Log.e("VariantViewModel", "Failed to generate 3D model", result.exceptionOrNull())
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("VariantViewModel", "Error in High Quality / 3D generation", e)
                    }
                }
                jobs.add(job)
            }
        }

        if (isLastStage) {
            val scriptJob = viewModelScope.launch {
                val scriptResult = planner.generateGameScript(session)
                scriptResult.onSuccess { scriptCode ->
                    val scriptAsset = GeneratedAsset(
                        id = "main_script",
                        type = com.promptplay.app.domain.model.AssetType.SCRIPT,
                        localPath = "main.js",
                        prompt = scriptCode
                    )
                    sessionManager.setGeneratedAssets("script", listOf(scriptAsset))
                }.onFailure {
                    android.util.Log.e("VariantViewModel", "Script generation failed", it)
                }
            }
            jobs.add(scriptJob)
        }

        if (jobs.isNotEmpty()) {
            _uiState.update { it.copy(isGenerating = true, progress = 0.5f) }
            viewModelScope.launch {
                jobs.forEach { it.join() }
                _uiState.update { it.copy(isGenerating = false) }
                onComplete()
            }
        } else {
            onComplete()
        }
    }

    fun onBack() {
        sessionManager.previousStage()
    }

    fun reRoll() {
        val stage = _uiState.value.stage ?: return
        generateImagesForStage(stage)
    }
}
