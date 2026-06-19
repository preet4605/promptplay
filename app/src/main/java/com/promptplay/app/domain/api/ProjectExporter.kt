package com.promptplay.app.domain.api

import com.promptplay.app.domain.model.ExportedProject
import com.promptplay.app.domain.model.GameDesignSession

/**
 * Interface responsible for exporting a completed game session into a shareable or playable format.
 */
interface ProjectExporter {
    /**
     * Exports a game project based on the design session.
     * @param session The game design session containing the assets and structure.
     * @return A Result containing the [ExportedProject] details if successful.
     */
    suspend fun export(session: GameDesignSession): Result<ExportedProject>
}
