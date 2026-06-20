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
                
                var cleanResponse = responseText.trim()
                if (cleanResponse.startsWith("```")) {
                    cleanResponse = cleanResponse.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                }
                val firstBrace = cleanResponse.indexOf('{')
                val lastBrace = cleanResponse.lastIndexOf('}')
                if (firstBrace == -1 || lastBrace == -1 || lastBrace <= firstBrace) {
                    throw IllegalArgumentException("Response does not contain a valid JSON object")
                }
                val cleanJson = cleanResponse.substring(firstBrace, lastBrace + 1)
                
                val parsed = json.decodeFromString<PlannerResponseDto>(cleanJson)
                
                if (!parsed.stage.name.trim().equals("character_design", ignoreCase = true)) {
                    throw IllegalArgumentException("First stage must be character_design")
                }
                if (parsed.stage.variants.isEmpty()) {
                    throw IllegalArgumentException("Must provide at least 1 variant")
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

    suspend fun generateStage(session: com.promptplay.app.domain.model.GameDesignSession, stageName: String): Result<DesignStage> {
        val nextStagePrompt = DesignPromptBuilder.buildNextStagePrompt(session, stageName)
        
        val messages = listOf(
            ChatMessage(role = "system", content = "You are a game designer. Generate 4 design variants for $stageName. Output ONLY valid JSON containing a single 'stage' object with 'name', 'question', and exactly 4 'variants' (id, name, prompt). Structure:\n" +
                "{\n  \"stage\": {\n    \"name\": \"$stageName\",\n    \"question\": \"Choose your...\",\n    \"variants\": [\n      {\"id\": \"var_1\", \"name\": \"...\", \"prompt\": \"...\"},\n      ...\n    ]\n  }\n}"),
            ChatMessage(role = "user", content = nextStagePrompt)
        )
        
        try {
            val result = providerManager.chat(messages)
            val responseText = result.getOrThrow()
            
            var cleanResponse = responseText.trim()
            if (cleanResponse.startsWith("```")) {
                cleanResponse = cleanResponse.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            }
            val firstBrace = cleanResponse.indexOf('{')
            val lastBrace = cleanResponse.lastIndexOf('}')
            if (firstBrace == -1 || lastBrace == -1 || lastBrace <= firstBrace) {
                throw IllegalArgumentException("Response does not contain a valid JSON object")
            }
            val cleanJson = cleanResponse.substring(firstBrace, lastBrace + 1)
            
            val stage = try {
                @Serializable
                data class StageWrapper(val stage: DesignStage)
                json.decodeFromString<StageWrapper>(cleanJson).stage
            } catch (wrapperEx: Exception) {
                json.decodeFromString<DesignStage>(cleanJson)
            }
            return Result.success(stage)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
