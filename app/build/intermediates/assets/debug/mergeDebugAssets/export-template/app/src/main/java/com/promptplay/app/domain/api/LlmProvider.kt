package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig

/**
 * An interface for communicating with an underlying LLM API.
 */
interface LlmProvider {
    /**
     * Configuration for this provider.
     */
    val config: ProviderConfig

    /**
     * Sends a chat request to the LLM.
     * @param messages The list of messages in the conversation history.
     * @return A Result containing the response string if successful, or an exception otherwise.
     */
    suspend fun chat(messages: List<ChatMessage>): Result<String>
}
