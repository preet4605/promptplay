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
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.File

class AppContainer(private val context: Context) {
    val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    val userKeyStore = UserKeyStore(context)
    
    val providerManager = ProviderManager(
        providers = listOf(
            GroqProvider(httpClient) { userKeyStore.getKey("GROQ") },
            GeminiProvider(httpClient) { userKeyStore.getKey("GEMINI") },
            OpenRouterProvider(httpClient) { userKeyStore.getKey("OPENROUTER") },
            HuggingFaceProvider(httpClient) { userKeyStore.getKey("HUGGINGFACE") },
            com.promptplay.app.data.llm.provider.LLM7Provider(httpClient),
            com.promptplay.app.data.llm.provider.PollinationsTextProvider(httpClient)
        ),
        keyStore = userKeyStore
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
    
    val huggingFace3DGenerator = HuggingFace3DGenerator(httpClient, "")
    
    val templateRepository = TemplateRepository(context)
    
    val projectRepository: ProjectRepository = ProjectRepositoryImpl(
        baseDir = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() },
        cacheDir = File(context.cacheDir, "projects").apply { if (!exists()) mkdirs() },
        json = Json { ignoreUnknownKeys = true; isLenient = true }
    )
    
    val gameDesignSessionManager = GameDesignSessionManager()
}
