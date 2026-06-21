package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class OvhAiProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "OVH AI",
    providerBaseUrl = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions",
    defaultModels = listOf("qwen2.5-vl-72b-instruct", "meta-llama-3_3-70b-instruct", "deepseek-r1-distill-llama-70b", "meta-llama-3_1-70b-instruct", "mixtral-8x7b-instruct-v0.1", "qwen2.5-coder-32b-instruct", "mistral-small-3.2-24b-instruct-2506", "mistral-nemo-instruct-2407", "llama-3.1-8b-instruct", "mistral-7b-instruct-v0.3"),
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
