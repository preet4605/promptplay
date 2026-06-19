package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class GitHubModelsProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "GitHub Models",
    providerBaseUrl = "https://models.github.ai/inference/chat/completions",
    defaultModel = "gpt-4o",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
