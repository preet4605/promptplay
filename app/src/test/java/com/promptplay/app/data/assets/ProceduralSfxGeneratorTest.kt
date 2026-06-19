package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProceduralSfxGeneratorTest {

    private val assetCache = mockk<AssetCache>()

    @Test
    fun `generateSingle creates deterministic WAV files`() = runTest {
        val capturedBytes = mutableListOf<ByteArray>()
        coEvery { assetCache.put(any(), capture(capturedBytes), any()) } returns "local/path.wav"

        val generator = ProceduralSfxGenerator(assetCache)

        val result1 = generator.generateSingle(SfxType.COIN, 123)
        assertTrue(result1.isSuccess)
        val asset1 = result1.getOrNull()!!
        assertEquals("local/path.wav", asset1.localPath)

        val result2 = generator.generateSingle(SfxType.COIN, 123)
        assertTrue(result2.isSuccess)

        // Since it's deterministic, the exact byte array output for the same seed should be identical
        assertEquals(capturedBytes[0].size, capturedBytes[1].size)
        assertTrue(capturedBytes[0].contentEquals(capturedBytes[1]))
    }

    @Test
    fun `generateSingle supports all types`() = runTest {
        coEvery { assetCache.put(any(), any(), any()) } returns "local/path.wav"
        val generator = ProceduralSfxGenerator(assetCache)

        SfxType.values().forEach { type ->
            val result = generator.generateSingle(type, 1)
            assertTrue(result.isSuccess)
            assertEquals(type.name, result.getOrNull()?.prompt)
        }
    }
}
