package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class CerebrasProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Cerebras",
    providerBaseUrl = "https://api.cerebras.ai/v1/chat/completions",
    defaultModels = listOf("llama-3.3-70b", "llama-4-scout-17b-16e-instruct", "llama3.1-8b"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
