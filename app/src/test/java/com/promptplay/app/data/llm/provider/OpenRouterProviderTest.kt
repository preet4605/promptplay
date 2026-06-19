package com.promptplay.app.data.llm.provider

import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnauthorizedException
import com.promptplay.app.domain.model.ChatMessage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRouterProviderTest {

    private fun createHttpClient(engine: MockEngine): HttpClient {
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }
    }

    @Test
    fun `chat returns success on 200 OK and includes required headers`() = runTest {
        val mockResponse = """
            {
                "id": "chatcmpl-123",
                "object": "chat.completion",
                "created": 1677652288,
                "model": "meta-llama/llama-3.3-70b-instruct:free",
                "choices": [{
                    "index": 0,
                    "message": {
                        "role": "assistant",
                        "content": "Hello from OpenRouter!"
                    },
                    "finish_reason": "stop"
                }],
                "usage": {
                    "prompt_tokens": 9,
                    "completion_tokens": 12,
                    "total_tokens": 21
                }
            }
        """.trimIndent()

        val mockEngine = MockEngine { request ->
            assertEquals("https://openrouter.ai/api/v1/chat/completions", request.url.toString())
            assertEquals("Bearer test-key", request.headers[HttpHeaders.Authorization])
            assertEquals("https://promptplay.app", request.headers["HTTP-Referer"])
            assertEquals("PromptPlay", request.headers["X-Title"])
            
            respond(
                content = mockResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = OpenRouterProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Hello from OpenRouter!", result.getOrNull())
    }

    @Test
    fun `chat returns UnauthorizedException on 401`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = "{}",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = OpenRouterProvider(createHttpClient(mockEngine)) { "test-key" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
    }

    @Test
    fun `chat returns RateLimitException on 429`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = "{}",
                status = HttpStatusCode.TooManyRequests,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = OpenRouterProvider(createHttpClient(mockEngine)) { "test-key" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RateLimitException)
    }

    @Test
    fun `chat returns ServerErrorException on 500`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = "{}",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = OpenRouterProvider(createHttpClient(mockEngine)) { "test-key" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ServerErrorException)
    }
    
    @Test
    fun `chat returns UnauthorizedException when API key is missing`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = "{}",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = OpenRouterProvider(createHttpClient(mockEngine)) { "" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
        assertEquals("API key is missing or empty", result.exceptionOrNull()?.message)
    }
}
