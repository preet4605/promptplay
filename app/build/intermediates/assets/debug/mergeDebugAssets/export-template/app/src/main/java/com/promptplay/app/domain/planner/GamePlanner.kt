package com.promptplay.app.domain.planner

import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.GameMode
import com.promptplay.app.domain.model.GamePlan
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PlannerGamePlanDto(
    val title: String,
    val genre: String,
    val theme: String,
    val mode: String, // "2d" or "3d"
    val description: String
)

@Serializable
data class PlannerResponseDto(
    val game_plan: PlannerGamePlanDto,
    val stage: DesignStage
)

data class PlannerResult(
    val gamePlan: GamePlan,
    val stage: DesignStage
)

class GamePlanner(
    private val providerManager: ProviderManager,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) {
    suspend fun generatePlan(userPrompt: String, retries: Int = 2): Result<PlannerResult> {
        var attempt = 0
        var lastError: Exception? = null

        val messages = listOf(
            ChatMessage(role = "system", content = PromptTemplates.SYSTEM_PROMPT),
            ChatMessage(role = "user", content = userPrompt)
        )

        while (attempt <= retries) {
            try {
                val result = providerManager.chat(messages)
                val responseText = result.getOrThrow()
                
                val cleanJson = responseText.replace(Regex("```json|```"), "").trim()
                
                val parsed = json.decodeFromString<PlannerResponseDto>(cleanJson)
                
                if (parsed.stage.name != "character_design") {
                    throw IllegalArgumentException("First stage must be character_design")
                }
                if (parsed.stage.variants.size != 4) {
                    throw IllegalArgumentException("Must provide exactly 4 variants")
                }

                val gameMode = when (parsed.game_plan.mode.lowercase()) {
                    "3d" -> GameMode.MODE_3D
                    else -> GameMode.MODE_2D
                }

                val gamePlan = GamePlan(
                    title = parsed.game_plan.title,
                    genre = parsed.game_plan.genre,
                    theme = parsed.game_plan.theme,
                    mode = gameMode,
                    description = parsed.game_plan.description
                )

                return Result.success(PlannerResult(gamePlan, parsed.stage))
            } catch (e: Exception) {
                lastError = e
                attempt++
            }
        }

        return Result.failure(lastError ?: Exception("Unknown error generating game plan"))
    }
}
