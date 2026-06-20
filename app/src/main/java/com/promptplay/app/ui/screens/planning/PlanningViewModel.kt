package com.promptplay.app.ui.screens.planning

import androidx.lifecycle.ViewModel
import com.promptplay.app.domain.planner.GamePlanner
import com.promptplay.app.domain.session.GameDesignSessionManager
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.GamePlan
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.promptplay.app.util.AppError
import com.promptplay.app.util.AppErrorException

data class PlanningUiState(
    val currentStepIndex: Int = 0,
    val steps: List<String> = listOf(
        "Analyzing prompt...",
        "Selecting template...",
        "Drafting game logic...",
        "Generating assets...",
        "Finalizing plan..."
    ),
    val isError: Boolean = false,
    val error: AppError? = null,
    val lastRetryTime: Long? = null,
    val isComplete: Boolean = false
)


class PlanningViewModel(
    private val planner: GamePlanner,
    private val sessionManager: GameDesignSessionManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlanningUiState())
    val uiState: StateFlow<PlanningUiState> = _uiState.asStateFlow()

    fun startPlanning() {
        _uiState.value = PlanningUiState() // Reset
        viewModelScope.launch {
            val userPrompt = sessionManager.session.value.userPrompt
            
            // Advance UI state to simulate progress while waiting for network
            _uiState.value = _uiState.value.copy(currentStepIndex = 1)
            
            val result = planner.generatePlan(userPrompt)
            
            if (result.isSuccess) {
                val plannerResult = result.getOrThrow()
                val gamePlan = plannerResult.gamePlan
                val firstStage = plannerResult.stage
                
                sessionManager.setPlan(gamePlan, firstStage)
                _uiState.value = _uiState.value.copy(currentStepIndex = _uiState.value.steps.lastIndex, isComplete = true)
            } else {
                val ex = result.exceptionOrNull()
                val appError = (ex as? AppErrorException)?.error ?: AppError.UnknownError(ex ?: Exception("Unknown Error"))
                _uiState.value = _uiState.value.copy(isError = true, error = appError)
            }
        }
    }

    fun triggerErrorForTest() {
        _uiState.value = _uiState.value.copy(isError = true, error = AppError.NetworkError)
    }

    fun retry() {
        _uiState.value = _uiState.value.copy(lastRetryTime = System.currentTimeMillis())
        startPlanning()
    }
}
