package com.promptplay.app.data.llm.provider

import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnauthorizedException
import com.promptplay.app.domain.model.ChatMessage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiProviderTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun createMockClient(
        responseContent: String,
        status: HttpStatusCode = HttpStatusCode.OK
    ): HttpClient {
        val mockEngine = MockEngine { request ->
            // ensure URL has the key
            assertTrue(request.url.toString().contains("key=test_api_key"))
            assertTrue(request.url.toString().contains("gemini-2.5-flash:generateContent"))

            respond(
                content = responseContent,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        return HttpClient(mockEngine) {
            install(ContentNegotiation) {
                json(json)
            }
        }
    }

    @Test
    fun `test successful chat response`() = runBlocking {
        val jsonResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "role": "model",
                    "parts": [
                      {
                        "text": "Hello, how can I help you?"
                      }
                    ]
                  },
                  "finishReason": "STOP"
                }
              ]
            }
        """.trimIndent()

        val httpClient = createMockClient(jsonResponse)
        val provider = GeminiProvider(httpClient) { "test_api_key" }

        val messages = listOf(
            ChatMessage("system", "You are a helpful assistant."),
            ChatMessage("user", "Hi")
        )

        val result = provider.chat(messages)
        assertTrue(result.isSuccess)
        assertEquals("Hello, how can I help you?", result.getOrNull())
    }

    @Test
    fun `test empty response returns failure`() = runBlocking {
        val jsonResponse = """
            {
              "candidates": []
            }
        """.trimIndent()

        val httpClient = createMockClient(jsonResponse)
        val provider = GeminiProvider(httpClient) { "test_api_key" }

        val messages = listOf(ChatMessage("user", "Hi"))

        val result = provider.chat(messages)
        assertTrue(result.isFailure)
    }

    @Test
    fun `test missing API key returns unauthorized`() = runBlocking {
        val httpClient = createMockClient("")
        val provider = GeminiProvider(httpClient) { "" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
    }

    @Test
    fun `test 401 returns unauthorized exception`() = runBlocking {
        val httpClient = createMockClient("{}", HttpStatusCode.Unauthorized)
        val provider = GeminiProvider(httpClient) { "test_api_key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
    }

    @Test
    fun `test 429 returns rate limit exception`() = runBlocking {
        val httpClient = createMockClient("{}", HttpStatusCode.TooManyRequests)
        val provider = GeminiProvider(httpClient) { "test_api_key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RateLimitException)
    }

    @Test
    fun `test 500 returns server error exception`() = runBlocking {
        val httpClient = createMockClient("{}", HttpStatusCode.InternalServerError)
        val provider = GeminiProvider(httpClient) { "test_api_key" }

        val result = provider.chat(listOf(ChatMessage("user", "Hi")))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ServerErrorException)
    }
}
