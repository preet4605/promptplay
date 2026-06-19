package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class LLM7Provider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "LLM7.io",
    providerBaseUrl = "https://api.llm7.io/v1/chat/completions",
    defaultModel = "gpt-oss",
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
