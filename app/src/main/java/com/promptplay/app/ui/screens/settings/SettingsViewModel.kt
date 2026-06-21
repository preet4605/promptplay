package com.promptplay.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import android.content.Context
import androidx.lifecycle.viewModelScope
import java.io.File
import com.promptplay.app.data.llm.ProviderHealth
import com.promptplay.app.data.llm.ProviderManager
import com.promptplay.app.data.llm.UserKeyStore
import com.promptplay.app.domain.model.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProviderSetting(
    val name: String,
    val key: String,
    val isVisible: Boolean,
    val health: ProviderHealth?,
    val url: String,
    val modelName: String = ""
)

data class KeylessProviderSetting(
    val name: String,
    val enabled: Boolean,
    val health: ProviderHealth?,
    val url: String
)

data class SettingsUiState(
    val apiKeyProviders: List<ProviderSetting> = emptyList(),
    val keylessProviders: List<KeylessProviderSetting> = emptyList(),
    val isTesting: Boolean = false,
    val testResult: String? = null,
    val testSummary: String? = null,
    val cacheSizeMb: Double = 0.0,
    val appVersion: String = "",
    val isPerformanceMode: Boolean = false,
    val isHighContrastMode: Boolean = false,
    val cloudflareAccountId: String = "",
    val customApiBaseUrl: String = "",
    val customApiModelName: String = "",
    val freesoundApiKey: String = "",
    val themePreference: String = "System",
    val defaultTextProvider: String = "",
    val llmTemperature: Float = 0.7f,
    val imageResolution: String = "1024x1024"
)

