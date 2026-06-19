package com.promptplay.app.runtime.two

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class TemplateLoadTest {

    @Test
    fun `test template loading`() {
        // Since we are running in standard JVM unit tests, we simulate the asset loading
        // For a real context test we would use instrumentation, but we can verify JSON structure parsing here.
        val jsonStr = """
        {
          "version": 1,
          "game": {
            "title": "Flappy Template",
            "genre": "Arcade",
            "theme": "Minimalist",
            "mode": "MODE_2D"
          },
          "assets": [],
          "entities": [],
          "scripts": []
        }
        """.trimIndent()
        
        val format = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val manifest = format.decodeFromString<com.promptplay.app.domain.model.GameManifest>(jsonStr)
        
        assertEquals("Flappy Template", manifest.game.title)
    }
}
