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
            val deferredAssets = variants.map { variant ->
                async {
                    // Check cache for deduplication
                    val cachedPath = assetCache.get(variant.id)
                    val resultAsset = if (cachedPath != null) {
                        GeneratedAsset(
                            id = variant.id,
                            type = AssetType.IMAGE,
                            localPath = cachedPath,
                            prompt = variant.prompt
                        )
                    } else {
                        // Not cached, generate it
                        val result = imageGenerator.generateSingle(variant.prompt, variant.seed)
                        result.getOrElse { 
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
}
