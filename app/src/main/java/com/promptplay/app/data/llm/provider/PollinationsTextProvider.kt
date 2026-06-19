package com.promptplay.app.data.llm.provider

import com.promptplay.app.data.llm.model.ChatRequest
import com.promptplay.app.data.llm.model.ChatResponse
import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnknownLlmException
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

class PollinationsTextProvider(
    private val httpClient: HttpClient
) : LlmProvider {

    override val config: ProviderConfig = ProviderConfig(
        name = "Pollinations Text",
        baseUrl = "https://text.pollinations.ai/openai/v1/chat/completions",
        model = "openai",
        needsKey = false
    )

    override suspend fun chat(messages: List<ChatMessage>): Result<String> {
        return try {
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
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val chatResponse = response.body<ChatResponse>()
                    val content = chatResponse.choices.firstOrNull()?.message?.content
                        ?: return Result.failure(UnknownLlmException("Empty response from Pollinations"))
                    Result.success(content)
                }
                HttpStatusCode.TooManyRequests -> Result.failure(RateLimitException())
                HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable -> Result.failure(ServerErrorException())
                else -> Result.failure(UnknownLlmException("HTTP ${response.status.value}: ${response.status.description}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
