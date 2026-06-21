package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class GitHubModelsProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "GitHub Models",
    providerBaseUrl = "https://models.github.ai/inference/chat/completions",
    defaultModels = listOf("gpt-4o", "gpt-4o-mini", "phi-4"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
