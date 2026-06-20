package com.promptplay.app.runtime.two

// TODO: Integrate ParticleSystem into the game engine.
//  Currently unused — planned to be wired through QuickJsEngine.spawnParticles()
//  via a constructor-injected reference or an event bus. See QuickJsEngine.kt line ~169.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 1f,
    var maxLife: Float = 1f,
    var color: Color = Color.White,
    var size: Float = 5f
) {
    val isDead get() = life <= 0f
}

class ParticleSystem {
    private val particles = mutableListOf<Particle>()

    fun emit(
        x: Float, y: Float,
        vx: Float, vy: Float,
        life: Float,
        color: Color,
        size: Float,
        count: Int
    ) {
        for (i in 0 until count) {
            val jitterX = (Math.random() - 0.5f).toFloat() * 10f
            val jitterY = (Math.random() - 0.5f).toFloat() * 10f
            
            particles.add(
                Particle(
                    x = x + jitterX,
                    y = y + jitterY,
                    vx = vx + jitterX,
                    vy = vy + jitterY,
                    life = life * (0.8f + Math.random().toFloat() * 0.4f), // Randomize life slightly
                    maxLife = life,
                    color = color,
                    size = size
                )
            )
        }
    }

    fun update(dt: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            
            if (p.isDead) {
                iterator.remove()
            }
        }
    }

    fun render(drawScope: DrawScope, camera: Camera2D) {
        for (p in particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val renderX = p.x - camera.x
            val renderY = p.y - camera.y
            
            drawScope.drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size,
                center = androidx.compose.ui.geometry.Offset(renderX, renderY)
            )
        }
    }
}
