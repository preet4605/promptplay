package com.promptplay.app.data.llm.provider

import com.promptplay.app.domain.model.ChatMessage
import io.ktor.client.engine.HttpClientEngine

/**
 * VoyageAI is an embeddings-only API — it does NOT support chat completions.
 * This provider stub is retained for registration purposes but immediately
 * returns an [UnsupportedOperationException] if [chat] is ever called.
 *
 * Do NOT route chat traffic to this provider. If VoyageAI adds a chat endpoint
 * in the future, remove this override.
 */
class VoyageProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Voyage AI",
    providerBaseUrl = "https://api.voyageai.com/v1/embeddings",
    defaultModels = listOf("voyage-4-large", "voyage-4", "voyage-4-lite", "voyage-4-nano"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
) {
    override suspend fun chat(messages: List<ChatMessage>): Result<String> {
        return Result.failure(
            UnsupportedOperationException(
                "VoyageAI does not support chat completions. " +
                "It is an embeddings-only API."
            )
        )
    }
}
