package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OvhAiProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OVH AI",
    providerBaseUrl = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions",
    defaultModel = "gpt-oss",
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
