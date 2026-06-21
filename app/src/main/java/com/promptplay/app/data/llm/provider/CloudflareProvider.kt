package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class CloudflareProvider(
    engine: HttpClientEngine,
    accountId: String,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Cloudflare",
    providerBaseUrl = "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/v1/chat/completions",
    defaultModels = listOf("@cf/nvidia/nemotron-3-120b", "@cf/openai/gpt-oss-120b", "@cf/moonshot/kimi-k2.7-code", "@cf/qwen/qwen3-30b-a3b-fp8", "@cf/meta/llama-4-scout-17b", "@cf/meta/llama-3.1-8b-instruct", "@cf/zai-org/glm-4.7-flash"),
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
