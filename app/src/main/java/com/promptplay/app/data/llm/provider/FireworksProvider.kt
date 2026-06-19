package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class FireworksProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Fireworks AI",
    providerBaseUrl = "https://api.fireworks.ai/inference/v1/chat/completions",
    defaultModel = "accounts/fireworks/models/llama-v3p1-8b-instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
