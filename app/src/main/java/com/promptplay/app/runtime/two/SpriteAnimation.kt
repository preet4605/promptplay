package com.promptplay.app.runtime.two

data class AnimationState(
    val name: String,
    val frames: List<Int>,
    val fps: Float,
    val loop: Boolean = true
)

class SpriteAnimation(
    val columns: Int,
    val rows: Int,
    val states: Map<String, AnimationState>
) {
    var currentStateName: String? = null
        private set
        
    var currentFrameIndex: Int = 0
        private set
        
    private var elapsedTime: Float = 0f
    private var isFinished: Boolean = false

    fun play(stateName: String, forceRestart: Boolean = false) {
        if (currentStateName == stateName && !forceRestart) return
        val state = states[stateName] ?: return
        
        currentStateName = stateName
        currentFrameIndex = 0
        elapsedTime = 0f
        isFinished = false
    }

    fun update(dt: Float) {
        if (isFinished) return
        val stateName = currentStateName ?: return
        val state = states[stateName] ?: return
        
        if (state.frames.isEmpty()) return
        
        elapsedTime += dt
        val timePerFrame = 1f / state.fps
        
        if (elapsedTime >= timePerFrame) {
            val framesToAdvance = (elapsedTime / timePerFrame).toInt()
            elapsedTime %= timePerFrame
            
            currentFrameIndex += framesToAdvance
            
            if (currentFrameIndex >= state.frames.size) {
                if (state.loop) {
                    currentFrameIndex %= state.frames.size
                } else {
                    currentFrameIndex = state.frames.size - 1
                    isFinished = true
                }
            }
        }
    }

    fun getCurrentFrame(): Int {
        val stateName = currentStateName ?: return 0
        val state = states[stateName] ?: return 0
        if (state.frames.isEmpty()) return 0
        
        return state.frames[currentFrameIndex]
    }
    
    fun getUVs(frame: Int): FloatArray {
        val col = frame % columns
        val row = frame / columns
        
        val u = col.toFloat() / columns
        val v = row.toFloat() / rows
        val u2 = (col + 1).toFloat() / columns
        val v2 = (row + 1).toFloat() / rows
        
        return floatArrayOf(u, v, u2, v2)
    }
}
