package com.promptplay.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AssetRef(
    val id: String,
    val type: AssetType,
    val src: String
)

@Serializable
data class EntityData(
    val id: String,
    val type: String, // "sprite", "background", "ui", etc.
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val width: Float = 0f,
    val height: Float = 0f,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val assetId: String? = null
)

@Serializable
data class GameInfo(
    val title: String,
    val genre: String,
    val theme: String,
    val mode: GameMode,
    val width: Int = 1280,
    val height: Int = 720,
    val orientation: String = "landscape"
)

@Serializable
data class GameManifest(
    val version: Int = 1,
    val game: GameInfo,
    val assets: List<AssetRef>,
    val entities: List<EntityData>,
    val scripts: List<String>
)
