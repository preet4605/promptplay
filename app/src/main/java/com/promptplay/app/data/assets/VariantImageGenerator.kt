package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class VariantImageGenerator(
    private val imageGenerator: ImageGenerator,
    private val assetCache: AssetCache
) {
    suspend fun generateParallel(
        variants: List<Variant>,
        quality: com.promptplay.app.domain.api.ImageQuality = com.promptplay.app.domain.api.ImageQuality.PREVIEW,
        onProgress: suspend (AssetGenerationProgress) -> Unit = {}
    ): Result<List<GeneratedAsset>> = coroutineScope {
        if (variants.isEmpty()) {
            onProgress(AssetGenerationProgress(1f, "Complete"))
            return@coroutineScope Result.success(emptyList())
        }

        onProgress(AssetGenerationProgress(0f, "Starting parallel generation..."))

        val total = variants.size
        var completed = 0
        val progressMutex = Mutex()

        try {
            val deferredAssets = variants.mapIndexed { index, variant ->
                async {
                    if (index > 0) kotlinx.coroutines.delay(index * 1500L) // Stagger by 1.5s
                    // Check cache for deduplication
                    val cachedPath = assetCache.get(variant.id)
                    val resultAsset = if (cachedPath != null) {
                        GeneratedAsset(
                            id = variant.id,
                            type = AssetType.IMAGE,
                            localPath = if (cachedPath.startsWith("file://")) cachedPath else "file://$cachedPath",
                            prompt = variant.prompt
                        )
                    } else {
                        // Not cached, generate it
                        val result = imageGenerator.generateSingle(variant.prompt, variant.seed, quality, variant.id)
                        val generated = result.getOrNull()
                        if (generated != null) {
                            generated.copy(localPath = if (generated.localPath.startsWith("file://")) generated.localPath else "file://${generated.localPath}")
                        } else {
                            // Procedural fallback if it fails
                            GeneratedAsset(
                                id = variant.id,
                                type = AssetType.IMAGE,
                                localPath = "file:///android_asset/fallback.png",
                                prompt = variant.prompt
                            )
                        }
                    }

                    progressMutex.withLock {
                        completed++
                        val progress = completed.toFloat() / total.toFloat()
                        onProgress(AssetGenerationProgress(progress, "Generated variant ${variant.id}"))
                    }

                    resultAsset
                }
            }

            val assets = deferredAssets.awaitAll()
            onProgress(AssetGenerationProgress(1f, "Complete"))
            Result.success(assets)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateHighQuality(variant: Variant): Result<GeneratedAsset> {
        return try {
            val result = imageGenerator.generateSingle(variant.prompt, variant.seed, com.promptplay.app.domain.api.ImageQuality.HIGH, variant.id)
            val generated = result.getOrNull()
            if (generated != null) {
                Result.success(generated.copy(localPath = if (generated.localPath.startsWith("file://")) generated.localPath else "file://${generated.localPath}"))
            } else {
                Result.failure(Exception("Failed to generate high quality asset"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
