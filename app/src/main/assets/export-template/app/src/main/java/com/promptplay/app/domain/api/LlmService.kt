package com.promptplay.app.domain.api

/**
 * A higher-level service that manages interaction with the currently selected [LlmProvider].
 */
interface LlmService {
    /**
     * Sends a simple chat request with a system prompt and a user prompt.
     * @param systemPrompt The instructions for the LLM.
     * @param userPrompt The input from the user.
     * @return A Result containing the response string if successful, or an exception otherwise.
     */
    suspend fun chat(systemPrompt: String, userPrompt: String): Result<String>
}
