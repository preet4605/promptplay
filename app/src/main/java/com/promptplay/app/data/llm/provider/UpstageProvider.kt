package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class UpstageProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Upstage",
    providerBaseUrl = "https://api.upstage.ai/v1/solar/chat/completions",
    defaultModels = listOf("solar-pro", "solar-pro-2", "solar-mini-chat"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
