package com.promptplay.app.runtime.input

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

data class JoystickState(
    val normalizedX: Float = 0f,
    val normalizedY: Float = 0f
)

class GameInput {
    private val _joystickState = MutableStateFlow(JoystickState())
    val joystickState: StateFlow<JoystickState> = _joystickState.asStateFlow()

    private val buttonStates = ConcurrentHashMap<String, Boolean>()
    
    var isTouchPressed: Boolean = false
        private set
        
    var touchX: Float = 0f
        private set
        
    var touchY: Float = 0f
        private set

    fun updateJoystick(x: Float, y: Float) {
        // Apply dead zone logic if needed, already normalized assumed [-1, 1]
        val deadZone = 0.1f
        val finalX = if (Math.abs(x) < deadZone) 0f else x
        val finalY = if (Math.abs(y) < deadZone) 0f else y
        
        _joystickState.update { it.copy(normalizedX = finalX, normalizedY = finalY) }
    }

    fun setButtonPressed(name: String, isPressed: Boolean) {
        buttonStates[name] = isPressed
    }

    fun isButtonPressed(name: String): Boolean {
        return buttonStates[name] ?: false
    }

    fun setTouchState(isPressed: Boolean, x: Float, y: Float) {
        isTouchPressed = isPressed
        if (isPressed) {
            touchX = x
            touchY = y
        }
    }
}
