package com.promptplay.app.data.llm.provider

import com.promptplay.app.data.llm.model.ChatRequest
import com.promptplay.app.data.llm.model.ChatResponse
import com.promptplay.app.domain.api.*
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
    val providerName: String,
    private val providerBaseUrl: String,
    private val defaultModels: List<String>,
    private val requiresKey: Boolean,
    private val extraHeaders: Map<String, String> = emptyMap(),
    private val apiKeyProvider: () -> String? = { null }
) : LlmProvider {

    var modelOverrideProvider: () -> String? = { null }

    private val httpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    override val config: ProviderConfig
        get() = ProviderConfig(
            name = providerName,
            baseUrl = providerBaseUrl,
            model = modelOverrideProvider()?.takeIf { it.isNotBlank() } ?: defaultModels.firstOrNull() ?: "",
            fallbackModels = defaultModels,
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

            val override = modelOverrideProvider()?.takeIf { it.isNotBlank() }
            val modelsToTry = if (override != null) listOf(override) else defaultModels
            var lastResult: Result<String>? = null

            for (currentModel in modelsToTry) {
                val request = ChatRequest(
                    model = currentModel,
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
                        if (content != null) {
                            return Result.success(content)
                        } else {
                            lastResult = Result.failure(UnknownLlmException("Empty response from $providerName on model $currentModel"))
                        }
                    }
                    HttpStatusCode.Unauthorized -> return Result.failure(UnauthorizedException())
                    HttpStatusCode.PaymentRequired -> return Result.failure(PaymentRequiredException())
                    HttpStatusCode.Forbidden -> return Result.failure(ModelAccessForbiddenException())
                    HttpStatusCode.NotFound -> {
                        lastResult = Result.failure(ModelNotFoundException())
                        continue
                    }
                    HttpStatusCode.PayloadTooLarge -> return Result.failure(PayloadTooLargeException())
                    HttpStatusCode.TooManyRequests -> {
                        val retryAfterStr = response.headers[HttpHeaders.RetryAfter]
                        val retryAfterInt = retryAfterStr?.toIntOrNull()
                        lastResult = Result.failure(RateLimitException(retryAfterSeconds = retryAfterInt))
                        continue
                    }
                    HttpStatusCode.RequestTimeout,
                    HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadGateway, HttpStatusCode.GatewayTimeout -> {
                        lastResult = Result.failure(ServerErrorException())
                        continue
                    }
                    else -> {
                        lastResult = Result.failure(UnknownLlmException("HTTP ${response.status.value}: ${response.status.description}"))
                        continue
                    }
                }
            }
            return lastResult ?: Result.failure(UnknownLlmException("No models available to try"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
