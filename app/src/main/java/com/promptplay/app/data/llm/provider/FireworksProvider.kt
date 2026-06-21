package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class FireworksProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Fireworks AI",
    providerBaseUrl = "https://api.fireworks.ai/inference/v1/chat/completions",
    defaultModels = listOf("accounts/fireworks/models/deepseek-r1", "accounts/fireworks/models/llama-v3p1-70b-instruct", "accounts/fireworks/models/firefunction-v1"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
