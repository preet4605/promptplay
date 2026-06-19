package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class RekaProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Reka",
    providerBaseUrl = "https://api.reka.ai/v1/chat/completions",
    defaultModel = "reka-flash-3",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
