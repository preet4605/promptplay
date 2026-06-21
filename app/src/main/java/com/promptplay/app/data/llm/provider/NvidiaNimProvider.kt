package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class NvidiaNimProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "NVIDIA NIM",
    providerBaseUrl = "https://integrate.api.nvidia.com/v1/chat/completions",
    defaultModels = listOf("meta/llama-3.1-405b-instruct", "nvidia/nemotron-4-340b-instruct", "meta/llama-3.3-70b-instruct", "mistralai/mixtral-8x22b-instruct-v0.1", "deepseek-ai/deepseek-coder-33b-instruct", "google/gemma-2-27b-it", "meta/llama-3.1-8b-instruct", "mistralai/mistral-7b-instruct-v0.3", "microsoft/phi-3-mini-128k-instruct"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
