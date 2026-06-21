package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class Ai21Provider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "AI21",
    providerBaseUrl = "https://api.ai21.com/studio/v1/chat/completions",
    defaultModels = listOf("jamba-large-1.7-2025-07", "jamba-mini-2-2026-01"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
