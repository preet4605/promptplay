package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant
import com.promptplay.app.data.llm.UserKeyStore
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.header
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

class HuggingFaceImageGenerator(
    private val httpClient: HttpClient,
    private val assetCache: AssetCache,
    private val keyStore: UserKeyStore,
    private val fallbackGenerator: ImageGenerator
) : ImageGenerator {

    private val previewModel = "ByteDance/SDXL-Lightning"
    private val highQualityModel = "black-forest-labs/FLUX.1-schnell"

    override suspend fun generate(variants: List<Variant>, quality: com.promptplay.app.domain.api.ImageQuality): Result<List<GeneratedAsset>> = coroutineScope {
        try {
            val deferredAssets = variants.map { variant ->
                async {
                    val result = generateSingle(variant.prompt, variant.seed, quality)
                    result.getOrThrow()
                }
            }
            Result.success(deferredAssets.awaitAll())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateSingle(prompt: String, seed: Int, quality: com.promptplay.app.domain.api.ImageQuality, id: String?): Result<GeneratedAsset> {
        val token = keyStore.getKey("HuggingFace")
        if (token.isNullOrBlank()) {
            return fallbackGenerator.generateSingle(prompt, seed, quality, id)
        }

        val model = if (quality == com.promptplay.app.domain.api.ImageQuality.PREVIEW) previewModel else highQualityModel
        val url = "https://api-inference.huggingface.co/models/$model"
        val payload = buildJsonObject {
            put("inputs", prompt)
        }

        var attempt = 0
        val maxAttempts = 3

        while (attempt < maxAttempts) {
            try {
                val response = httpClient.post(url) {
                    header("Authorization", "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(payload.toString())
                }

                when (response.status) {
                    HttpStatusCode.OK -> {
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
                        return Result.success(asset)
                    }
                    HttpStatusCode.ServiceUnavailable -> {
                        // Cold start, wait and retry
                        attempt++
                        if (attempt >= maxAttempts) break
                        delay(2000L * attempt)
                    }
                    else -> {
                        // Other error, break and fallback
                        break
                    }
                }
            } catch (e: Exception) {
                // Network error, break and fallback
                break
            }
        }

        // Fallback
        return fallbackGenerator.generateSingle(prompt, seed, quality)
    }
}
