package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OpenRouterProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OpenRouter",
    providerBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModels = listOf("deepseek/deepseek-chat-v3-0324:free", "qwen/qwen3-235b-a22b:free", "meta-llama/llama-4-maverick:free", "openrouter/free"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
