package com.promptplay.app.domain.session

import com.promptplay.app.domain.model.Choice
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.GameDesignSession
import com.promptplay.app.domain.model.GameManifest
import com.promptplay.app.domain.model.GamePlan
import com.promptplay.app.domain.model.GameInfo
import com.promptplay.app.domain.model.AssetRef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SessionState {
    PLANNING,
    SELECTING,
    GENERATING,
    PREVIEW,
    EXPORT
}

class GameDesignSessionManager(
    initialSession: GameDesignSession = GameDesignSession()
) {
    private val _session = MutableStateFlow(initialSession)
    val session: StateFlow<GameDesignSession> = _session.asStateFlow()

    private val _state = MutableStateFlow(if (initialSession.gamePlan == null) SessionState.PLANNING else SessionState.SELECTING)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun startNew(prompt: String) {
        _session.value = GameDesignSession(userPrompt = prompt)
        _state.value = SessionState.PLANNING
    }

    fun setPlan(plan: GamePlan, firstStage: DesignStage) {
        _session.update { 
            it.copy(
                gamePlan = plan,
                stages = listOf(firstStage),
                currentStageIndex = 0,
                choices = emptyList(),
                generatedAssets = emptyMap()
            )
        }
        _state.value = SessionState.SELECTING
    }

    fun selectVariant(stageName: String, variantId: String) {
        val stage = _session.value.stages.find { it.name == stageName } ?: return
        val variant = stage.variants.find { it.id == variantId } ?: return
        
        _session.update { current ->
            val newChoices = current.choices.toMutableList()
            newChoices.removeAll { it.stageName == stageName }
            newChoices.add(Choice(stageName, variantId, variant.name))
            current.copy(choices = newChoices)
        }
    }

    fun nextStage(newStage: DesignStage? = null) {
        _session.update { current ->
            val stages = current.stages.toMutableList()
            if (newStage != null && !stages.any { it.name == newStage.name }) {
                stages.add(newStage)
            }
            current.copy(
                stages = stages,
                currentStageIndex = current.currentStageIndex + 1
            )
        }
        _state.value = SessionState.SELECTING
    }

    fun previousStage() {
        _session.update { current ->
            if (current.currentStageIndex > 0) {
                current.copy(currentStageIndex = current.currentStageIndex - 1)
            } else {
                current
            }
        }
        _state.value = SessionState.SELECTING
    }

    fun reRollStage(newStage: DesignStage) {
        _session.update { current ->
            val stages = current.stages.toMutableList()
            if (current.currentStageIndex < stages.size) {
                stages[current.currentStageIndex] = newStage
            }
            current.copy(stages = stages)
        }
        _state.value = SessionState.SELECTING
    }

    fun setGenerating() {
        _state.value = SessionState.GENERATING
    }

    fun finalize() {
        _state.value = SessionState.PREVIEW
    }
    
    fun setExporting() {
        _state.value = SessionState.EXPORT
    }

    fun toManifest(): Result<GameManifest> {
        val currentSession = _session.value
        val plan = currentSession.gamePlan ?: return Result.failure(IllegalStateException("No game plan"))
        
        val manifest = GameManifest(
            version = 1,
            game = GameInfo(
                title = plan.title,
                genre = plan.genre,
                theme = plan.theme,
                mode = plan.mode
            ),
            assets = currentSession.generatedAssets.values.flatten().map { 
                AssetRef(id = it.id, type = it.type, src = it.localPath) 
            },
            entities = emptyList(),
            scripts = emptyList()
        )
        return Result.success(manifest)
    }
}
