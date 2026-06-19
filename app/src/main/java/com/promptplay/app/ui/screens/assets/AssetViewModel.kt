package com.promptplay.app.ui.screens.assets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AssetUiState(
    val selectedTab: AssetType = AssetType.IMAGE,
    val assets: Map<AssetType, List<GeneratedAsset>> = emptyMap(),
    val previewAsset: GeneratedAsset? = null
)

class AssetViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AssetUiState())
    val uiState: StateFlow<AssetUiState> = _uiState.asStateFlow()

    init {
        loadDummyAssets()
    }

    private fun loadDummyAssets() {
        val dummyImages = listOf(
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.IMAGE, localPath = "path1"),
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.IMAGE, localPath = "path2")
        )
        val dummyAudio = listOf(
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.AUDIO, localPath = "audio1")
        )
        
        _uiState.update { 
            it.copy(
                assets = mapOf(
                    AssetType.IMAGE to dummyImages,
                    AssetType.AUDIO to dummyAudio,
                    AssetType.MODEL_3D to emptyList(),
                    AssetType.SCRIPT to emptyList()
                )
            )
        }
    }

    fun selectTab(tab: AssetType) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun previewAsset(asset: GeneratedAsset) {
        _uiState.update { it.copy(previewAsset = asset) }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewAsset = null) }
    }

    fun deleteAsset(asset: GeneratedAsset) {
        _uiState.update { current ->
            val updatedMap = current.assets.toMutableMap()
            val list = updatedMap[asset.type]?.toMutableList() ?: mutableListOf()
            list.remove(asset)
            updatedMap[asset.type] = list
            current.copy(assets = updatedMap, previewAsset = if (current.previewAsset == asset) null else current.previewAsset)
        }
    }

    fun replaceAsset(asset: GeneratedAsset) {
        // Mock replacement
        deleteAsset(asset)
        val newAsset = asset.copy(id = UUID.randomUUID().toString(), localPath = "replaced_path")
        _uiState.update { current ->
            val updatedMap = current.assets.toMutableMap()
            val list = updatedMap[asset.type]?.toMutableList() ?: mutableListOf()
            list.add(newAsset)
            updatedMap[asset.type] = list
            current.copy(assets = updatedMap)
        }
    }

    fun importAsset() {
        // Mock import
        val type = _uiState.value.selectedTab
        val newAsset = GeneratedAsset(id = UUID.randomUUID().toString(), type = type, localPath = "imported_path")
        _uiState.update { current ->
            val updatedMap = current.assets.toMutableMap()
            val list = updatedMap[type]?.toMutableList() ?: mutableListOf()
            list.add(newAsset)
            updatedMap[type] = list
            current.copy(assets = updatedMap)
        }
    }
}
