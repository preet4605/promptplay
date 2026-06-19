package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class XAiProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "xAI",
    providerBaseUrl = "https://api.x.ai/v1/chat/completions",
    defaultModel = "grok-beta",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
