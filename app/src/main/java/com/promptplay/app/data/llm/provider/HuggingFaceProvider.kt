package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class HuggingFaceProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "HuggingFace",
    providerBaseUrl = "https://router.huggingface.co/hf-inference/v1/chat/completions",
    defaultModels = listOf("deepseek-ai/DeepSeek-V3-0324", "meta-llama/Llama-3.1-70B-Instruct", "mistralai/Mixtral-8x7B-Instruct-v0.1", "meta-llama/Llama-3.1-8B-Instruct", "mistralai/Mistral-7B-Instruct-v0.3"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
