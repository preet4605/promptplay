package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class AgnesAIProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Agnes AI",
    providerBaseUrl = "https://apihub.agnes-ai.com/v1/chat/completions",
    defaultModels = listOf("agnes-2.0-flash"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
