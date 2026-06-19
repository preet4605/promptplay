package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OpenCodeZenProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OpenCode Zen",
    providerBaseUrl = "https://opencode.ai/zen/v1/chat/completions",
    defaultModel = "DeepSeek-V4",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
