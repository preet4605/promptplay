package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class DeepInfraProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "DeepInfra",
    providerBaseUrl = "https://api.deepinfra.com/v1/openai/chat/completions",
    defaultModel = "meta-llama/Meta-Llama-3.1-70B-Instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
