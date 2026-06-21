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
    val httpEngine = OkHttp.create {
        addInterceptor { chain ->
            val request = chain.request()
            val t1 = System.currentTimeMillis()
            
            // Mask Authorization headers
            val maskedHeaders = request.headers.newBuilder().apply {
                if (get("Authorization") != null) set("Authorization", "***")
                if (get("x-api-key") != null) set("x-api-key", "***")
                if (get("api-key") != null) set("api-key", "***")
            }.build()
            
            com.promptplay.app.util.logging.AppLogger.v(
                com.promptplay.app.util.logging.LogDomain.NETWORK,
                "--> ${request.method} ${request.url}\nHeaders: $maskedHeaders"
            )

            try {
                val response = chain.proceed(request)
                val t2 = System.currentTimeMillis()
                com.promptplay.app.util.logging.AppLogger.v(
                    com.promptplay.app.util.logging.LogDomain.NETWORK,
                    "<-- ${response.code} ${response.message} ${response.request.url} (${t2 - t1}ms)"
                )
                response
            } catch (e: Exception) {
                com.promptplay.app.util.logging.AppLogger.e(
                    com.promptplay.app.util.logging.LogDomain.NETWORK,
                    "<-- HTTP FAILED: ${request.url}", e
                )
                throw e
            }
        }
    }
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
        providers = LlmProviderFactory.createProviders(httpEngine, userKeyStore),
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
    
    val cloudflareImageGenerator = com.promptplay.app.data.assets.CloudflareImageGenerator(
        httpClient = httpClient,
        assetCache = assetCache,
        keyStore = userKeyStore,
        fallbackGenerator = pollinationsImageGenerator
    )
    
    val imageGenerator: ImageGenerator = cloudflareImageGenerator
    val variantImageGenerator = VariantImageGenerator(imageGenerator, assetCache)
    
    val sfxGenerator: com.promptplay.app.domain.api.SfxGenerator = com.promptplay.app.data.assets.FreesoundSfxGenerator(httpClient, assetCache, userKeyStore)

    
    val huggingFace3DGenerator = HuggingFace3DGenerator(httpClient)
    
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
