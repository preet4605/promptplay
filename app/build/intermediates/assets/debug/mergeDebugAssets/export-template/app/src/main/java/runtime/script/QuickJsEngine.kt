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
    fun scale3D(entityId: String, factor: Double)
    fun setCameraTarget(entityId: String)
    fun setText(entityId: String, text: String)
    fun getScreenWidth(): Double
    fun getScreenHeight(): Double
    fun setGravity(x: Double, y: Double)
    fun applyImpulse(entityId: String, vx: Double, vy: Double)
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
    private val gameInput: com.promptplay.app.runtime.input.GameInput,
    private val particleSystem: com.promptplay.app.runtime.two.ParticleSystem? = null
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
            function scale3D(entity, factor) { if(entity) GameApi.scale3D(entity, factor); }
            function setCameraTarget(entity) { if(entity) GameApi.setCameraTarget(entity); }
            function setText(entity, text) { if(entity) GameApi.setText(entity, text); }
            function getScreenWidth() { return GameApi.getScreenWidth(); }
            function getScreenHeight() { return GameApi.getScreenHeight(); }
            function setGravity(x, y) { GameApi.setGravity(x, y); }
            function applyImpulse(entity, vx, vy) { if(entity) GameApi.applyImpulse(entity, vx, vy); }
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
        val colorInt = try { android.graphics.Color.parseColor(colorHex) } catch (e: Exception) { android.graphics.Color.WHITE }
        val composeColor = androidx.compose.ui.graphics.Color(colorInt)
        particleSystem?.emit(x, y, 0f, -50f, 1f, composeColor, 5f, count)
    }

    override fun setText(entityId: String, text: String) {
        val ent = scene.findEntity(entityId) ?: return
        ent.text = text
    }

    override fun logError(msg: String) {
        println("JS ERROR: $msg")
    }

    override fun scale3D(entityId: String, factor: Double) {}
    override fun setCameraTarget(entityId: String) {}

    override fun getScreenWidth(): Double = scene.screenWidth.toDouble()
    override fun getScreenHeight(): Double = scene.screenHeight.toDouble()
    
    override fun setGravity(x: Double, y: Double) {
        scene.gravityX = x.toFloat()
        scene.gravityY = y.toFloat()
    }
    
    override fun applyImpulse(entityId: String, vx: Double, vy: Double) {
        val ent = scene.findEntity(entityId) ?: return
        ent.velocityX += vx.toFloat()
        ent.velocityY += vy.toFloat()
    }
}
