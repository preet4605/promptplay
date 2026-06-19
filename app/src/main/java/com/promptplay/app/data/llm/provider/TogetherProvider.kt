package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class TogetherProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Together AI",
    providerBaseUrl = "https://api.together.xyz/v1/chat/completions",
    defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
