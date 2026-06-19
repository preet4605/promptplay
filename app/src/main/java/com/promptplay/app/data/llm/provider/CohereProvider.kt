package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class CohereProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Cohere",
    providerBaseUrl = "https://api.cohere.com/compatibility/v1/chat/completions",
    defaultModel = "command-r-plus",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
