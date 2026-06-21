package com.promptplay.app.runtime.two

import androidx.compose.ui.graphics.ImageBitmap

class Scene2D {
    val entities = mutableListOf<Entity2D>()
    val bitmaps = mutableMapOf<String, ImageBitmap>()
    var cameraX = 0f
    var cameraY = 0f
    var cameraZoom = 1f
    var screenWidth = 0f
    var screenHeight = 0f
    var gravityX = 0f
    var gravityY = 0f

    fun updatePhysics(dt: Float) {
        entities.forEach { entity ->
            entity.velocityX += gravityX * dt
            entity.velocityY += gravityY * dt
            entity.transform.x += entity.velocityX * dt
            entity.transform.y += entity.velocityY * dt
        }
    }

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
        val visited = HashSet<String>()
        
        entities.forEach {
            if (visited.add(it.id)) {
                queue.add(it)
            }
        }

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr.id == id) return curr
            curr.children.forEach { child ->
                if (visited.add(child.id)) {
                    queue.add(child)
                }
            }
        }
        return null
    }
}
