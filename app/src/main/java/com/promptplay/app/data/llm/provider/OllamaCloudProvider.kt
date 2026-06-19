package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OllamaCloudProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Ollama Cloud",
    providerBaseUrl = "https://ollama.com/v1/chat/completions",
    defaultModel = "llama3",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
