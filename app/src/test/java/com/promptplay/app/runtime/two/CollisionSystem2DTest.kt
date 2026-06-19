package com.promptplay.app.runtime.two

import org.junit.Assert.*
import org.junit.Test

class CollisionSystem2DTest {

    @Test
    fun `test trigger collision fires event`() {
        val scene = Scene2D()
        val a = Entity2D(id = "A", type = "trigger", width = 10f, height = 10f, isTrigger = true)
        val b = Entity2D(id = "B", type = "trigger", width = 10f, height = 10f, isTrigger = true)
        
        // Initial setup - Overlapping at origin
        a.transform.x = 0f
        a.transform.y = 0f
        
        b.transform.x = 5f
        b.transform.y = 5f
        
        scene.addEntity(a)
        scene.addEntity(b)
        
        var fired = false
        val system = CollisionSystem2D(scene) { id1, id2 ->
            if ((id1 == "A" && id2 == "B") || (id1 == "B" && id2 == "A")) {
                fired = true
            }
        }
        
        system.update()
        assertTrue(fired)
    }

    @Test
    fun `test solid collision resolves overlap`() {
        val scene = Scene2D()
        val a = Entity2D(id = "A", type = "solid", width = 10f, height = 10f, isSolid = true)
        val b = Entity2D(id = "B", type = "solid", width = 10f, height = 10f, isSolid = true)
        
        // Initial setup - Overlapping slightly on X
        a.transform.x = 0f
        a.transform.y = 0f
        
        b.transform.x = 5f
        b.transform.y = 0f
        
        scene.addEntity(a)
        scene.addEntity(b)
        
        val system = CollisionSystem2D(scene) { _, _ -> }
        system.update()
        
        // They should be pushed apart so distance X is 10
        val dist = Math.abs(a.transform.x - b.transform.x)
        assertEquals(10f, dist, 0.1f)
    }
    
    @Test
    fun `test non-overlapping entities do not collide`() {
        val scene = Scene2D()
        val a = Entity2D(id = "A", type = "trigger", width = 10f, height = 10f, isTrigger = true)
        val b = Entity2D(id = "B", type = "trigger", width = 10f, height = 10f, isTrigger = true)
        
        a.transform.x = 0f
        a.transform.y = 0f
        
        b.transform.x = 20f
        b.transform.y = 20f
        
        scene.addEntity(a)
        scene.addEntity(b)
        
        var fired = false
        val system = CollisionSystem2D(scene) { _, _ ->
            fired = true
        }
        
        system.update()
        assertFalse(fired)
    }
}
