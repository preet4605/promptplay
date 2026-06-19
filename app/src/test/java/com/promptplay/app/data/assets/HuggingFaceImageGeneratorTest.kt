package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.data.llm.UserKeyStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HuggingFaceImageGeneratorTest {

    private val assetCache = mockk<AssetCache>()
    private val keyStore = mockk<UserKeyStore>()
    private val fallbackGenerator = mockk<ImageGenerator>()

    @Test
    fun `generateSingle uses fallback if token is missing`() = runTest {
        every { keyStore.getKey("Hugging Face") } returns null
        val fallbackAsset = GeneratedAsset(id = "fb1", type = AssetType.IMAGE, localPath = "fallback.png")
        coEvery { fallbackGenerator.generateSingle("cat", 123) } returns Result.success(fallbackAsset)

        val httpClient = HttpClient(MockEngine { respondError(HttpStatusCode.InternalServerError) })
        val generator = HuggingFaceImageGenerator(httpClient, assetCache, keyStore, fallbackGenerator)

        val result = generator.generateSingle("cat", 123)

        assertTrue(result.isSuccess)
        assertEquals("fallback.png", result.getOrNull()?.localPath)
    }

    @Test
    fun `generateSingle returns asset on success`() = runTest {
        every { keyStore.getKey("Hugging Face") } returns "fake_token"
        coEvery { assetCache.put(any(), any(), any()) } returns "local/hf.png"

        val mockEngine = MockEngine { request ->
            respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK)
        }
        val httpClient = HttpClient(mockEngine)
        val generator = HuggingFaceImageGenerator(httpClient, assetCache, keyStore, fallbackGenerator)

        val result = generator.generateSingle("cat", 123)

        assertTrue(result.isSuccess)
        assertEquals("local/hf.png", result.getOrNull()?.localPath)
    }

    @Test
    fun `generateSingle uses fallback after 503 retries exhausted`() = runTest {
        every { keyStore.getKey("Hugging Face") } returns "fake_token"
        val fallbackAsset = GeneratedAsset(id = "fb1", type = AssetType.IMAGE, localPath = "fallback.png")
        coEvery { fallbackGenerator.generateSingle("cat", 123) } returns Result.success(fallbackAsset)

        var callCount = 0
        val mockEngine = MockEngine { request ->
            callCount++
            respondError(HttpStatusCode.ServiceUnavailable)
        }
        val httpClient = HttpClient(mockEngine)
        val generator = HuggingFaceImageGenerator(httpClient, assetCache, keyStore, fallbackGenerator)

        val result = generator.generateSingle("cat", 123)

        assertTrue(result.isSuccess)
        assertEquals("fallback.png", result.getOrNull()?.localPath)
        assertEquals(3, callCount)
    }
}
