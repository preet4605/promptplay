package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class RekaProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Reka",
    providerBaseUrl = "https://api.reka.ai/v1/chat/completions",
    defaultModels = listOf("reka-core", "reka-flash", "reka-edge"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
