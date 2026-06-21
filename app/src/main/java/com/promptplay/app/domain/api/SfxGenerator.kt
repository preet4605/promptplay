package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.GeneratedAsset

interface SfxGenerator {
    suspend fun generateSfx(prompt: String): Result<GeneratedAsset>
}
