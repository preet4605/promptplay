package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class NvidiaNimProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "NVIDIA NIM",
    providerBaseUrl = "https://integrate.api.nvidia.com/v1/chat/completions",
    defaultModel = "meta/llama-3.1-70b-instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
