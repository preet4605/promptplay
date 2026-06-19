package com.promptplay.app.runtime.two

class Camera2D(
    var x: Float = 0f,
    var y: Float = 0f,
    var zoom: Float = 1f,
    var viewportWidth: Float = 0f,
    var viewportHeight: Float = 0f
) {
    var boundsMinX: Float? = null
    var boundsMaxX: Float? = null
    var boundsMinY: Float? = null
    var boundsMaxY: Float? = null

    fun follow(targetX: Float, targetY: Float, smooth: Float = 0.1f) {
        // Center the camera on the target
        val desiredX = targetX - (viewportWidth / 2f) / zoom
        val desiredY = targetY - (viewportHeight / 2f) / zoom

        x += (desiredX - x) * smooth
        y += (desiredY - y) * smooth

        // Apply bounds
        boundsMinX?.let { if (x < it) x = it }
        boundsMaxX?.let { if (x > it) x = it }
        boundsMinY?.let { if (y < it) y = it }
        boundsMaxY?.let { if (y > it) y = it }
    }
    
    fun getParallaxOffset(layerDepth: Float): FloatArray {
        // Returns x,y offset for background layer rendering
        // LayerDepth 0.0 is background (moves slow), 1.0 is foreground
        val px = x * layerDepth
        val py = y * layerDepth
        return floatArrayOf(px, py)
    }
}
