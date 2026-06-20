package com.promptplay.app.ui.screens.assets

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class AssetUiState(
    val selectedTab: AssetType = AssetType.IMAGE,
    val filteredAssets: Map<AssetType, List<GeneratedAsset>> = emptyMap(),
    val previewAsset: GeneratedAsset? = null,
    val searchQuery: String = "",
    val assetToReplace: GeneratedAsset? = null,
    val replacementVariants: List<GeneratedAsset> = emptyList(),
    val deletedAssetMessage: String? = null
)

class AssetViewModel : ViewModel() {
    private val _assets = MutableStateFlow<Map<AssetType, List<GeneratedAsset>>>(emptyMap())
    private val _selectedTab = MutableStateFlow(AssetType.IMAGE)
    private val _previewAsset = MutableStateFlow<GeneratedAsset?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _assetToReplace = MutableStateFlow<GeneratedAsset?>(null)
    private val _replacementVariants = MutableStateFlow<List<GeneratedAsset>>(emptyList())
    private val _deletedAssetMessage = MutableStateFlow<String?>(null)
    private var lastDeletedAsset: GeneratedAsset? = null

    val uiState: StateFlow<AssetUiState> = combine(
        _assets,
        _selectedTab,
        _previewAsset,
        _searchQuery,
        combine(_assetToReplace, _replacementVariants, _deletedAssetMessage, ::Triple)
    ) { assets, tab, preview, query, triple ->
        val toReplace = triple.first
        val variants = triple.second
        val deletedMsg = triple.third
        
        val filtered = if (query.isBlank()) {
            assets
        } else {
            assets.mapValues { (_, list) ->
                list.filter { 
                    it.prompt?.contains(query, ignoreCase = true) == true || 
                    it.id.contains(query, ignoreCase = true) 
                }
            }
        }
        AssetUiState(
            selectedTab = tab,
            filteredAssets = filtered,
            previewAsset = preview,
            searchQuery = query,
            assetToReplace = toReplace,
            replacementVariants = variants,
            deletedAssetMessage = deletedMsg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssetUiState())

    init {
        loadDummyAssets()
    }

    private fun loadDummyAssets() {
        val dummyImages = listOf(
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.IMAGE, localPath = "path1", prompt = "A magic forest", dimensions = "1024x1024", sizeBytes = 1048576),
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.IMAGE, localPath = "path2", prompt = "A red dragon", dimensions = "512x512", sizeBytes = 256000)
        )
        val dummyAudio = listOf(
            GeneratedAsset(id = UUID.randomUUID().toString(), type = AssetType.AUDIO, localPath = "audio1", prompt = "Epic background music", sizeBytes = 4096000)
        )
        
        _assets.value = mapOf(
            AssetType.IMAGE to dummyImages,
            AssetType.AUDIO to dummyAudio,
            AssetType.MODEL_3D to emptyList(),
            AssetType.SCRIPT to emptyList()
        )
    }

    fun selectTab(tab: AssetType) {
        _selectedTab.value = tab
    }

    fun previewAsset(asset: GeneratedAsset) {
        _previewAsset.value = asset
    }

    fun closePreview() {
        _previewAsset.value = null
        _assetToReplace.value = null
        _replacementVariants.value = emptyList()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun deleteAsset(asset: GeneratedAsset) {
        val current = _assets.value.toMutableMap()
        val list = current[asset.type]?.toMutableList() ?: mutableListOf()
        list.remove(asset)
        current[asset.type] = list
        _assets.value = current
        
        if (_previewAsset.value == asset) {
            _previewAsset.value = null
        }
        
        lastDeletedAsset = asset
        _deletedAssetMessage.value = "Deleted ${asset.prompt ?: "asset"}"
    }

    fun undoDelete() {
        val asset = lastDeletedAsset ?: return
        val current = _assets.value.toMutableMap()
        val list = current[asset.type]?.toMutableList() ?: mutableListOf()
        list.add(asset)
        current[asset.type] = list
        _assets.value = current
        lastDeletedAsset = null
        _deletedAssetMessage.value = null
    }

    fun clearDeletedMessage() {
        _deletedAssetMessage.value = null
    }

    fun startReplaceAsset(asset: GeneratedAsset) {
        _assetToReplace.value = asset
        _replacementVariants.value = List(4) {
            GeneratedAsset(
                id = UUID.randomUUID().toString(),
                type = asset.type,
                localPath = "", 
                prompt = "Variant ${it + 1} of ${asset.prompt ?: "asset"}",
                isGenerating = true
            )
        }
        
        viewModelScope.launch {
            delay(2000) 
            val updatedVariants = _replacementVariants.value.mapIndexed { index, variant ->
                variant.copy(isGenerating = false, localPath = "variant_path_$index", dimensions = asset.dimensions, sizeBytes = asset.sizeBytes)
            }
            _replacementVariants.value = updatedVariants
        }
    }

    fun confirmReplaceAsset(newVariant: GeneratedAsset) {
        val toReplace = _assetToReplace.value ?: return
        val current = _assets.value.toMutableMap()
        val list = current[toReplace.type]?.toMutableList() ?: mutableListOf()
        val index = list.indexOf(toReplace)
        if (index != -1) {
            list[index] = newVariant
        } else {
            list.add(newVariant)
        }
        current[toReplace.type] = list
        _assets.value = current
        
        closePreview()
    }

    fun importAsset(uri: Uri, name: String) {
        val type = _selectedTab.value
        val newAsset = GeneratedAsset(
            id = UUID.randomUUID().toString(),
            type = type,
            localPath = uri.toString(),
            prompt = name,
            sizeBytes = 0L 
        )
        val current = _assets.value.toMutableMap()
        val list = current[type]?.toMutableList() ?: mutableListOf()
        list.add(newAsset)
        current[type] = list
        _assets.value = current
    }
}
