package com.promptplay.app.data.assets

import com.promptplay.app.data.llm.UserKeyStore
import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.SfxGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.readBytes
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class FreesoundSearchResponse(
    val results: List<FreesoundResult>
)

@Serializable
data class FreesoundResult(
    val id: Int,
    val name: String,
    val previews: Map<String, String>? = null
)

class FreesoundSfxGenerator(
    private val httpClient: HttpClient,
    private val assetCache: AssetCache,
    private val keyStore: UserKeyStore
) : SfxGenerator {

    override suspend fun generateSfx(prompt: String): Result<GeneratedAsset> {
        val apiKey = keyStore.getKey("FreesoundApiKey")
        if (apiKey.isNullOrBlank()) {
            return Result.failure(Exception("Freesound API key is missing."))
        }

        return try {
            val searchUrl = "https://freesound.org/apiv2/search/text/?query=${prompt}&token=${apiKey}&fields=id,name,previews"
            val searchResponse = httpClient.get(searchUrl)
            
            if (!searchResponse.status.isSuccess()) {
                return Result.failure(Exception("Freesound search failed with status ${searchResponse.status}"))
            }

            val searchData = searchResponse.body<FreesoundSearchResponse>()
            if (searchData.results.isEmpty()) {
                return Result.failure(Exception("No sounds found for prompt: $prompt"))
            }

            val bestMatch = searchData.results.firstOrNull { it.previews?.containsKey("preview-hq-mp3") == true }
                ?: searchData.results.firstOrNull { !it.previews.isNullOrEmpty() }
                ?: return Result.failure(Exception("No suitable previews found for prompt: $prompt"))

            val previewUrl = bestMatch.previews?.get("preview-hq-mp3")
                ?: bestMatch.previews?.values?.firstOrNull()
                ?: return Result.failure(Exception("Preview URL missing for sound ID: ${bestMatch.id}"))

            val downloadResponse = httpClient.get(previewUrl)
            if (!downloadResponse.status.isSuccess()) {
                return Result.failure(Exception("Failed to download audio from $previewUrl"))
            }

            val audioBytes = downloadResponse.readBytes()
            val fileName = "sfx_${UUID.randomUUID()}_${bestMatch.id}.mp3"
            val localPath = assetCache.put(fileName, audioBytes, "mp3")

            Result.success(
                GeneratedAsset(
                    id = fileName,
                    type = AssetType.AUDIO,
                    localPath = localPath,
                    prompt = prompt
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
