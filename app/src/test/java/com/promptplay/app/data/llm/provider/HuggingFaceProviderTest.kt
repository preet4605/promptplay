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

class HuggingFaceProviderTest {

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

    // Helper to build a standard OpenAI ChatResponse JSON string
    private fun chatResponseJson(content: String, model: String = "test-model"): String = """
        {
          "id": "test",
          "object": "chat.completion",
          "created": 1234567890,
          "model": "$model",
          "choices": [
            {
              "index": 0,
              "message": {
                "role": "assistant",
                "content": "$content"
              },
              "finish_reason": "stop"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `chat returns success on 200 OK with standard ChatResponse`() = runTest {
        val expectedUrl =
            "https://api-inference.huggingface.co/models/mistralai/Mixtral-8x7B-Instruct-v0.1/v1/chat/completions"

        val mockEngine = MockEngine { request ->
            assertEquals(expectedUrl, request.url.toString())
            assertEquals("Bearer test-key", request.headers[HttpHeaders.Authorization])

            respond(
                content = chatResponseJson("Hello world!"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Hello world!", result.getOrNull())
    }

    @Test
    fun `chat returns success with assistant message content`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = chatResponseJson("Single object response"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Single object response", result.getOrNull())
    }

    @Test
    fun `chat returns success with multi-word content`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = chatResponseJson("I am awake now"),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Wake up")))

        assertTrue(result.isSuccess)
        assertEquals("I am awake now", result.getOrNull())
    }

    @Test
    fun `chat returns ServerErrorException on 503`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = """{"error": "Service is unavailable"}""",
                status = HttpStatusCode.ServiceUnavailable,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ServerErrorException)
    }

    @Test
    fun `chat returns ServerErrorException on 500`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = """{"error": "Internal server error"}""",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ServerErrorException)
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

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }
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

        val provider = HuggingFaceProvider(mockEngine) { "test-key" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RateLimitException)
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

        val provider = HuggingFaceProvider(mockEngine) { "" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
        assertEquals("API key is missing or empty", result.exceptionOrNull()?.message)
    }
}
