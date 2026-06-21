package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import java.net.URLEncoder
import java.util.UUID

class PollinationsImageGenerator(
    private val httpClient: HttpClient,
    private val assetCache: AssetCache
) : ImageGenerator {

    override suspend fun generate(variants: List<Variant>, quality: com.promptplay.app.domain.api.ImageQuality): Result<List<GeneratedAsset>> {
        return try {
            val results: List<GeneratedAsset?> = kotlinx.coroutines.supervisorScope {
                variants.map { variant ->
                    async {
                        try {
                            val result = generateSingle(variant.prompt, variant.seed, quality)
                            result.getOrNull()
                        } catch (e: Exception) {
                            println("PollinationsImageGenerator: failed to generate asset for prompt '${variant.prompt}': ${e.message}")
                            null
                        }
                    }
                }.awaitAll()
            }
            Result.success(results.filterNotNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateSingle(prompt: String, seed: Int, quality: com.promptplay.app.domain.api.ImageQuality, id: String?): Result<GeneratedAsset> {
        return try {
            val encodedPrompt = URLEncoder.encode(prompt, "UTF-8")
            val isPreview = quality == com.promptplay.app.domain.api.ImageQuality.PREVIEW
            val model = if (isPreview) "turbo" else "flux"
            val width = if (isPreview) 256 else 512
            val height = if (isPreview) 256 else 512
            val url = "https://image.pollinations.ai/prompt/$encodedPrompt?width=$width&height=$height&seed=$seed&nologo=true&model=$model"
            
            val response = httpClient.get(url)
            
            if (response.status == HttpStatusCode.OK) {
                val bytes = response.readRawBytes()
                val key = id ?: "img_${UUID.randomUUID()}"
                val path = assetCache.put(key, bytes, "png")
                
                val asset = GeneratedAsset(
                    id = key,
                    type = AssetType.IMAGE,
                    localPath = path,
                    sourceUrl = url,
                    prompt = prompt
                )
                Result.success(asset)
            } else {
                Result.failure(Exception("Failed to download image: ${response.status.value}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
