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

data class SettingsUiState(
    val groqKey: String = "",
    val geminiKey: String = "",
    val openRouterKey: String = "",
    val hfToken: String = "",
    val usePollinations: Boolean = true,
    
    val groqKeyVisible: Boolean = false,
    val geminiKeyVisible: Boolean = false,
    val openRouterKeyVisible: Boolean = false,
    val hfTokenVisible: Boolean = false,
    
    val providerHealths: Map<String, ProviderHealth> = emptyMap(),
    val isTesting: Boolean = false,
    val testResult: String? = null
)

class SettingsViewModel(
    private val keyStore: UserKeyStore,
    private val providerManager: ProviderManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadKeys()
        updateHealth()
    }

    private fun loadKeys() {
        _uiState.update {
            it.copy(
                groqKey = keyStore.getKey("Groq") ?: "",
                geminiKey = keyStore.getKey("Gemini") ?: "",
                openRouterKey = keyStore.getKey("OpenRouter") ?: "",
                hfToken = keyStore.getKey("HuggingFace") ?: "",
                usePollinations = keyStore.getKey("PollinationsToggle")?.toBoolean() ?: true
            )
        }
    }

    private fun updateHealth() {
        _uiState.update { it.copy(providerHealths = providerManager.getAllHealth()) }
    }

    fun updateKey(provider: String, key: String) {
        when (provider) {
            "Groq" -> _uiState.update { it.copy(groqKey = key) }
            "Gemini" -> _uiState.update { it.copy(geminiKey = key) }
            "OpenRouter" -> _uiState.update { it.copy(openRouterKey = key) }
            "HuggingFace" -> _uiState.update { it.copy(hfToken = key) }
        }
        keyStore.saveKey(provider, key)
    }

    fun togglePollinations(enabled: Boolean) {
        _uiState.update { it.copy(usePollinations = enabled) }
        keyStore.saveKey("PollinationsToggle", enabled.toString())
    }

    fun toggleVisibility(provider: String) {
        _uiState.update {
            when (provider) {
                "Groq" -> it.copy(groqKeyVisible = !it.groqKeyVisible)
                "Gemini" -> it.copy(geminiKeyVisible = !it.geminiKeyVisible)
                "OpenRouter" -> it.copy(openRouterKeyVisible = !it.openRouterKeyVisible)
                "HuggingFace" -> it.copy(hfTokenVisible = !it.hfTokenVisible)
                else -> it
            }
        }
    }

    fun clearKeys() {
        keyStore.removeKey("Groq")
        keyStore.removeKey("Gemini")
        keyStore.removeKey("OpenRouter")
        keyStore.removeKey("HuggingFace")
        loadKeys()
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
