package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class TogetherProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Together AI",
    providerBaseUrl = "https://api.together.xyz/v1/chat/completions",
    defaultModels = listOf("deepseek-ai/DeepSeek-R1", "meta-llama/Llama-3.3-70B-Instruct", "Qwen/Qwen3.5-7B-Instruct"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
