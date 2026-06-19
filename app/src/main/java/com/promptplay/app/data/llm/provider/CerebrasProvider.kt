package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class CerebrasProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Cerebras",
    providerBaseUrl = "https://api.cerebras.ai/v1/chat/completions",
    defaultModel = "llama3.1-70b",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
