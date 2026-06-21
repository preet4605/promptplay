package com.promptplay.app.data.llm.provider

import com.promptplay.app.data.llm.UserKeyStore
import io.ktor.client.engine.HttpClientEngine
import com.promptplay.app.domain.api.LlmProvider

object LlmProviderFactory {
    fun createProviders(httpEngine: HttpClientEngine, userKeyStore: UserKeyStore): List<LlmProvider> {
        val providers = listOf(
            GroqProvider(httpEngine) { userKeyStore.getKey("Groq") },
            CerebrasProvider(httpEngine) { userKeyStore.getKey("Cerebras") },
            NvidiaNimProvider(httpEngine) { userKeyStore.getKey("NVIDIA NIM") },
            MistralProvider(httpEngine) { userKeyStore.getKey("Mistral") },
            GitHubModelsProvider(httpEngine) { userKeyStore.getKey("GitHub Models") },
            CohereProvider(httpEngine) { userKeyStore.getKey("Cohere") },
            FireworksProvider(httpEngine) { userKeyStore.getKey("Fireworks AI") },
            TogetherProvider(httpEngine) { userKeyStore.getKey("Together AI") },
            UpstageProvider(httpEngine) { userKeyStore.getKey("Upstage") },
            Ai21Provider(httpEngine) { userKeyStore.getKey("AI21") },
            CloudflareProvider(httpEngine, accountId = userKeyStore.getKey("CloudflareAccountId") ?: "") { userKeyStore.getKey("Cloudflare") },
            OpenRouterProvider(httpEngine) { userKeyStore.getKey("OpenRouter") },
            HuggingFaceProvider(httpEngine) { userKeyStore.getKey("HuggingFace") },
            OllamaCloudProvider(httpEngine) { userKeyStore.getKey("Ollama Cloud") },
            OpenCodeZenProvider(httpEngine) { userKeyStore.getKey("OpenCode Zen") },
            AgnesAIProvider(httpEngine) { userKeyStore.getKey("Agnes AI") },
            RekaProvider(httpEngine) { userKeyStore.getKey("Reka") },
            GeminiProvider(httpEngine) { userKeyStore.getKey("Google (Gemini)") },
            VoyageProvider(httpEngine) { userKeyStore.getKey("Voyage AI") },
            OvhAiProvider(httpEngine) { null },
            KiloGatewayProvider(httpEngine) { null },
            LLM7Provider(httpEngine),
            PollinationsTextProvider(httpEngine),
            CustomLlmProvider(
                engine = httpEngine,
                baseUrlProvider = { userKeyStore.getKey("CustomApiBaseUrl") },
                modelNameProvider = { userKeyStore.getKey("CustomApiModelName") },
                apiKeyProvider = { userKeyStore.getKey("Custom API") }
            )
        )

        return providers.map { provider ->
            if (provider is OpenAICompatProvider) {
                val pName = provider.providerName
                provider.apply {
                    modelOverrideProvider = { userKeyStore.getProviderModel(pName) }
                }
            } else provider
        }
    }
}
