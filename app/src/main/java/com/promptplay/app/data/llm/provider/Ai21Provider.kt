package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class Ai21Provider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "AI21",
    providerBaseUrl = "https://api.ai21.com/studio/v1/chat/completions",
    defaultModel = "jamba-1.5-mini",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
