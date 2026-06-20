package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class Variant(
    val id: String,
    val name: String,
    val prompt: String,
    val seed: Int = Random.nextInt(1_000_000)
)

@Serializable
data class DesignStage(
    val name: String,
    val question: String,
    val variants: List<Variant>
)

@Serializable
data class Choice(
    val stageName: String,
    val variantId: String,
    val variantName: String
)

@Serializable
enum class AssetType { IMAGE, AUDIO, MODEL_3D, SCRIPT }

@Serializable
data class GeneratedAsset(
    val id: String,
    val type: AssetType,
    val localPath: String,
    val sourceUrl: String? = null,
    val prompt: String? = null,
    val sizeBytes: Long? = null,
    val dimensions: String? = null,
    val isGenerating: Boolean = false
)

@Serializable
data class GameDesignSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val userPrompt: String = "",
    val gamePlan: GamePlan? = null,
    val currentStageIndex: Int = 0,
    val stages: List<DesignStage> = emptyList(),
    val choices: List<Choice> = emptyList(),
    val generatedAssets: Map<String, List<GeneratedAsset>> = emptyMap()
)
