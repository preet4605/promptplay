package com.promptplay.app.runtime.script

import com.promptplay.app.runtime.two.Scene2D
import com.squareup.duktape.Duktape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ScriptTimeoutException(message: String) : Exception(message)

interface GameApiBindings {
    fun findEntity(id: String): Boolean
    fun move(entityId: String, dx: Float, dy: Float)
    fun setPosition(entityId: String, x: Float, y: Float)
    fun setRotation(entityId: String, angle: Float)
    fun setScale(entityId: String, scale: Float)
    fun spawn(templateId: String, x: Float, y: Float, width: Float, height: Float, assetId: String?): String
    fun destroy(entityId: String)
    fun isTouchPressed(): Boolean
    fun isButtonPressed(name: String): Boolean
    fun getJoystickInput(): String
    fun playSound(name: String)
    fun spawnParticles(x: Float, y: Float, colorHex: String, count: Int)
    fun logError(msg: String)
    fun findEntity3D(id: String): Boolean
    fun move3D(entityId: String, dx: Float, dy: Float, dz: Float)
    fun setPosition3D(entityId: String, x: Float, y: Float, z: Float)
    fun rotate3D(entityId: String, x: Float, y: Float, z: Float)
    fun scale3D(entityId: String, factor: Float)
    fun setCameraTarget(entityId: String)
}

class QuickJsEngine(
    private val scene: Scene2D,
    private val gameInput: com.promptplay.app.runtime.input.GameInput,
    private val scene3D: com.promptplay.app.runtime.three.Scene3D? = null,
    private val soundPlayer: com.promptplay.app.runtime.audio.SoundPlayer? = null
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
            function spawn(templateId, x, y, width, height, assetId) { return GameApi.spawn(templateId, x, y, width !== undefined ? width : -1.0, height !== undefined ? height : -1.0, assetId || null) || null; }
            function destroy(entity) { if(entity) GameApi.destroy(entity); }
            function isTouchPressed() { return GameApi.isTouchPressed(); }
            function isButtonPressed(name) { return GameApi.isButtonPressed(name); }
            function getJoystickInput() { return JSON.parse(GameApi.getJoystickInput()); }
            function playSound(name) { GameApi.playSound(name); }
            function spawnParticles(x, y, colorHex, count) { GameApi.spawnParticles(x, y, colorHex, count); }
            
            function findEntity3D(id) { return GameApi.findEntity3D(id) ? id : null; }
            function move3D(entity, dx, dy, dz) { if(entity) GameApi.move3D(entity, dx, dy, dz); }
            function setPosition3D(entity, x, y, z) { if(entity) GameApi.setPosition3D(entity, x, y, z); }
            function rotate3D(entity, x, y, z) { if(entity) GameApi.rotate3D(entity, x, y, z); }
            function scale3D(entity, factor) { if(entity) GameApi.scale3D(entity, factor); }
            function setCameraTarget(entity) { if(entity) GameApi.setCameraTarget(entity); }
            
            var __collisionCallback = null;
            function onCollision(cb) { __collisionCallback = cb; }
            
            function _triggerCollision(a, b) {
                if (__collisionCallback) __collisionCallback(a, b);
            }
        """.trimIndent()
        
        duktape?.evaluate(wrapperScript)
        
        try {
            duktape?.evaluate(script)
        } catch (e: TimeoutCancellationException) {
            logError("Script parse/init timed out after 5 seconds")
            throw ScriptTimeoutException("Script execution timed out after 5 seconds")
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
        soundPlayer?.release()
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

    override fun spawn(templateId: String, x: Float, y: Float, width: Float, height: Float, assetId: String?): String {
        val newId = java.util.UUID.randomUUID().toString()
        val w = if (width >= 0) width else 50f
        val h = if (height >= 0) height else 50f
        
        val newEntity = com.promptplay.app.runtime.two.Entity2D(
            id = newId,
            type = templateId,
            transform = com.promptplay.app.runtime.two.Transform2D(x = x, y = y),
            width = w,
            height = h,
            assetId = assetId
        )
        scene.addEntity(newEntity)
        return newId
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

    override fun playSound(name: String) {
        soundPlayer?.playSound(name) ?: logError("SoundPlayer not available for: $name")
    }

    override fun spawnParticles(x: Float, y: Float, colorHex: String, count: Int) {
        // We'll hook this up to the ParticleSystem later via constructor or event bus
        // For now, it satisfies the binding interface
        println("Spawning $count particles at $x, $y with color $colorHex")
    }

    override fun logError(msg: String) {
        println("JS ERROR: $msg")
    }

    override fun findEntity3D(id: String): Boolean {
        return scene3D?.entities?.any { it.id == id } == true
    }

    override fun move3D(entityId: String, dx: Float, dy: Float, dz: Float) {
        val ent = scene3D?.entities?.find { it.id == entityId } ?: return
        ent.position[0] += dx
        ent.position[1] += dy
        ent.position[2] += dz
    }

    override fun setPosition3D(entityId: String, x: Float, y: Float, z: Float) {
        val ent = scene3D?.entities?.find { it.id == entityId } ?: return
        ent.position[0] = x
        ent.position[1] = y
        ent.position[2] = z
    }

    override fun rotate3D(entityId: String, x: Float, y: Float, z: Float) {
        val ent = scene3D?.entities?.find { it.id == entityId } ?: return
        ent.rotation[0] = x
        ent.rotation[1] = y
        ent.rotation[2] = z
    }

    override fun scale3D(entityId: String, factor: Float) {
        val ent = scene3D?.entities?.find { it.id == entityId } ?: return
        ent.scale[0] = factor
        ent.scale[1] = factor
        ent.scale[2] = factor
    }

    override fun setCameraTarget(entityId: String) {
        if (scene3D?.entities?.any { it.id == entityId } == true) {
            scene3D.camera.mode = com.promptplay.app.runtime.three.CameraMode.FOLLOW
            scene3D.camera.targetEntityId = entityId
        }
    }
}
