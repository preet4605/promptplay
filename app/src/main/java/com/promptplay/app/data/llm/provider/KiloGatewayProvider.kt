package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class KiloGatewayProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Kilo Gateway",
    providerBaseUrl = "https://api.kilo.ai/api/gateway/v1/chat/completions",
    defaultModel = "gpt-3.5-turbo:free",
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
