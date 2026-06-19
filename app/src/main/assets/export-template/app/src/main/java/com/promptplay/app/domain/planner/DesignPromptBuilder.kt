package com.promptplay.app.domain.planner

import com.promptplay.app.domain.model.GameDesignSession

object DesignPromptBuilder {
    fun buildNextStagePrompt(session: GameDesignSession, nextStageName: String): String {
        val theme = session.gamePlan?.theme ?: "Default Theme"
        
        val previousChoices = session.choices.mapNotNull { choice ->
            val stage = session.stages.find { it.name == choice.stageName }
            val variant = stage?.variants?.find { it.id == choice.variantId }
            if (variant != null) {
                "- ${choice.stageName}: ${variant.name} (${variant.prompt})"
            } else {
                null
            }
        }.joinToString("\n")
        
        // Extract the style from the character_design choice to act as the visual anchor
        val characterChoice = session.choices.find { it.stageName == "character_design" }
        val characterVariant = characterChoice?.let { choice ->
            session.stages.flatMap { it.variants }.find { it.id == choice.variantId }
        }
        val style = characterVariant?.prompt ?: "consistent game art style"

        return """
            The user is building a game with this theme: $theme.
            Previous choices:
            $previousChoices
            
            Now generate 4 variants for the $nextStageName.
            All variants must use the SAME style: $style.
            Output ONLY valid JSON with the same structure as before.
        """.trimIndent()
    }
}
