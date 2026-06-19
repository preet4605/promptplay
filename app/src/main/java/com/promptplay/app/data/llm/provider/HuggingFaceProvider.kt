package com.promptplay.app.data.llm.provider

import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.api.UnauthorizedException
import com.promptplay.app.domain.api.UnknownLlmException
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class HFRequest(
    val inputs: String,
    val parameters: HFParameters? = null
)

@Serializable
data class HFParameters(
    val return_full_text: Boolean? = false,
    val max_new_tokens: Int? = 1024
)

@Serializable
data class HFResponseItem(
    val generated_text: String
)

@Serializable
data class HFError(
    val error: String? = null,
    val estimated_time: Double? = null
)

class HuggingFaceProvider(
    private val httpClient: HttpClient,
    private val apiKeyProvider: () -> String?
) : LlmProvider {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override val config: ProviderConfig = ProviderConfig(
        name = "Hugging Face",
        baseUrl = "https://api-inference.huggingface.co/models",
        model = "Qwen/Qwen2.5-Coder-32B-Instruct"
    )

    override suspend fun chat(messages: List<ChatMessage>): Result<String> {
        return try {
            val apiKey = apiKeyProvider()
            if (apiKey.isNullOrBlank()) {
                return Result.failure(UnauthorizedException("API key is missing or empty"))
            }

            val prompt = buildString {
                for (msg in messages) {
                    append("<|im_start|>${msg.role}\n${msg.content}<|im_end|>\n")
                }
                append("<|im_start|>assistant\n")
            }

            val request = HFRequest(
                inputs = prompt,
                parameters = HFParameters(
                    return_full_text = false,
                    max_new_tokens = 1024
                )
            )

            val url = "${config.baseUrl}/${config.model}"
            var retryCount = 0
            val maxRetries = 5 // retry multiple times if needed for cold start
            
            while (retryCount <= maxRetries) {
                val response = httpClient.post(url) {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.Authorization, "Bearer $apiKey")
                    setBody(request)
                }

                when (response.status) {
                    HttpStatusCode.OK -> {
                        val bodyText = response.bodyAsText()
                        
                        // Try List<HFResponseItem>
                        try {
                            val list = json.decodeFromString<List<HFResponseItem>>(bodyText)
                            val text = list.firstOrNull()?.generated_text
                            if (text != null) return Result.success(text.trim())
                        } catch (e: Exception) { /* ignore */ }
                        
                        // Try single HFResponseItem
                        try {
                            val item = json.decodeFromString<HFResponseItem>(bodyText)
                            return Result.success(item.generated_text.trim())
                        } catch (e: Exception) { /* ignore */ }

                        // Fallback to plain text output
                        return Result.success(bodyText.trim())
                    }
                    HttpStatusCode.ServiceUnavailable -> {
                        val errorBody = response.bodyAsText()
                        val hfError = try {
                            json.decodeFromString<HFError>(errorBody)
                        } catch (e: Exception) { null }

                        if (hfError?.estimated_time != null && retryCount < maxRetries) {
                            delay((hfError.estimated_time * 1000).toLong())
                            retryCount++
                            continue
                        } else {
                            return Result.failure(ServerErrorException())
                        }
                    }
                    HttpStatusCode.Unauthorized -> return Result.failure(UnauthorizedException())
                    HttpStatusCode.TooManyRequests -> return Result.failure(RateLimitException())
                    else -> return Result.failure(UnknownLlmException("HTTP ${response.status.value}: ${response.status.description}"))
                }
            }
            Result.failure(ServerErrorException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
