package com.promptplay.app.runtime.script

import com.promptplay.app.runtime.two.Scene2D
import com.squareup.duktape.Duktape
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface GameApiBindings {
    fun findEntity(id: String): Boolean
    fun move(entityId: String, dx: Float, dy: Float)
    fun setPosition(entityId: String, x: Float, y: Float)
    fun setRotation(entityId: String, angle: Float)
    fun setScale(entityId: String, scale: Float)
    fun spawn(templateId: String, x: Float, y: Float)
    fun destroy(entityId: String)
    fun isTouchPressed(): Boolean
    fun isButtonPressed(name: String): Boolean
    fun getJoystickInput(): String
    fun playSound(name: String)
    fun spawnParticles(x: Float, y: Float, colorHex: String, count: Int)
    fun logError(msg: String)
}

class QuickJsEngine(
    private val scene: Scene2D,
    private val gameInput: com.promptplay.app.runtime.input.GameInput
) : GameApiBindings {
    
    private var duktape: Duktape? = null
    var onCollisionCallback: ((String, String) -> Unit)? = null

    fun start(script: String) {
        duktape = Duktape.create()
        
        // Bind the API
        duktape?.set("GameApi", GameApiBindings::class.java, this)
        
        // Wrap the JS API to match Prompt 25 requirements
        val wrapperScript = """
            function findEntity(id) { return GameApi.findEntity(id) ? id : null; }
            function move(entity, dx, dy) { if(entity) GameApi.move(entity, dx, dy); }
            function setPosition(entity, x, y) { if(entity) GameApi.setPosition(entity, x, y); }
            function setRotation(entity, angle) { if(entity) GameApi.setRotation(entity, angle); }
            function setScale(entity, scale) { if(entity) GameApi.setScale(entity, scale); }
            function spawn(templateId, x, y) { GameApi.spawn(templateId, x, y); }
            function destroy(entity) { if(entity) GameApi.destroy(entity); }
            function isTouchPressed() { return GameApi.isTouchPressed(); }
            function isButtonPressed(name) { return GameApi.isButtonPressed(name); }
            function getJoystickInput() { return JSON.parse(GameApi.getJoystickInput()); }
            function playSound(name) { GameApi.playSound(name); }
            function spawnParticles(x, y, colorHex, count) { GameApi.spawnParticles(x, y, colorHex, count); }
            
            var __collisionCallback = null;
            function onCollision(cb) { __collisionCallback = cb; }
            
            function _triggerCollision(a, b) {
                if (__collisionCallback) __collisionCallback(a, b);
            }
        """.trimIndent()
        
        duktape?.evaluate(wrapperScript)
        
        try {
            duktape?.evaluate(script)
        } catch (e: Exception) {
            logError("Script parse error: \${e.message}")
        }
    }

    fun update(dt: Float) {
        try {
            duktape?.evaluate("if (typeof update === 'function') { update($dt); }")
        } catch (e: Exception) {
            logError("Script update error: \${e.message}")
        }
    }
    
    fun triggerCollision(entityA: String, entityB: String) {
        try {
            duktape?.evaluate("_triggerCollision('$entityA', '$entityB');")
        } catch (e: Exception) {
            logError("Collision callback error: \${e.message}")
        }
    }

    fun stop() {
        duktape?.close()
        duktape = null
    }

    // --- GameApiBindings Implementation ---

    override fun findEntity(id: String): Boolean {
        return scene.findEntity(id) != null
    }

    override fun move(entityId: String, dx: Float, dy: Float) {
        val ent = scene.findEntity(entityId) ?: return
        ent.transform.x += dx
        ent.transform.y += dy
    }

    override fun setPosition(entityId: String, x: Float, y: Float) {
        val ent = scene.findEntity(entityId) ?: return
        ent.transform.x = x
        ent.transform.y = y
    }

    override fun setRotation(entityId: String, angle: Float) {
        val ent = scene.findEntity(entityId) ?: return
        ent.transform.rotation = angle
    }

    override fun setScale(entityId: String, scale: Float) {
        val ent = scene.findEntity(entityId) ?: return
        ent.transform.scale = scale
    }

    override fun spawn(templateId: String, x: Float, y: Float) {
        // Simple stub for now. Needs template system.
    }

    override fun destroy(entityId: String) {
        scene.removeEntity(entityId)
    }

    override fun isTouchPressed(): Boolean = gameInput.isTouchPressed
    override fun isButtonPressed(name: String): Boolean = gameInput.isButtonPressed(name)
    
    override fun getJoystickInput(): String {
        val state = gameInput.joystickState.value
        return Json.encodeToString(mapOf("x" to state.normalizedX, "y" to state.normalizedY))
    }

    override fun playSound(name: String) {} // Stub

    override fun spawnParticles(x: Float, y: Float, colorHex: String, count: Int) {
        // We'll hook this up to the ParticleSystem later via constructor or event bus
        // For now, it satisfies the binding interface
        println("Spawning $count particles at $x, $y with color $colorHex")
    }

    override fun logError(msg: String) {
        println("JS ERROR: $msg")
    }
}
