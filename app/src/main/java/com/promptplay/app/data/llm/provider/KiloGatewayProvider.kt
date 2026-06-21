package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class KiloGatewayProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Kilo Gateway",
    providerBaseUrl = "https://api.kilo.ai/api/gateway/v1/chat/completions",
    defaultModels = listOf("z-ai/glm-5:free", "minimax/minimax-m2.1:free", "kilo/auto-free"),
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
