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

    @Test
    fun `chat returns success on 200 OK with array response`() = runTest {
        val mockResponse = """
            [
              {
                "generated_text": "Hello world!"
              }
            ]
        """.trimIndent()

        val mockEngine = MockEngine { request ->
            assertEquals("https://api-inference.huggingface.co/models/Qwen/Qwen2.5-Coder-32B-Instruct", request.url.toString())
            assertEquals("Bearer test-key", request.headers[HttpHeaders.Authorization])
            
            respond(
                content = mockResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Hello world!", result.getOrNull())
    }

    @Test
    fun `chat returns success on 200 OK with object response`() = runTest {
        val mockResponse = """
            {
              "generated_text": "Single object response"
            }
        """.trimIndent()

        val mockEngine = MockEngine { request ->
            respond(
                content = mockResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Single object response", result.getOrNull())
    }

    @Test
    fun `chat returns success on 200 OK with plain text fallback`() = runTest {
        val mockResponse = "Just some plain text"

        val mockEngine = MockEngine { request ->
            respond(
                content = mockResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/plain")
            )
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isSuccess)
        assertEquals("Just some plain text", result.getOrNull())
    }

    @Test
    fun `chat retries on 503 cold start and then succeeds`() = runTest {
        var requestCount = 0
        val mockEngine = MockEngine { request ->
            requestCount++
            if (requestCount == 1) {
                // First request gets 503 cold start
                respond(
                    content = """{"error":"Model is loading","estimated_time":0.5}""",
                    status = HttpStatusCode.ServiceUnavailable,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                // Second request succeeds
                respond(
                    content = """[{"generated_text": "I am awake now"}]""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Wake up")))

        assertTrue(result.isSuccess)
        assertEquals("I am awake now", result.getOrNull())
        assertEquals(2, requestCount)
    }

    @Test
    fun `chat returns ServerErrorException on 503 after max retries`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = """{"error":"Model is loading","estimated_time":0.1}""",
                status = HttpStatusCode.ServiceUnavailable,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ServerErrorException)
    }
    
    @Test
    fun `chat returns ServerErrorException on 503 without estimated_time`() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = """{"error":"Service is down"}""",
                status = HttpStatusCode.ServiceUnavailable,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }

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

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }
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

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "test-key" }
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

        val provider = HuggingFaceProvider(createHttpClient(mockEngine)) { "" }
        val result = provider.chat(listOf(ChatMessage("user", "Hi")))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
        assertEquals("API key is missing or empty", result.exceptionOrNull()?.message)
    }
}
