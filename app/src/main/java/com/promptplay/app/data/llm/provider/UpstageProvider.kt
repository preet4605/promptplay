package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class UpstageProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Upstage",
    providerBaseUrl = "https://api.upstage.ai/v1/solar/chat/completions",
    defaultModel = "solar-1-mini-chat",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
