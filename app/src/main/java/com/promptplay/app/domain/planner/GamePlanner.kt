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
    val reasoning: String? = null,
    val game_plan: PlannerGamePlanDto,
    val stage: DesignStage
)

@Serializable
data class PlannerStageResponseDto(
    val reasoning: String? = null,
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
                android.util.Log.d("PromptPlay-Planner", "LLM Response: $responseText")
                
                var cleanResponse = responseText.trim()
                val cleanJson = extractJson(cleanResponse)
                

                android.util.Log.d("PromptPlay-Planner", "Attempting to parse JSON: $cleanJson")
                val parsed = json.decodeFromString<PlannerResponseDto>(cleanJson)
                
                if (!parsed.stage.name.trim().equals("character_selection", ignoreCase = true)) {
                    throw IllegalArgumentException("First stage must be character_selection")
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

                val stage = parsed.stage.copy(
                    variants = parsed.stage.variants.map { it.copy(id = "${it.id}_${java.util.UUID.randomUUID().toString().take(8)}") }
                )

                return Result.success(PlannerResult(gamePlan, stage))
            } catch (e: Exception) {
                android.util.Log.e("PromptPlay-Planner", "Error during generation attempt $attempt", e)
                lastError = e
                attempt++
            }
        }

        return Result.failure(lastError ?: Exception("Unknown error generating game plan"))
    }

    suspend fun generateStage(session: com.promptplay.app.domain.model.GameDesignSession, stageName: String, retries: Int = 2): Result<DesignStage> {
        val nextStagePrompt = DesignPromptBuilder.buildNextStagePrompt(session, stageName)
        
        val messages = listOf(
            ChatMessage(role = "system", content = "You are a master game designer. Generate 4 design variants for $stageName.\n" +
                "CRITICAL: You must output a 'reasoning' step outlining your thought process before the stage JSON.\n" +
                "Output ONLY valid JSON structure:\n" +
                "{\n  \"reasoning\": \"First, I will brainstorm ideas...\",\n  \"stage\": {\n    \"name\": \"$stageName\",\n    \"question\": \"Choose your...\",\n    \"variants\": [\n      {\"id\": \"var_1\", \"name\": \"...\", \"prompt\": \"...\"},\n      ...\n    ]\n  }\n}"),
            ChatMessage(role = "user", content = nextStagePrompt)
        )
        
        var attempt = 0
        var lastError: Exception? = null

        while (attempt <= retries) {
            try {
                val result = providerManager.chat(messages)
                val responseText = result.getOrThrow()
                
                var cleanResponse = responseText.trim()
                val cleanJson = extractJson(cleanResponse)
                
                android.util.Log.d("PromptPlay-Planner", "Attempting to parse Stage JSON: $cleanJson")
                val rawStage = try {
                    json.decodeFromString<PlannerStageResponseDto>(cleanJson).stage
                } catch (wrapperEx: Exception) {
                    android.util.Log.e("PromptPlay-Planner", "Failed wrapper parse, trying raw stage", wrapperEx)
                    json.decodeFromString<DesignStage>(cleanJson)
                }
                
                val stage = rawStage.copy(
                    variants = rawStage.variants.map { it.copy(id = "${it.id}_${java.util.UUID.randomUUID().toString().take(8)}") }
                )
                return Result.success(stage)
            } catch (e: Exception) {
                android.util.Log.e("PromptPlay-Planner", "Error generating stage $stageName on attempt $attempt", e)
                lastError = e
                attempt++
            }
        }
        return Result.failure(lastError ?: Exception("Unknown error generating stage"))
    }

    suspend fun generateGameScript(session: com.promptplay.app.domain.model.GameDesignSession, retries: Int = 3): Result<String> {
        val prompt = DesignPromptBuilder.buildScriptGenerationPrompt(session)
        val messages = mutableListOf(
            ChatMessage(role = "system", content = "You are an AI that ONLY outputs raw JavaScript code. No explanations, no markdown fences."),
            ChatMessage(role = "user", content = prompt)
        )

        var attempt = 0
        var lastError: Exception? = null

        while (attempt <= retries) {
            try {
                val result = providerManager.chat(messages)
                val responseText = result.getOrThrow()
                
                var cleanResponse = responseText.trim()
                if (cleanResponse.startsWith("```")) {
                    cleanResponse = cleanResponse.lines().drop(1).dropLast(1).joinToString("\n").trim()
                }
                
                // VALIDATION LAYER: Check for hallucinated entity IDs
                val idPattern = Regex("""(?:move|setPosition|getEntityX|getEntityY|setText|findEntity|destroy)\(["']([^"']+)["']""")
                val matchResults = idPattern.findAll(cleanResponse)
                val foundIds = matchResults.map { it.groupValues[1] }.toSet()
                val invalidIds = foundIds - setOf("player", "background", "obstacle_1", "item_1")
                
                if (invalidIds.isNotEmpty()) {
                    val errorMsg = "CRITICAL ERROR: You hallucinated invalid entity IDs: $invalidIds. You are ONLY allowed to use 'player', 'background', 'obstacle_1', 'item_1'. Please rewrite the code and fix this."
                    android.util.Log.e("PromptPlay-Planner", "Validation failed: $errorMsg")
                    messages.add(ChatMessage(role = "assistant", content = responseText))
                    messages.add(ChatMessage(role = "user", content = errorMsg))
                    throw Exception("Validation failed: $errorMsg")
                }
                
                return Result.success(cleanResponse)
            } catch (e: Exception) {
                android.util.Log.e("PromptPlay-Planner", "Error generating game script on attempt $attempt", e)
                lastError = e
                attempt++
            }
        }
        return Result.failure(lastError ?: Exception("Unknown error generating script"))
    }

    companion object {
        fun extractJson(responseText: String): String {
            val codeBlockRegex = Regex("```(?:json)?\\s*(\\{.*?\\})\\s*```", RegexOption.DOT_MATCHES_ALL)
            val match = codeBlockRegex.find(responseText)
            if (match != null) {
                return match.groupValues[1]
            }

            val firstBrace = responseText.indexOf('{')
            if (firstBrace == -1) {
                throw IllegalArgumentException("Response does not contain a valid JSON object")
            }

            var braceCount = 0
            var inString = false
            var escapeNext = false

            for (i in firstBrace until responseText.length) {
                val c = responseText[i]
                
                if (escapeNext) {
                    escapeNext = false
                    continue
                }

                if (c == '\\') {
                    escapeNext = true
                    continue
                }

                if (c == '"') {
                    inString = !inString
                    continue
                }

                if (!inString) {
                    if (c == '{') braceCount++
                    else if (c == '}') {
                        braceCount--
                        if (braceCount == 0) {
                            return responseText.substring(firstBrace, i + 1)
                        }
                    }
                }
            }

            val lastBrace = responseText.lastIndexOf('}')
            if (lastBrace <= firstBrace) {
                throw IllegalArgumentException("Response does not contain a valid JSON object")
            }
            return responseText.substring(firstBrace, lastBrace + 1)
        }
    }
}
