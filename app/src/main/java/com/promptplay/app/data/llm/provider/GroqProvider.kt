package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class GroqProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Groq",
    providerBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
    defaultModel = "llama-3.3-70b-versatile",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
