package com.promptplay.app.data.llm.provider

import io.ktor.client.engine.HttpClientEngine

/**
 * Ollama provider that targets a local Ollama instance.
 * Default base URL is http://10.0.2.2:11434 (emulator host alias for localhost).
 * Override [baseUrl] to point at a different host (e.g. http://localhost:11434 on a real device
 * with Termux, or a custom remote host).
 */
class OllamaCloudProvider(
    engine: HttpClientEngine,
    // 10.0.2.2 is the Android emulator alias for the host machine's localhost.
    // Use http://localhost:11434 when running on a physical device with Ollama installed locally.
    baseUrl: String = "http://10.0.2.2:11434/v1/chat/completions",
    apiKeyProvider: () -> String? = { null }
) : OpenAICompatProvider(
    engine = engine,
    providerName = "Ollama",
    providerBaseUrl = baseUrl,
    defaultModels = listOf("glm-5.2", "nemotron-3-ultra", "gemma-4:27b", "minimax-m3", "kimi-k2.7-code", "qwen-3.5", "gpt-oss:20b-cloud"),
    requiresKey = false,
    apiKeyProvider = apiKeyProvider
)
