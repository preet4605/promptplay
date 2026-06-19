package com.promptplay.app.runtime.three

import kotlin.math.abs
import kotlin.math.min

class RigidBody3D(
    val entityId: String,
    var mass: Float = 1.0f,
    var velocity: FloatArray = floatArrayOf(0f, 0f, 0f),
    var isStatic: Boolean = false,
    var boundsHalfExtents: FloatArray = floatArrayOf(0.5f, 0.5f, 0.5f)
)

class Physics3DSystem(private val scene: Scene3D, private val gravity: Float = -9.81f) {
    private val bodies = mutableMapOf<String, RigidBody3D>()
    var onCollision: ((String, String) -> Unit)? = null

    fun addBody(body: RigidBody3D) {
        bodies[body.entityId] = body
    }

    fun removeBody(entityId: String) {
        bodies.remove(entityId)
    }

    fun update(dt: Float) {
        // Apply gravity and velocity
        for (body in bodies.values) {
            if (body.isStatic) continue
            
            body.velocity[1] += gravity * dt
            
            val entity = scene.entities.find { it.id == body.entityId } ?: continue
            entity.position[0] += body.velocity[0] * dt
            entity.position[1] += body.velocity[1] * dt
            entity.position[2] += body.velocity[2] * dt
            
            // Simple floor collision (y = 0 is floor)
            if (entity.position[1] - body.boundsHalfExtents[1] < 0f) {
                entity.position[1] = body.boundsHalfExtents[1]
                body.velocity[1] = 0f
            }
        }
        
        // Detect collisions
        val activeBodies = bodies.values.toList()
        for (i in 0 until activeBodies.size) {
            for (j in i + 1 until activeBodies.size) {
                val b1 = activeBodies[i]
                val b2 = activeBodies[j]
                
                val e1 = scene.entities.find { it.id == b1.entityId } ?: continue
                val e2 = scene.entities.find { it.id == b2.entityId } ?: continue
                
                if (intersectAABB(e1.position, b1.boundsHalfExtents, e2.position, b2.boundsHalfExtents)) {
                    onCollision?.invoke(b1.entityId, b2.entityId)
                    resolveCollision(b1, e1, b2, e2)
                }
            }
        }
    }

    private fun intersectAABB(p1: FloatArray, e1: FloatArray, p2: FloatArray, e2: FloatArray): Boolean {
        if (abs(p1[0] - p2[0]) > (e1[0] + e2[0])) return false
        if (abs(p1[1] - p2[1]) > (e1[1] + e2[1])) return false
        if (abs(p1[2] - p2[2]) > (e1[2] + e2[2])) return false
        return true
    }

    private fun resolveCollision(b1: RigidBody3D, e1: Entity3D, b2: RigidBody3D, e2: Entity3D) {
        if (b1.isStatic && b2.isStatic) return
        
        val overlapX = (b1.boundsHalfExtents[0] + b2.boundsHalfExtents[0]) - abs(e1.position[0] - e2.position[0])
        val overlapY = (b1.boundsHalfExtents[1] + b2.boundsHalfExtents[1]) - abs(e1.position[1] - e2.position[1])
        val overlapZ = (b1.boundsHalfExtents[2] + b2.boundsHalfExtents[2]) - abs(e1.position[2] - e2.position[2])
        
        if (overlapX > 0 && overlapY > 0 && overlapZ > 0) {
            val minOverlap = min(min(overlapX, overlapY), overlapZ)
            val nx = if (minOverlap == overlapX) (if (e1.position[0] > e2.position[0]) 1f else -1f) else 0f
            val ny = if (minOverlap == overlapY) (if (e1.position[1] > e2.position[1]) 1f else -1f) else 0f
            val nz = if (minOverlap == overlapZ) (if (e1.position[2] > e2.position[2]) 1f else -1f) else 0f
            
            if (!b1.isStatic) {
                e1.position[0] += nx * overlapX * 0.5f
                e1.position[1] += ny * overlapY * 0.5f
                e1.position[2] += nz * overlapZ * 0.5f
                if (ny != 0f) b1.velocity[1] = 0f
            }
            if (!b2.isStatic) {
                e2.position[0] -= nx * overlapX * 0.5f
                e2.position[1] -= ny * overlapY * 0.5f
                e2.position[2] -= nz * overlapZ * 0.5f
                if (ny != 0f) b2.velocity[1] = 0f
            }
        }
    }
}
