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
    val url: String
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
    val isHighContrastMode: Boolean = false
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
        "DeepInfra" to "https://deepinfra.com/dash/api_keys",
        "Mistral" to "https://console.mistral.ai/api-keys/",
        "GitHub Models" to "https://github.com/marketplace/models",
        "Cohere" to "https://dashboard.cohere.com/api-keys",
        "Fireworks AI" to "https://fireworks.ai/api-keys",
        "Together AI" to "https://api.together.xyz/settings/api-keys",
        "Databricks" to "https://docs.databricks.com/en/machine-learning/model-serving/score-foundation-models.html",
        "xAI" to "https://console.x.ai/",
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
        "Voyage AI" to "https://api.voyageai.com/"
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
                url = url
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
                isHighContrastMode = keyStore.getKey("pref_high_contrast_mode")?.toBoolean() ?: false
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
            
            val toTest = _uiState.value.apiKeyProviders.filter { it.key.isNotBlank() } +
                         _uiState.value.keylessProviders.filter { it.enabled }.map { ProviderSetting(it.name, "", false, it.health, it.url) }
                         
            for (provider in toTest) {
                val result = providerManager.testProvider(provider.name, messages)
                if (result.isSuccess) {
                    passed++
                    totalLatency += com.promptplay.app.data.llm.routing.KeyHealthChecker.getLatency(provider.name)
                } else {
                    failed++
                }
            }
            
            updateHealth()
            
            val avgLatency = if (passed > 0) totalLatency / passed else 0
            val summary = "Tested ${toTest.size} providers.\nPassed: $passed\nFailed: $failed\nAvg Latency: ${avgLatency}ms"
            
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
