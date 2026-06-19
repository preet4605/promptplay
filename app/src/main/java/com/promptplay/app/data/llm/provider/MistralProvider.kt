package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class MistralProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Mistral",
    providerBaseUrl = "https://api.mistral.ai/v1/chat/completions",
    defaultModel = "mistral-large-latest",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
