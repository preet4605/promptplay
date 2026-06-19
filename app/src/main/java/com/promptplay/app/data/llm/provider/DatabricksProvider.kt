package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

class DatabricksProvider(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Databricks",
    providerBaseUrl = "https://serving.api.databricks.com/api/2.0/serving-endpoints/v1/chat/completions",
    defaultModel = "databricks-meta-llama-3-1-70b-instruct",
    requiresKey = true,
    apiKeyProvider = apiKeyProvider
)
