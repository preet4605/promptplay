package com.promptplay.app.domain.planner

import com.promptplay.app.domain.model.Choice
import com.promptplay.app.domain.model.DesignStage
import com.promptplay.app.domain.model.GameDesignSession
import com.promptplay.app.domain.model.GameMode
import com.promptplay.app.domain.model.GamePlan
import com.promptplay.app.domain.model.Variant
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignPromptBuilderTest {

    @Test
    fun `buildNextStagePrompt includes theme and previous choices`() {
        val plan = GamePlan("Title", "RPG", "Fantasy", GameMode.MODE_2D, "Desc")
        val variant1 = Variant("c1", "Knight", "Pixel art knight")
        val stage1 = DesignStage("character_design", "Choose char", listOf(variant1))
        val choice1 = Choice("character_design", "c1", "Knight")
        
        val session = GameDesignSession(
            gamePlan = plan,
            stages = listOf(stage1),
            choices = listOf(choice1)
        )

        val prompt = DesignPromptBuilder.buildNextStagePrompt(session, "environment_design")
        
        assertTrue(prompt.contains("theme: Fantasy"))
        assertTrue(prompt.contains("- character_design: Knight (Pixel art knight)"))
        assertTrue(prompt.contains("SAME style: Pixel art knight"))
        assertTrue(prompt.contains("generate 4 variants for the environment_design"))
    }
}
