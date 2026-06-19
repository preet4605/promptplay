import os

pkg_provider = "com.promptplay.app.data.llm.provider"
dir_provider = "/data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/data/llm/provider"
os.makedirs(dir_provider, exist_ok=True)

openai_compat = """package com.promptplay.app.data.llm.provider

import com.promptplay.app.data.llm.model.ChatRequest
import com.promptplay.app.data.llm.model.ChatResponse
import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnauthorizedException
import com.promptplay.app.domain.api.UnknownLlmException
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

open class OpenAICompatProvider(
    engine: HttpClientEngine,
    private val providerName: String,
    private val providerBaseUrl: String,
    private val defaultModel: String,
    private val requiresKey: Boolean,
    private val extraHeaders: Map<String, String> = emptyMap(),
    private val apiKeyProvider: () -> String? = { null }
) : LlmProvider {

    private val httpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    override val config: ProviderConfig = ProviderConfig(
        name = providerName,
        baseUrl = providerBaseUrl,
        model = defaultModel,
        needsKey = requiresKey
    )

    override suspend fun chat(messages: List<ChatMessage>): Result<String> {
        return try {
            val apiKey = apiKeyProvider()
            if (requiresKey && apiKey.isNullOrBlank()) {
                return Result.failure(UnauthorizedException("API key is missing or empty"))
            }

            val dataMessages = messages.map {
                com.promptplay.app.data.llm.model.ChatMessage(
                    role = it.role,
                    content = it.content
                )
            }

            val request = ChatRequest(
                model = config.model,
                messages = dataMessages
            )

            val response = httpClient.post(config.baseUrl) {
                contentType(ContentType.Application.Json)
                if (requiresKey && !apiKey.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $apiKey")
                }
                extraHeaders.forEach { (key, value) ->
                    header(key, value)
                }
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val chatResponse = response.body<ChatResponse>()
                    val content = chatResponse.choices.firstOrNull()?.message?.content
                        ?: return Result.failure(UnknownLlmException("Empty response from $providerName"))
                    Result.success(content)
                }
                HttpStatusCode.Unauthorized -> Result.failure(UnauthorizedException())
                HttpStatusCode.TooManyRequests -> Result.failure(RateLimitException())
                HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadGateway, HttpStatusCode.GatewayTimeout -> Result.failure(ServerErrorException())
                else -> Result.failure(UnknownLlmException("HTTP ${response.status.value}: ${response.status.description}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
"""

with open(os.path.join(dir_provider, "OpenAICompatProvider.kt"), "w") as f:
    f.write(openai_compat)

providers = [
    ("CerebrasProvider", "Cerebras", "https://api.cerebras.ai/v1/chat/completions", "llama3.1-70b", "true"),
    ("NvidiaNimProvider", "NVIDIA NIM", "https://integrate.api.nvidia.com/v1/chat/completions", "meta/llama-3.1-70b-instruct", "true"),
    ("MistralProvider", "Mistral", "https://api.mistral.ai/v1/chat/completions", "mistral-large-latest", "true"),
    ("GitHubModelsProvider", "GitHub Models", "https://models.github.ai/inference/chat/completions", "gpt-4o", "true"),
    ("CohereProvider", "Cohere", "https://api.cohere.com/compatibility/v1/chat/completions", "command-r-plus", "true"),
    ("CloudflareProvider", "Cloudflare", "https://api.cloudflare.com/client/v4/accounts/{id}/ai/v1/chat/completions", "@cf/meta/llama-3-8b-instruct", "true"),
    ("OllamaCloudProvider", "Ollama Cloud", "https://ollama.com/v1/chat/completions", "llama3", "true"),
    ("OpenCodeZenProvider", "OpenCode Zen", "https://opencode.ai/zen/v1/chat/completions", "DeepSeek-V4", "true"),
    ("AgnesAIProvider", "Agnes AI", "https://apihub.agnes-ai.com/v1/chat/completions", "agnes-large", "true"),
    ("RekaProvider", "Reka", "https://api.reka.ai/v1/chat/completions", "reka-flash-3", "true"),
    ("KiloGatewayProvider", "Kilo Gateway", "https://api.kilo.ai/api/gateway/v1/chat/completions", "gpt-3.5-turbo:free", "false"),
    ("OvhAiProvider", "OVH AI", "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions", "gpt-oss", "false"),
]

for class_name, name, url, model, needs_key in providers:
    content = f"""package {pkg_provider}

import io.ktor.client.engine.HttpClientEngine

class {class_name}(
    engine: HttpClientEngine,
    apiKeyProvider: () -> String? = {{ null }}
) : OpenAICompatProvider(
    engine = engine,
    providerName = "{name}",
    providerBaseUrl = "{url}",
    defaultModel = "{model}",
    requiresKey = {needs_key},
    apiKeyProvider = apiKeyProvider
)
"""
    with open(os.path.join(dir_provider, f"{class_name}.kt"), "w") as f:
        f.write(content)

