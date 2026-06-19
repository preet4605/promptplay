package com.promptplay.app.runtime.three

data class Entity3D(
    val id: String,
    val modelId: String,
    val position: FloatArray = floatArrayOf(0f, 0f, 0f),
    val rotation: FloatArray = floatArrayOf(0f, 0f, 0f), // Euler angles or Quaternion
    val scale: FloatArray = floatArrayOf(1f, 1f, 1f),
    val materialId: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Entity3D

        if (id != other.id) return false
        if (modelId != other.modelId) return false
        if (!position.contentEquals(other.position)) return false
        if (!rotation.contentEquals(other.rotation)) return false
        if (!scale.contentEquals(other.scale)) return false
        if (materialId != other.materialId) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + modelId.hashCode()
        result = 31 * result + position.contentHashCode()
        result = 31 * result + rotation.contentHashCode()
        result = 31 * result + scale.contentHashCode()
        result = 31 * result + (materialId?.hashCode() ?: 0)
        return result
    }
}
