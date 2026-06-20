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
                HttpStatusCode.PaymentRequired -> Result.failure(PaymentRequiredException())
                HttpStatusCode.Forbidden -> Result.failure(ModelAccessForbiddenException())
                HttpStatusCode.NotFound -> Result.failure(ModelNotFoundException())
                HttpStatusCode.PayloadTooLarge -> Result.failure(PayloadTooLargeException())
                HttpStatusCode.TooManyRequests -> {
                    val retryAfterStr = response.headers[HttpHeaders.RetryAfter]
                    val retryAfterInt = retryAfterStr?.toIntOrNull()
                    Result.failure(RateLimitException(retryAfterSeconds = retryAfterInt))
                }
                HttpStatusCode.RequestTimeout,
                HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable, HttpStatusCode.BadGateway, HttpStatusCode.GatewayTimeout -> Result.failure(ServerErrorException())
                else -> Result.failure(UnknownLlmException("HTTP ${response.status.value}: ${response.status.description}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
