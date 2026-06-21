package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.GeneratedAsset
import com.promptplay.app.domain.model.Variant

enum class ImageQuality {
    PREVIEW,
    HIGH
}

/**
 * Interface for generating image assets.
 */
interface ImageGenerator {
    /**
     * Generates a batch of image assets based on the provided variants.
     * @param variants A list of variants containing prompts and seeds.
     * @param quality The quality of the generated images.
     * @return A Result containing a list of GeneratedAsset if successful.
     */
    suspend fun generate(variants: List<Variant>, quality: ImageQuality = ImageQuality.PREVIEW): Result<List<GeneratedAsset>>

    /**
     * Generates a single image asset based on a prompt.
     * @param prompt The image prompt description.
     * @param seed The random seed for the generation, default is 0.
     * @param quality The quality of the generated image.
     * @param id The id to use for the generated asset.
     * @return A Result containing a single GeneratedAsset if successful.
     */
    suspend fun generateSingle(prompt: String, seed: Int = 0, quality: ImageQuality = ImageQuality.PREVIEW, id: String? = null): Result<GeneratedAsset>
}
