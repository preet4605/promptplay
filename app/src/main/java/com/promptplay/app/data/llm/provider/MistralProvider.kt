package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class MistralProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Mistral",
    providerBaseUrl = "https://api.mistral.ai/v1/chat/completions",
    defaultModels = listOf("mistral-large-latest", "mistral-medium-3.5", "devstral-2", "mistral-small-2603", "ministral-3-14b", "ministral-3-8b", "ministral-3-3b"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
