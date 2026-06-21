package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class LLM7Provider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "LLM7.io",
    providerBaseUrl = "https://api.llm7.io/v1/chat/completions",
    defaultModels = listOf("pro", "default", "fast"),
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
