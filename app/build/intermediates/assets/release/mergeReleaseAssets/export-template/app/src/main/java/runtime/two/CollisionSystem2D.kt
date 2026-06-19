package com.promptplay.app.runtime.two

import kotlin.math.abs

class CollisionSystem2D(
    private val scene: Scene2D,
    private val onCollision: (String, String) -> Unit
) {
    fun update() {
        val entities = scene.entities.filter { it.isSolid || it.isTrigger }
        
        for (i in 0 until entities.size) {
            val a = entities[i]
            for (j in i + 1 until entities.size) {
                val b = entities[j]
                
                if (checkAABB(a, b)) {
                    // Fire event
                    onCollision(a.id, b.id)
                    onCollision(b.id, a.id)
                    
                    // Resolve solid overlap
                    if (a.isSolid && b.isSolid) {
                        resolveOverlap(a, b)
                    }
                }
            }
        }
    }

    private fun checkAABB(a: Entity2D, b: Entity2D): Boolean {
        val aWorld = a.getWorldTransform()
        val bWorld = b.getWorldTransform()
        
        // Compute half-widths and half-heights
        val ahw = (a.width * aWorld.scale) / 2f
        val ahh = (a.height * aWorld.scale) / 2f
        
        val bhw = (b.width * bWorld.scale) / 2f
        val bhh = (b.height * bWorld.scale) / 2f
        
        val dx = abs(aWorld.x - bWorld.x)
        val dy = abs(aWorld.y - bWorld.y)
        
        return dx < (ahw + bhw) && dy < (ahh + bhh)
    }

    private fun resolveOverlap(a: Entity2D, b: Entity2D) {
        val aWorld = a.getWorldTransform()
        val bWorld = b.getWorldTransform()
        
        val ahw = (a.width * aWorld.scale) / 2f
        val ahh = (a.height * aWorld.scale) / 2f
        
        val bhw = (b.width * bWorld.scale) / 2f
        val bhh = (b.height * bWorld.scale) / 2f
        
        val dx = bWorld.x - aWorld.x
        val dy = bWorld.y - aWorld.y
        
        val overlapX = (ahw + bhw) - abs(dx)
        val overlapY = (ahh + bhh) - abs(dy)
        
        if (overlapX < overlapY) {
            // Push out horizontally
            if (dx > 0) {
                a.transform.x -= overlapX / 2f
                b.transform.x += overlapX / 2f
            } else {
                a.transform.x += overlapX / 2f
                b.transform.x -= overlapX / 2f
            }
        } else {
            // Push out vertically
            if (dy > 0) {
                a.transform.y -= overlapY / 2f
                b.transform.y += overlapY / 2f
            } else {
                a.transform.y += overlapY / 2f
                b.transform.y -= overlapY / 2f
            }
        }
    }
}
