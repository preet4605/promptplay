package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class PollinationsTextProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Pollinations Text",
    providerBaseUrl = "https://text.pollinations.ai/openai/chat/completions",
    defaultModels = listOf("openai-large", "gemini-large", "openai", "mistral-large", "gemini", "mistral"),
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
