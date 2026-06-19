package com.promptplay.app.runtime.three

enum class CameraMode {
    ORBIT,
    FOLLOW,
    FREE
}

data class Camera3D(
    var mode: CameraMode = CameraMode.ORBIT,
    var position: FloatArray = floatArrayOf(0f, 5f, 10f),
    var target: FloatArray = floatArrayOf(0f, 0f, 0f),
    var up: FloatArray = floatArrayOf(0f, 1f, 0f),
    var fov: Double = 45.0,
    var near: Double = 0.1,
    var far: Double = 1000.0,
    var targetEntityId: String? = null // For FOLLOW mode
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Camera3D

        if (mode != other.mode) return false
        if (!position.contentEquals(other.position)) return false
        if (!target.contentEquals(other.target)) return false
        if (!up.contentEquals(other.up)) return false
        if (fov != other.fov) return false
        if (near != other.near) return false
        if (far != other.far) return false
        if (targetEntityId != other.targetEntityId) return false

        return true
    }

    override fun hashCode(): Int {
        var result = mode.hashCode()
        result = 31 * result + position.contentHashCode()
        result = 31 * result + target.contentHashCode()
        result = 31 * result + up.contentHashCode()
        result = 31 * result + fov.hashCode()
        result = 31 * result + near.hashCode()
        result = 31 * result + far.hashCode()
        result = 31 * result + (targetEntityId?.hashCode() ?: 0)
        return result
    }
}
