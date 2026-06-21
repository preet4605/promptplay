package com.promptplay.app.domain.planner

import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.GameDesignSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Applying the 'agent-evaluation' skill to run an Adversarial Test
 * against the LLM Agent's validation boundary.
 */
class GamePlannerAdversarialTest {

    @Test
    fun testAdversarialHallucinationIsCaughtAndFixed() = runBlocking {
        val fakeLlmProvider = object : com.promptplay.app.domain.api.LlmProvider {
            override val config = com.promptplay.app.domain.api.ProviderConfig("fake", "fake", false, "fake", "fake")
            var attemptCount = 0
            override suspend fun chat(messages: List<ChatMessage>, model: String?): Result<String> {
                attemptCount++
                
                // On the first attempt, the LLM acts adversarially and hallucinates a "bird" entity
                if (attemptCount == 1) {
                    return Result.success("""
                        ```javascript
                        function update(dt) {
                            move("bird", 10 * dt, 0); // VIOLATION!
                        }
                        ```
                    """.trimIndent())
                }
                
                // The Validation layer should catch the error and feed it back to us.
                // We verify that the last message is the error feedback.
                val lastMsg = messages.last().content
                assertTrue("Expected feedback about hallucination, but got: $lastMsg", 
                    lastMsg.contains("CRITICAL ERROR") && lastMsg.contains("bird"))
                
                // On the second attempt, the LLM complies.
                return Result.success("""
                        ```javascript
                        function update(dt) {
                            move("player", 10 * dt, 0); // FIXED!
                        }
                        ```
                """.trimIndent())
            }
        }

        val dummyKeyStore = object : com.promptplay.app.data.llm.UserKeyStore {
            override fun saveKey(providerName: String, key: String) {}
            override fun getKey(providerName: String): String? = "true" // return true for toggles
            override fun clearKey(providerName: String) {}
            override fun hasKey(providerName: String): Boolean = true
        }

        val providerManager = ProviderManager(listOf(fakeLlmProvider), dummyKeyStore)
        val planner = GamePlanner(providerManager)
        val dummySession = GameDesignSession("test")

        val result = planner.generateGameScript(dummySession)

        // Verify that the script generation ultimately succeeded
        assertTrue(result.isSuccess)
        
        // Verify that the final output uses the correct entity
        val script = result.getOrThrow()
        assertTrue(script.contains("player"))
        assertFalse(script.contains("bird"))
    }
}
