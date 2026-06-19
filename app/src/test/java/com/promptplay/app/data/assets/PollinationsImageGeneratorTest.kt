package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.model.Variant
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PollinationsImageGeneratorTest {

    private val assetCache = mockk<AssetCache>()

    @Test
    fun `generateSingle returns cached path on success`() = runTest {
        coEvery { assetCache.put(any(), any(), any()) } returns "local/path.png"

        val mockEngine = MockEngine { request ->
            respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK)
        }
        val httpClient = HttpClient(mockEngine)
        val generator = PollinationsImageGenerator(httpClient, assetCache)

        val result = generator.generateSingle("cat", 123)

        assertTrue(result.isSuccess)
        val asset = result.getOrNull()!!
        assertEquals("local/path.png", asset.localPath)
        assertTrue(asset.sourceUrl?.contains("cat") == true)
    }

    @Test
    fun `generateSingle returns failure on error`() = runTest {
        val mockEngine = MockEngine { request ->
            respondError(HttpStatusCode.InternalServerError)
        }
        val httpClient = HttpClient(mockEngine)
        val generator = PollinationsImageGenerator(httpClient, assetCache)

        val result = generator.generateSingle("cat", 123)

        assertTrue(result.isFailure)
    }

    @Test
    fun `generate downloads multiple variants in parallel`() = runTest {
        coEvery { assetCache.put(any(), any(), any()) } returns "local/path.png"

        var callCount = 0
        val mockEngine = MockEngine { request ->
            callCount++
            respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK)
        }
        val httpClient = HttpClient(mockEngine)
        val generator = PollinationsImageGenerator(httpClient, assetCache)

        val variants = listOf(
            Variant(id = "1", name = "A", prompt = "dog", seed = 1),
            Variant(id = "2", name = "B", prompt = "cat", seed = 2)
        )

        val result = generator.generate(variants)

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull()?.size)
        assertEquals(2, callCount)
    }
}
