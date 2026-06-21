package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class GroqProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Groq",
    providerBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
    defaultModels = listOf("openai/gpt-oss-120b", "qwen/qwen3-32b", "qwen/qwen3.6-27b", "openai/gpt-oss-safeguard-20b", "openai/gpt-oss-20b", "meta-llama/llama-4-scout-17b-16e-instruct"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
