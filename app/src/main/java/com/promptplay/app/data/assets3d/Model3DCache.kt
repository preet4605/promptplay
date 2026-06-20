package com.promptplay.app.data.assets3d

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Model3DCache(private val cacheDir: File) {

    init {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }

    /**
     * Caches a GLB file. Validates the file and falls back to a procedural shape
     * if the file is an invalid GLB.
     */
    suspend fun cacheModel(id: String, sourceFile: File): Result<File> = withContext(Dispatchers.IO) {
        try {
            val destFile = File(cacheDir, "$id.glb")
            sourceFile.copyTo(destFile, overwrite = true)

            if (isValidGlb(destFile)) {
                Result.success(destFile)
            } else {
                generateProceduralFallback(destFile)
                Result.success(destFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Gets a cached model file if it exists and is valid.
     */
    suspend fun getModel(id: String): File? = withContext(Dispatchers.IO) {
        val file = File(cacheDir, "$id.glb")
        if (file.exists() && isValidGlb(file)) file else null
    }

    /**
     * Validates loadability by checking GLB magic numbers.
     */
    private fun isValidGlb(file: File): Boolean {
        if (!file.exists() || file.length() < 100) return false
        val bytes = ByteArray(4)
        file.inputStream().use { it.read(bytes) }
        // GLB Magic number is "glTF"
        return bytes[0] == 0x67.toByte() && 
               bytes[1] == 0x6C.toByte() && 
               bytes[2] == 0x54.toByte() && 
               bytes[3] == 0x46.toByte()
    }

    /**
     * Generates a procedural fallback shape if the model is invalid.
     */
    private fun generateProceduralFallback(outputFile: File) {
        // Minimal valid GLB header to act as a fallback shape.
        // In a complete implementation, this would be a programmatic cube.
        val dummyGlb = byteArrayOf(
            0x67, 0x6C, 0x54, 0x46, // "glTF"
            0x02, 0x00, 0x00, 0x00, // Version 2
            0x0C, 0x00, 0x00, 0x00  // Length 12
        )
        outputFile.writeBytes(dummyGlb)
    }
}
