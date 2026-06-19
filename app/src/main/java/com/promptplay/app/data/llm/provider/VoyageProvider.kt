package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class VoyageProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Voyage AI",
    providerBaseUrl = "https://api.voyageai.com/v1/chat/completions",
    defaultModel = "voyage-large-2-instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
