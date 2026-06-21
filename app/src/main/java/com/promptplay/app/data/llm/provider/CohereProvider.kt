package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class CohereProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Cohere",
    providerBaseUrl = "https://api.cohere.ai/compatibility/v1/chat/completions",
    defaultModels = listOf("command-a-plus-05-2026", "command-a-05-2026", "aya-expanse-32b", "aya-expanse-8b"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
