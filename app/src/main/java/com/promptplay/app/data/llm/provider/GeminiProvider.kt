package com.promptplay.app.data.llm.provider

import com.promptplay.app.data.llm.model.GeminiContent
import com.promptplay.app.data.llm.model.GeminiPart
import com.promptplay.app.data.llm.model.GeminiRequest
import com.promptplay.app.data.llm.model.GeminiResponse
import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnauthorizedException
import com.promptplay.app.domain.api.UnknownLlmException
import com.promptplay.app.domain.api.ModelNotFoundException
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

class GeminiProvider(
    engine: HttpClientEngine,
    private val apiKeyProvider: () -> String?
) : LlmProvider {

    private val httpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    private val defaultModels = listOf("gemini-3.5-flash", "gemini-3.1-flash-image", "gemini-2.5-flash", "gemini-3.1-flash-lite")

    override val config: ProviderConfig = ProviderConfig(
        name = "Google (Gemini)",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/models/",
        model = defaultModels.first(),
        fallbackModels = defaultModels
    )

    override suspend fun chat(messages: List<ChatMessage>): Result<String> {
        return try {
            val apiKey = apiKeyProvider()
            if (apiKey.isNullOrBlank()) {
                return Result.failure(UnauthorizedException("API key is missing or empty"))
            }

            // Map messages
            var systemInstruction: GeminiContent? = null
            val contents = mutableListOf<GeminiContent>()

            messages.forEach { msg ->
                when (msg.role.lowercase()) {
                    "system" -> {
                        systemInstruction = GeminiContent(
                            role = "system",
                            parts = listOf(GeminiPart(msg.content))
                        )
                    }
                    "user" -> {
                        contents.add(
                            GeminiContent(
                                role = "user",
                                parts = listOf(GeminiPart(msg.content))
                            )
                        )
                    }
                    "assistant" -> {
                        contents.add(
                            GeminiContent(
                                role = "model",
                                parts = listOf(GeminiPart(msg.content))
                            )
                        )
                    }
                    else -> {
                        contents.add(
                            GeminiContent(
                                role = "user",
                                parts = listOf(GeminiPart(msg.content))
                            )
                        )
                    }
                }
            }

            val request = GeminiRequest(
                contents = contents,
                systemInstruction = systemInstruction
            )

            var lastResult: Result<String>? = null

            for (currentModel in defaultModels) {
                val url = "${config.baseUrl}${currentModel}:generateContent?key=$apiKey"

                val response = httpClient.post(url) {
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }

                when (response.status) {
                    HttpStatusCode.OK -> {
                        val geminiResponse = response.body<GeminiResponse>()
                        val content = geminiResponse.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                        if (content != null) {
                            return Result.success(content)
                        } else {
                            lastResult = Result.failure(UnknownLlmException("Empty response from Gemini on model $currentModel"))
                        }
                    }
                    HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized -> return Result.failure(UnauthorizedException())
                    HttpStatusCode.TooManyRequests -> {
                        lastResult = Result.failure(RateLimitException())
                        continue
                    }
                    HttpStatusCode.NotFound -> {
                        lastResult = Result.failure(ModelNotFoundException())
                        continue
                    }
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