class SettingsViewModel(
    private val keyStore: UserKeyStore,
    private val providerManager: ProviderManager,
    private val applicationContext: android.content.Context
) : ViewModel() {

    private val providerDetails = listOf(
        "Groq" to "https://console.groq.com/keys",
        "Cerebras" to "https://cloud.cerebras.ai/",
        "NVIDIA NIM" to "https://build.nvidia.com/explore/discover",
        "Mistral" to "https://console.mistral.ai/api-keys/",
        "GitHub Models" to "https://github.com/marketplace/models",
        "Cohere" to "https://dashboard.cohere.com/api-keys",
        "Fireworks AI" to "https://fireworks.ai/api-keys",
        "Together AI" to "https://api.together.xyz/settings/api-keys",
        "Upstage" to "https://console.upstage.ai/api-keys",
        "AI21" to "https://studio.ai21.com/account/api-key",
        "Cloudflare" to "https://dash.cloudflare.com/profile/api-tokens",
        "OpenRouter" to "https://openrouter.ai/keys",
        "HuggingFace" to "https://huggingface.co/settings/tokens",
        "Ollama Cloud" to "https://ollama.com/",
        "OpenCode Zen" to "https://opencode.ai/zen/",
        "Agnes AI" to "https://agnes-ai.com/",
        "Reka" to "https://chat.reka.ai/api-keys",
        "Google (Gemini)" to "https://aistudio.google.com/app/apikey",
        "Voyage AI" to "https://api.voyageai.com/",
        "Custom API" to "custom"
    )

    private val keylessProviderDetails = listOf(
        "OVH AI" to "https://endpoints.ai.cloud.ovh.net/",
        "Kilo Gateway" to "https://kilogateway.com/",
        "LLM7.io" to "https://llm7.io/",
        "Pollinations Text" to "https://pollinations.ai/"
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadState()
    }

    private fun loadState() {
        val healths = providerManager.getAllHealth()
        val orderString = keyStore.getKey("provider_order") ?: ""
        val orderList = orderString.split(",").filter { it.isNotBlank() }
        
        var providers = providerDetails.map { (name, url) ->
            val existing = _uiState.value.apiKeyProviders.find { it.name == name }
            ProviderSetting(
                name = name,
                key = keyStore.getKey(name) ?: "",
                isVisible = existing?.isVisible ?: false,
                health = healths[name],
                url = url,
                modelName = keyStore.getProviderModel(name) ?: ""
            )
        }
        
        if (orderList.isNotEmpty()) {
            providers = providers.sortedBy { 
                val index = orderList.indexOf(it.name)
                if (index != -1) index else Int.MAX_VALUE 
            }
        }
        
        val keyless = keylessProviderDetails.map { (name, url) ->
            val toggleKey = "${name.replace(" ", "")}Toggle"
            KeylessProviderSetting(
                name = name,
                enabled = keyStore.getKey(toggleKey)?.toBoolean() ?: true,
                health = healths[name],
                url = url
            )
        }
        
        _uiState.update {
            it.copy(
                apiKeyProviders = providers,
                keylessProviders = keyless,
                isPerformanceMode = keyStore.getKey("pref_performance_mode")?.toBoolean() ?: false,
                isHighContrastMode = keyStore.getKey("pref_high_contrast_mode")?.toBoolean() ?: false,
                cloudflareAccountId = keyStore.getKey("CloudflareAccountId") ?: "",
                customApiBaseUrl = keyStore.getKey("CustomApiBaseUrl") ?: "",
                customApiModelName = keyStore.getKey("CustomApiModelName") ?: "",
                freesoundApiKey = keyStore.getKey("FreesoundApiKey") ?: "",
                themePreference = keyStore.themePreference.value,
                defaultTextProvider = keyStore.defaultTextProvider.value,
                llmTemperature = keyStore.llmTemperature.value,
                imageResolution = keyStore.imageResolution.value
            )
        }
    }

    fun togglePerformanceMode(enabled: Boolean) {
        keyStore.saveKey("pref_performance_mode", enabled.toString())
        _uiState.update { it.copy(isPerformanceMode = enabled) }
    }

    fun toggleHighContrastMode(enabled: Boolean) {
        keyStore.saveKey("pref_high_contrast_mode", enabled.toString())
        _uiState.update { it.copy(isHighContrastMode = enabled) }
    }

    private fun updateHealth() {
        val healths = providerManager.getAllHealth()
        _uiState.update { state ->
            state.copy(
                apiKeyProviders = state.apiKeyProviders.map {
                    it.copy(health = healths[it.name])
                },
                keylessProviders = state.keylessProviders.map {
                    it.copy(health = healths[it.name])
                }
            )
        }
    }

    fun updateKey(providerName: String, key: String) {
        keyStore.saveKey(providerName, key)
        _uiState.update { state ->
            state.copy(
                apiKeyProviders = state.apiKeyProviders.map {
                    if (it.name == providerName) it.copy(key = key) else it
                }
            )
        }
    }

    fun updateCloudflareAccountId(accountId: String) {
        keyStore.saveKey("CloudflareAccountId", accountId)
        _uiState.update { it.copy(cloudflareAccountId = accountId) }
    }

    fun updateCustomApiBaseUrl(url: String) {
        keyStore.saveKey("CustomApiBaseUrl", url)
        _uiState.update { it.copy(customApiBaseUrl = url) }
    }

    fun updateCustomApiModelName(modelName: String) {
        keyStore.saveKey("CustomApiModelName", modelName)
        _uiState.update { it.copy(customApiModelName = modelName) }
    }

    fun updateFreesoundApiKey(key: String) {
        keyStore.saveKey("FreesoundApiKey", key)
        _uiState.update { it.copy(freesoundApiKey = key) }
    }

    fun setThemePreference(theme: String) {
        keyStore.setThemePreference(theme)
        _uiState.update { it.copy(themePreference = theme) }
    }

    fun setDefaultTextProvider(providerName: String) {
        keyStore.setDefaultTextProvider(providerName)
        _uiState.update { it.copy(defaultTextProvider = providerName) }
    }

    fun setLlmTemperature(temp: Float) {
        keyStore.setLlmTemperature(temp)
        _uiState.update { it.copy(llmTemperature = temp) }
    }

    fun setImageResolution(res: String) {
        keyStore.setImageResolution(res)
        _uiState.update { it.copy(imageResolution = res) }
    }

    fun updateProviderModel(providerName: String, modelName: String) {
        keyStore.setProviderModel(providerName, modelName)
        _uiState.update { state ->
            state.copy(
                apiKeyProviders = state.apiKeyProviders.map {
                    if (it.name == providerName) it.copy(modelName = modelName) else it
                }
            )
        }
    }

    fun exportLogs(context: Context, onExportReady: (android.net.Uri) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val logDir = com.promptplay.app.util.FileLogger.getCurrentLogFile()?.parentFile
                if (logDir != null && logDir.exists()) {
                    val zipFile = File(context.cacheDir, "logs_export.zip")
                    java.util.zip.ZipOutputStream(java.io.FileOutputStream(zipFile)).use { zos ->
                        logDir.listFiles()?.forEach { file ->
                            if (file.isFile) {
                                zos.putNextEntry(java.util.zip.ZipEntry(file.name))
                                file.inputStream().use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        zipFile
                    )
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onExportReady(uri)
                    }
                }
            } catch (e: Exception) {
                com.promptplay.app.util.DebugLogger.log(com.promptplay.app.util.DebugEvent.RuntimeEvent(message = "Export logs failed: ${e.message}"))
            }
        }
    }

    fun toggleKeyless(providerName: String, enabled: Boolean) {
        val toggleKey = "${providerName.replace(" ", "")}Toggle"
        keyStore.saveKey(toggleKey, enabled.toString())
        _uiState.update { state ->
            state.copy(
                keylessProviders = state.keylessProviders.map {
                    if (it.name == providerName) it.copy(enabled = enabled) else it
                }
            )
        }
    }

    fun toggleVisibility(providerName: String) {
        _uiState.update { state ->
            state.copy(
                apiKeyProviders = state.apiKeyProviders.map {
                    if (it.name == providerName) it.copy(isVisible = !it.isVisible) else it
                }
            )
        }
    }

    fun clearKeys() {
        providerDetails.forEach { (name, _) ->
            keyStore.removeKey(name)
        }
        loadState()
    }

    fun testProviders() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, testResult = null, testSummary = null) }
            
            val messages = listOf(ChatMessage(role = "user", content = "Hello! Please reply with 'ok'."))
            var passed = 0
            var failed = 0
            var totalLatency = 0L
            
            val failedNames = mutableListOf<String>()
            
            val toTest = _uiState.value.apiKeyProviders.filter { it.key.isNotBlank() } +
                         _uiState.value.keylessProviders.filter { it.enabled }.map { ProviderSetting(it.name, "", false, it.health, it.url) }
                         
            for (provider in toTest) {
                val result = providerManager.testProvider(provider.name, messages)
                if (result.isSuccess) {
                    passed++
                    totalLatency += com.promptplay.app.data.llm.routing.KeyHealthChecker.getLatency(provider.name)
                } else {
                    failed++
                    failedNames.add(provider.name)
                }
            }
            
            updateHealth()
            
            val avgLatency = if (passed > 0) totalLatency / passed else 0
            val failedNamesStr = if (failedNames.isNotEmpty()) "\nFailed Providers: ${failedNames.joinToString(", ")}" else ""
            val summary = "Tested ${toTest.size} providers.\nPassed: $passed\nFailed: $failed\nAvg Latency: ${avgLatency}ms$failedNamesStr"
            
            _uiState.update { 
                it.copy(
                    isTesting = false,
                    testSummary = summary
                )
            }
        }
    }

    fun testConnection(providerName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, testResult = null, testSummary = null) }
            val messages = listOf(ChatMessage(role = "user", content = "Hello! Please reply with 'ok'."))
            
            val result = providerManager.testProvider(providerName, messages)
            updateHealth()
            
            val summary = if (result.isSuccess) {
                "Connection to $providerName Successful!"
            } else {
                "Failed to connect to $providerName: ${result.exceptionOrNull()?.message}"
            }
            
            _uiState.update { 
                it.copy(
                    isTesting = false,
                    testSummary = summary
                )
            }
        }
    }
    
    fun clearTestSummary() {
        _uiState.update { it.copy(testSummary = null) }
    }
    fun calculateAppVersion() {
        try {
            val pInfo = applicationContext.packageManager.getPackageInfo(applicationContext.packageName, 0)
            val version = pInfo.versionName
            val build = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toString()
            }
            _uiState.update { it.copy(appVersion = "v$version (Build $build)") }
        } catch (e: Exception) {
            _uiState.update { it.copy(appVersion = "Unknown") }
        }
    }

    fun calculateCacheSize() {
        var size = 0L
        val cacheDir = applicationContext.cacheDir
        if (cacheDir != null && cacheDir.exists()) {
            size += cacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        }
        val coilCacheDir = File(applicationContext.cacheDir, "image_cache")
        if (coilCacheDir.exists()) {
            size += coilCacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        }
        val sizeMb = size / (1024.0 * 1024.0)
        _uiState.update { it.copy(cacheSizeMb = sizeMb) }
    }

    fun clearCache() {
        val cacheDir = applicationContext.cacheDir
        if (cacheDir != null && cacheDir.exists()) {
            cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        val coilCacheDir = File(applicationContext.cacheDir, "image_cache")
        if (coilCacheDir.exists()) {
            coilCacheDir.deleteRecursively()
        }
        calculateCacheSize()
    }

    private fun saveOrder(providers: List<ProviderSetting>) {
        val orderString = providers.joinToString(",") { it.name }
        keyStore.saveKey("provider_order", orderString)
    }

    fun moveProviderUp(providerName: String) {
        val providers = _uiState.value.apiKeyProviders.toMutableList()
        val index = providers.indexOfFirst { it.name == providerName }
        if (index > 0) {
            val item = providers.removeAt(index)
            providers.add(index - 1, item)
            saveOrder(providers)
            _uiState.update { it.copy(apiKeyProviders = providers) }
        }
    }

    fun moveProviderDown(providerName: String) {
        val providers = _uiState.value.apiKeyProviders.toMutableList()
        val index = providers.indexOfFirst { it.name == providerName }
        if (index >= 0 && index < providers.size - 1) {
            val item = providers.removeAt(index)
            providers.add(index + 1, item)
            saveOrder(providers)
            _uiState.update { it.copy(apiKeyProviders = providers) }
        }
    }

}
