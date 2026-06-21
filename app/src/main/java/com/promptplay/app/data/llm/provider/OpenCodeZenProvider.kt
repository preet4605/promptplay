package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OpenCodeZenProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OpenCode Zen",
    providerBaseUrl = "https://opencode.ai/zen/v1/chat/completions",
    defaultModels = listOf("opencode/nemotron-3-super-free", "opencode/mimo-v2-pro-free", "opencode/minimax-m2.5-free", "opencode/big-pickle"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
