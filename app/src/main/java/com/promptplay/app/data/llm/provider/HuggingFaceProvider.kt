package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class HuggingFaceProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "HuggingFace",
    providerBaseUrl = "https://api-inference.huggingface.co/models/mistralai/Mixtral-8x7B-Instruct-v0.1/v1/chat/completions",
    defaultModel = "mistralai/Mixtral-8x7B-Instruct-v0.1",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
