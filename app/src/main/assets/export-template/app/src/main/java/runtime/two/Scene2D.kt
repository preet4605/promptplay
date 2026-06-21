package com.promptplay.app.runtime.two

class Scene2D {
    val entities = mutableListOf<Entity2D>()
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
        queue.addAll(entities)

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr.id == id) return curr
            queue.addAll(curr.children)
        }
        return null
    }
}
