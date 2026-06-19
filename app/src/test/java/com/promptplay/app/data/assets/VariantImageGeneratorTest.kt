package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VariantImageGeneratorTest {

    private val imageGenerator = mockk<ImageGenerator>()
    private val assetCache = mockk<AssetCache>()

    @Test
    fun `generateParallel uses cache on hit`() = runTest {
        val variants = listOf(Variant("1", "A", "prompt", 123))
        
        coEvery { assetCache.get("1") } returns "local/cached.png"
        
        val generator = VariantImageGenerator(imageGenerator, assetCache)
        
        val progresses = mutableListOf<AssetGenerationProgress>()
        val result = generator.generateParallel(variants) { p -> progresses.add(p) }
        
        assertTrue(result.isSuccess)
        assertEquals("local/cached.png", result.getOrNull()?.first()?.localPath)
        assertTrue(progresses.any { it.progress == 1f })
    }

    @Test
    fun `generateParallel falls back on failure`() = runTest {
        val variants = listOf(Variant("1", "A", "prompt", 123))
        
        coEvery { assetCache.get("1") } returns null
        coEvery { imageGenerator.generateSingle(any(), any()) } returns Result.failure(Exception("Network error"))
        
        val generator = VariantImageGenerator(imageGenerator, assetCache)
        
        val result = generator.generateParallel(variants)
        
        assertTrue(result.isSuccess)
        val asset = result.getOrNull()?.first()!!
        assertEquals("file:///android_asset/fallback.png", asset.localPath)
    }

    @Test
    fun `generateParallel processes multiple variants in parallel and emits progress`() = runTest {
        val variants = listOf(
            Variant("1", "A", "prompt A", 1),
            Variant("2", "B", "prompt B", 2),
            Variant("3", "C", "prompt C", 3),
            Variant("4", "D", "prompt D", 4)
        )
        
        coEvery { assetCache.get(any()) } returns null
        coEvery { imageGenerator.generateSingle(any(), any()) } answers {
            Result.success(GeneratedAsset(id = "x", type = AssetType.IMAGE, localPath = "local/${firstArg<String>()}.png"))
        }
        
        val generator = VariantImageGenerator(imageGenerator, assetCache)
        
        val progresses = mutableListOf<AssetGenerationProgress>()
        val result = generator.generateParallel(variants) { p -> progresses.add(p) }
        
        assertTrue(result.isSuccess)
        assertEquals(4, result.getOrNull()?.size)
        assertTrue(progresses.size >= 4)
        assertEquals(1f, progresses.last().progress)
    }
}
