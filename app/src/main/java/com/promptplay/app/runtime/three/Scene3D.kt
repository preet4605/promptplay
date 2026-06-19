package com.promptplay.app.runtime.three

data class Scene3D(
    val id: String = "default_scene",
    val entities: List<Entity3D> = emptyList(),
    val camera: Camera3D = Camera3D(),
    val skyboxColor: FloatArray = floatArrayOf(0f, 0f, 0f, 1f),
    val ambientIntensity: Float = 30000.0f,
    val directionalLightDirection: FloatArray = floatArrayOf(0f, -1f, 0f),
    val directionalLightColor: FloatArray = floatArrayOf(1f, 1f, 1f),
    val directionalLightIntensity: Float = 100000.0f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Scene3D

        if (id != other.id) return false
        if (entities != other.entities) return false
        if (camera != other.camera) return false
        if (!skyboxColor.contentEquals(other.skyboxColor)) return false
        if (ambientIntensity != other.ambientIntensity) return false
        if (!directionalLightDirection.contentEquals(other.directionalLightDirection)) return false
        if (!directionalLightColor.contentEquals(other.directionalLightColor)) return false
        if (directionalLightIntensity != other.directionalLightIntensity) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + entities.hashCode()
        result = 31 * result + camera.hashCode()
        result = 31 * result + skyboxColor.contentHashCode()
        result = 31 * result + ambientIntensity.hashCode()
        result = 31 * result + directionalLightDirection.contentHashCode()
        result = 31 * result + directionalLightColor.contentHashCode()
        result = 31 * result + directionalLightIntensity.hashCode()
        return result
    }
}
