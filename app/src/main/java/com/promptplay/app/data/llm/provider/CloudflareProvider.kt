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
    defaultModel = "@cf/meta/llama-3-8b-instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
