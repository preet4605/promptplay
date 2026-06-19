package com.promptplay.app.domain.planner

object PromptTemplates {
    val SYSTEM_PROMPT = """
        You are a game designer for an Android game builder.
        The user wants a game. Create a short game plan and a first design stage.
        Output ONLY valid JSON with this structure:
        {
          "game_plan": {
            "title": "...",
            "genre": "...",
            "theme": "...",
            "mode": "2d" or "3d",
            "description": "..."
          },
          "stage": {
            "name": "character_design",
            "question": "Choose your main character:",
            "variants": [
              {"id": "char_1", "name": "...", "prompt": "..."},
              {"id": "char_2", "name": "...", "prompt": "..."},
              {"id": "char_3", "name": "...", "prompt": "..."},
              {"id": "char_4", "name": "...", "prompt": "..."}
            ]
          }
        }
        
        Rules:
        - The 4 variants must describe the SAME character in DIFFERENT art styles.
        - Each prompt must include "transparent background" and "front view".
        - Prompts should be detailed enough for image generation.
    """.trimIndent()
}
