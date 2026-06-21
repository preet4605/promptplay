package com.promptplay.app.ui.screens.assets

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.promptplay.app.data.assets.VariantImageGenerator
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant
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

class AssetViewModel(
    private val sessionManager: com.promptplay.app.domain.session.GameDesignSessionManager,
    private val variantImageGenerator: VariantImageGenerator,
    private val model3DGenerator: com.promptplay.app.data.assets3d.HuggingFace3DGenerator
) : ViewModel() {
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
        loadSessionAssets()
    }

    private fun loadSessionAssets() {
        val sessionAssets = sessionManager.session.value.generatedAssets
        val currentAssets = mutableMapOf<AssetType, List<GeneratedAsset>>()
        
        AssetType.entries.forEach { type ->
            val list = sessionAssets.values.flatten().filter { it.type == type }
            currentAssets[type] = list
        }
        
        _assets.value = currentAssets
    }

    private fun saveAssetsToSession() {
        val flatAssets = _assets.value.values.flatten()
        sessionManager.setGeneratedAssets("assets", flatAssets)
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
        saveAssetsToSession()
        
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
        saveAssetsToSession()
        lastDeletedAsset = null
        _deletedAssetMessage.value = null
    }

    fun clearDeletedMessage() {
        _deletedAssetMessage.value = null
    }

    fun startReplaceAsset(asset: GeneratedAsset) {
        _assetToReplace.value = asset

        // Build placeholder stubs so the UI shows a loading state immediately
        val variantCount = 4
        val variantIds = List(variantCount) { UUID.randomUUID().toString() }
        _replacementVariants.value = variantIds.mapIndexed { index, id ->
            GeneratedAsset(
                id = id,
                type = asset.type,
                localPath = "",
                prompt = "Variant ${index + 1} of ${asset.prompt ?: "asset"}",
                isGenerating = true
            )
        }

        viewModelScope.launch {
            // Build Variant descriptors for the generator
            val basePrompt = asset.prompt ?: "game asset"
            val variantSpecs = variantIds.mapIndexed { index, id ->
                Variant(
                    id = id,
                    name = "Variant ${index + 1}",
                    prompt = "$basePrompt, variation ${index + 1}, high quality"
                )
            }

            val result = variantImageGenerator.generateParallel(variantSpecs)
            val generatedAssets = result.getOrNull()

            if (generatedAssets != null) {
                // Map generated assets back, preserving metadata from the original asset
                val updatedVariants = generatedAssets.map { generated ->
                    generated.copy(
                        type = asset.type,
                        isGenerating = false,
                        dimensions = asset.dimensions,
                        sizeBytes = asset.sizeBytes
                    )
                }
                _replacementVariants.value = updatedVariants
            } else {
                // On failure, mark all placeholders as done (caller can inspect localPath == "")
                _replacementVariants.value = _replacementVariants.value.map { v ->
                    v.copy(isGenerating = false)
                }
                android.util.Log.e("AssetViewModel", "Variant generation failed", result.exceptionOrNull())
            }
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
        saveAssetsToSession()
        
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
        saveAssetsToSession()
    }

    fun generate3DAsset(baseAsset: GeneratedAsset) {
        viewModelScope.launch {
            try {
                val imageFile = java.io.File(java.net.URI(baseAsset.localPath))
                val outputFile = java.io.File(imageFile.parentFile, "${baseAsset.id}.glb")
                val result = model3DGenerator.generate3DFromImage(imageFile, outputFile)
                if (result.isSuccess) {
                    val model3DAsset = baseAsset.copy(
                        id = "${baseAsset.id}_3d",
                        type = AssetType.MODEL_3D,
                        localPath = outputFile.toURI().toString()
                    )
                    val current = _assets.value.toMutableMap()
                    val list = current[AssetType.MODEL_3D]?.toMutableList() ?: mutableListOf()
                    list.add(model3DAsset)
                    current[AssetType.MODEL_3D] = list
                    _assets.value = current
                    saveAssetsToSession()
                } else {
                    android.util.Log.e("AssetViewModel", "Failed to generate 3D model", result.exceptionOrNull())
                }
            } catch (e: Exception) {
                android.util.Log.e("AssetViewModel", "Error starting 3D generation", e)
            }
        }
    }
}
