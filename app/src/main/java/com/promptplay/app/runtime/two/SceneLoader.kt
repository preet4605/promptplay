package com.promptplay.app.runtime.two

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GameManifest

object SceneLoader {
    fun loadFromManifest(manifest: GameManifest): Scene2D {
        val scene = Scene2D()
        
        manifest.assets.filter { it.type == AssetType.IMAGE }.forEach { asset ->
            try {
                val path = asset.src.removePrefix("file://")
                val bitmap = BitmapFactory.decodeFile(path)
                if (bitmap != null) {
                    scene.bitmaps[asset.id] = bitmap.asImageBitmap()
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        
        manifest.entities.forEach { data ->
            val entity = Entity2D(
                id = data.id,
                type = data.type,
                transform = Transform2D(
                    x = data.x,
                    y = data.y,
                    rotation = data.rotation,
                    scale = data.scale
                ),
                width = data.width,
                height = data.height,
                assetId = data.assetId
            )
            scene.addEntity(entity)
        }

        return scene
    }
}
