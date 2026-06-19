package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.GameManifest

/**
 * Represents the current state of the game runtime.
 * @property isRunning Whether the game is currently executing.
 * @property fps The current frames per second.
 * @property entityCount The number of active entities in the game.
 * @property lastError An optional error message if the runtime encountered an issue.
 */
data class RuntimeState(
    val isRunning: Boolean,
    val fps: Int,
    val entityCount: Int,
    val lastError: String? = null
)

/**
 * Interface for the core game engine runtime that executes a [GameManifest].
 */
interface GameRuntime {
    /**
     * Loads a game manifest into the runtime.
     * @param manifest The game configuration and asset list.
     */
    fun load(manifest: GameManifest)

    /**
     * Starts the game loop.
     */
    fun start()

    /**
     * Pauses the game loop.
     */
    fun pause()

    /**
     * Resumes the game loop if it was paused.
     */
    fun resume()

    /**
     * Stops the game loop and cleans up resources.
     */
    fun stop()

    /**
     * Provides touch input to the game.
     * @param x The horizontal coordinate of the touch.
     * @param y The vertical coordinate of the touch.
     * @param pressed Whether the touch is currently pressed.
     */
    fun setTouchInput(x: Float, y: Float, pressed: Boolean)

    /**
     * Provides virtual joystick input to the game.
     * @param x The horizontal axis value (typically -1.0 to 1.0).
     * @param y The vertical axis value (typically -1.0 to 1.0).
     */
    fun setJoystickInput(x: Float, y: Float)

    /**
     * Retrieves the current state of the runtime.
     * @return The [RuntimeState] containing fps, execution status, etc.
     */
    fun getState(): RuntimeState
}
