package com.promptplay.app.domain.planner

import com.promptplay.app.data.llm.ProviderManager
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GamePlannerTest {

    private val providerManager = mockk<ProviderManager>()

    @Test
    fun `generatePlan returns success on valid JSON`() = runTest {
        val validJson = """
            {
              "game_plan": {
                "title": "Space Hero",
                "genre": "Shooter",
                "theme": "Sci-Fi",
                "mode": "2d",
                "description": "Shoot aliens"
              },
              "stage": {
                "name": "character_design",
                "question": "Choose your main character:",
                "variants": [
                  {"id": "char_1", "name": "A", "prompt": "A"},
                  {"id": "char_2", "name": "B", "prompt": "B"},
                  {"id": "char_3", "name": "C", "prompt": "C"},
                  {"id": "char_4", "name": "D", "prompt": "D"}
                ]
              }
            }
        """.trimIndent()
        
        coEvery { providerManager.chat(any()) } returns Result.success(validJson)

        val planner = GamePlanner(providerManager)
        val result = planner.generatePlan("Make a space game")
        
        assertTrue(result.isSuccess)
        assertEquals("Space Hero", result.getOrNull()?.gamePlan?.title)
        assertEquals(4, result.getOrNull()?.stage?.variants?.size)
    }

    @Test
    fun `generatePlan retries on invalid JSON`() = runTest {
        val invalidJson = "{ bad json"
        val validJson = """
            {
              "game_plan": { "title": "A", "genre": "B", "theme": "C", "mode": "3d", "description": "D" },
              "stage": {
                "name": "character_design",
                "question": "Q",
                "variants": [
                  {"id": "1", "name": "1", "prompt": "1"},
                  {"id": "2", "name": "2", "prompt": "2"},
                  {"id": "3", "name": "3", "prompt": "3"},
                  {"id": "4", "name": "4", "prompt": "4"}
                ]
              }
            }
        """.trimIndent()
        
        var calls = 0
        coEvery { providerManager.chat(any()) } answers {
            calls++
            if (calls == 1) Result.success(invalidJson)
            else Result.success(validJson)
        }

        val planner = GamePlanner(providerManager)
        val result = planner.generatePlan("retry test")
        
        assertTrue(result.isSuccess)
        assertEquals(2, calls)
    }
}
