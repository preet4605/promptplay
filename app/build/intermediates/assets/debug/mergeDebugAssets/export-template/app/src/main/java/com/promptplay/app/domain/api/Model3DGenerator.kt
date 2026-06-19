package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.GeneratedAsset

/**
 * Interface for generating 3D models.
 */
interface Model3DGenerator {
    /**
     * Generates a 3D model asset based on a reference image.
     * @param imagePath The local path or URL to the source image.
     * @return A Result containing the generated 3D asset if successful.
     */
    suspend fun generateFromImage(imagePath: String): Result<GeneratedAsset>
}
