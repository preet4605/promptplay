package com.promptplay.app.runtime.two

import com.promptplay.app.domain.model.EntityData
import com.promptplay.app.domain.model.GameManifest

data class Transform2D(
    var x: Float = 0f,
    var y: Float = 0f,
    var rotation: Float = 0f,
    var scale: Float = 1f
)

class Entity2D(
    val id: String,
    val type: String,
    val transform: Transform2D = Transform2D(),
    var width: Float = 0f,
    var height: Float = 0f,
    var isVisible: Boolean = true,
    var isSolid: Boolean = false,
    var isTrigger: Boolean = false,
    var assetId: String? = null,
    var text: String? = null,
    val tags: MutableSet<String> = mutableSetOf(),
    var parent: Entity2D? = null,
    val children: MutableList<Entity2D> = mutableListOf(),
    var velocityX: Float = 0f,
    var velocityY: Float = 0f
) {
    fun addChild(child: Entity2D) {
        child.parent = this
        children.add(child)
    }

    // Computes world transform by accumulating parent transforms
    fun getWorldTransform(): Transform2D {
        var curr = this
        var wx = 0f
        var wy = 0f
        var wr = 0f
        var ws = 1f

        val visited = HashSet<String>()
        while (true) {
            if (!visited.add(curr.id)) {
                break
            }
            // Very simplified: this assumes parent scale and rotation don't deeply complexify translation for now
            wx += curr.transform.x
            wy += curr.transform.y
            wr += curr.transform.rotation
            ws *= curr.transform.scale

            curr = curr.parent ?: break
        }

        return Transform2D(wx, wy, wr, ws)
    }
}
