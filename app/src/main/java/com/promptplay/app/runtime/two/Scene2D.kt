package com.promptplay.app.runtime.two

import androidx.compose.ui.graphics.ImageBitmap

class Scene2D {
    val entities = mutableListOf<Entity2D>()
    val bitmaps = mutableMapOf<String, ImageBitmap>()
    var cameraX = 0f
    var cameraY = 0f
    var cameraZoom = 1f

    fun addEntity(entity: Entity2D) {
        entities.add(entity)
    }

    fun removeEntity(id: String) {
        entities.removeIf { it.id == id }
        // Also remove from children
        entities.forEach { parent ->
            parent.children.removeIf { it.id == id }
        }
    }

    fun findEntity(id: String): Entity2D? {
        // BFS to find entity
        val queue = ArrayDeque<Entity2D>()
        queue.addAll(entities)

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr.id == id) return curr
            queue.addAll(curr.children)
        }
        return null
    }
}
