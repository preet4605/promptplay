package com.promptplay.app.di

import android.content.Context
import com.promptplay.app.data.assets.AssetCacheImpl
import com.promptplay.app.data.assets.VariantImageGenerator
import com.promptplay.app.data.assets.TemplateRepository
import com.promptplay.app.data.assets.PollinationsImageGenerator
import com.promptplay.app.data.assets.HuggingFaceImageGenerator
import com.promptplay.app.data.assets3d.HuggingFace3DGenerator
import com.promptplay.app.data.assets3d.Model3DCache
import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.data.llm.UserKeyStore
import com.promptplay.app.data.llm.provider.GeminiProvider
import com.promptplay.app.data.llm.provider.GroqProvider
import com.promptplay.app.data.llm.provider.HuggingFaceProvider
import com.promptplay.app.data.llm.provider.OpenRouterProvider
import com.promptplay.app.data.project.ProjectRepositoryImpl
import com.promptplay.app.domain.planner.GamePlanner
import com.promptplay.app.domain.session.GameDesignSessionManager
import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.api.ImageGenerator
import com.promptplay.app.domain.repository.ProjectRepository
import com.promptplay.app.util.NetworkMonitor
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.File
import com.promptplay.app.data.llm.provider.*
import com.promptplay.app.data.llm.routing.RoutingStrategy

class AppContainer(private val context: Context) {
    val httpEngine = OkHttp.create()
    val httpClient = HttpClient(httpEngine) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    val networkMonitor = NetworkMonitor(context)
    val userKeyStore = UserKeyStore(context)
    
    val providerManager = ProviderManager(
        providers = listOf(
            GroqProvider(httpEngine) { userKeyStore.getKey("Groq") },
            CerebrasProvider(httpEngine) { userKeyStore.getKey("Cerebras") },
            NvidiaNimProvider(httpEngine) { userKeyStore.getKey("NVIDIA NIM") },
            DeepInfraProvider(httpEngine) { userKeyStore.getKey("DeepInfra") },
            MistralProvider(httpEngine) { userKeyStore.getKey("Mistral") },
            GitHubModelsProvider(httpEngine) { userKeyStore.getKey("GitHub Models") },
            CohereProvider(httpEngine) { userKeyStore.getKey("Cohere") },
            FireworksProvider(httpEngine) { userKeyStore.getKey("Fireworks AI") },
            TogetherProvider(httpEngine) { userKeyStore.getKey("Together AI") },
            DatabricksProvider(httpEngine) { userKeyStore.getKey("Databricks") },
            XAiProvider(httpEngine) { userKeyStore.getKey("xAI") },
            UpstageProvider(httpEngine) { userKeyStore.getKey("Upstage") },
            Ai21Provider(httpEngine) { userKeyStore.getKey("AI21") },
            CloudflareProvider(httpEngine, accountId = userKeyStore.getKey("CloudflareAccountId") ?: "") { userKeyStore.getKey("Cloudflare") },
            OpenRouterProvider(httpEngine) { userKeyStore.getKey("OpenRouter") },
            HuggingFaceProvider(httpEngine) { userKeyStore.getKey("HuggingFace") },
            OllamaCloudProvider(httpEngine) { userKeyStore.getKey("Ollama Cloud") },
            OpenCodeZenProvider(httpEngine) { userKeyStore.getKey("OpenCode Zen") },
            AgnesAIProvider(httpEngine) { userKeyStore.getKey("Agnes AI") },
            RekaProvider(httpEngine) { userKeyStore.getKey("Reka") },
            GeminiProvider(httpEngine) { userKeyStore.getKey("Google (Gemini)") },
            VoyageProvider(httpEngine) { userKeyStore.getKey("Voyage AI") },
            OvhAiProvider(httpEngine) { null },
            KiloGatewayProvider(httpEngine) { null },
            LLM7Provider(httpEngine),
            PollinationsTextProvider(httpEngine)
        ),
        keyStore = userKeyStore,
        strategy = RoutingStrategy.FASTEST
    )
    
    val gamePlanner = GamePlanner(providerManager)
    
    val assetCache: AssetCache = AssetCacheImpl(context)
    val model3DCache = Model3DCache(File(context.cacheDir, "models3d").apply { if (!exists()) mkdirs() })
    
    val pollinationsImageGenerator = PollinationsImageGenerator(
        httpClient = httpClient,
        assetCache = assetCache
    )
    
    val huggingFaceImageGenerator = HuggingFaceImageGenerator(
        httpClient = httpClient,
        assetCache = assetCache,
        keyStore = userKeyStore,
        fallbackGenerator = pollinationsImageGenerator
    )
    
    val imageGenerator: ImageGenerator = huggingFaceImageGenerator
    val variantImageGenerator = VariantImageGenerator(imageGenerator, assetCache)
    
    val huggingFace3DGenerator = HuggingFace3DGenerator(httpClient, userKeyStore.getKey("HuggingFace") ?: "")
    
    val templateRepository = TemplateRepository(context)
    
    val projectRepository: ProjectRepository = ProjectRepositoryImpl(
        baseDir = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() },
        cacheDir = File(context.cacheDir, "projects").apply { if (!exists()) mkdirs() },
        json = Json { ignoreUnknownKeys = true; isLenient = true }
    )
    
    val gameDesignSessionManager = GameDesignSessionManager()

    /** Release system resources. Must be called when the application is terminating. */
    fun destroy() {
        networkMonitor.destroy()
        httpClient.close()
    }
}
