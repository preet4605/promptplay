package com.promptplay.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val health: ProviderHealth?
)

data class SettingsUiState(
    val apiKeyProviders: List<ProviderSetting> = emptyList(),
    val keylessProviders: List<KeylessProviderSetting> = emptyList(),
    val isTesting: Boolean = false,
    val testResult: String? = null
)

class SettingsViewModel(
    private val keyStore: UserKeyStore,
    private val providerManager: ProviderManager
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
        "Google (Gemini)" to "https://aistudio.google.com/app/apikey"
    )

    private val keylessProviderNames = listOf(
        "OVH AI",
        "Kilo Gateway",
        "LLM7.io",
        "Pollinations Text"
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadState()
    }

    private fun loadState() {
        val healths = providerManager.getAllHealth()
        val providers = providerDetails.map { (name, url) ->
            val existing = _uiState.value.apiKeyProviders.find { it.name == name }
            ProviderSetting(
                name = name,
                key = keyStore.getKey(name) ?: "",
                isVisible = existing?.isVisible ?: false,
                health = healths[name],
                url = url
            )
        }
        
        val keyless = keylessProviderNames.map { name ->
            val toggleKey = "${name.replace(" ", "")}Toggle"
            KeylessProviderSetting(
                name = name,
                enabled = keyStore.getKey(toggleKey)?.toBoolean() ?: true,
                health = healths[name]
            )
        }
        
        _uiState.update {
            it.copy(
                apiKeyProviders = providers,
                keylessProviders = keyless
            )
        }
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
            _uiState.update { it.copy(isTesting = true, testResult = null) }
            
            val result = providerManager.chat(listOf(ChatMessage(role = "user", content = "Hello! Please reply with 'ok'.")))
            
            updateHealth()
            
            _uiState.update { 
                it.copy(
                    isTesting = false,
                    testResult = if (result.isSuccess) "Test passed: ${result.getOrNull()}" else "Test failed: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }
}
