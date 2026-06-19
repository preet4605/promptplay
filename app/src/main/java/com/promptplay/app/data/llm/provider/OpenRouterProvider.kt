package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OpenRouterProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OpenRouter",
    providerBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModel = "anthropic/claude-3-haiku",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
