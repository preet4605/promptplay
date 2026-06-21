package com.promptplay.app.domain.planner

import com.promptplay.app.domain.model.GameDesignSession

object DesignPromptBuilder {
    fun buildNextStagePrompt(session: GameDesignSession, nextStageName: String): String {
        val theme = session.gamePlan?.theme ?: "Default Theme"
        
        val previousChoices = session.choices.mapNotNull { choice ->
            val stage = session.stages.find { it.name == choice.stageName }
            val variant = stage?.variants?.find { it.id == choice.variantId }
            if (variant != null) {
                "- ${choice.stageName}: ${variant.name} (${variant.prompt})"
            } else {
                null
            }
        }.joinToString("\n")
        
        // Extract the style from the character_design choice to act as the visual anchor
        val characterChoice = session.choices.find { it.stageName == "character_design" }
        val characterVariant = characterChoice?.let { choice ->
            session.stages.flatMap { it.variants }.find { it.id == choice.variantId }
        }
        val style = characterVariant?.prompt ?: "consistent game art style"

        if (nextStageName == "audio_design") {
            return """
                The user is building a game with this theme: $theme.
                Previous choices:
                $previousChoices
                
                Now generate 4 variants for the $nextStageName (Sound Effects / Background Music).
                Focus on describing Foley, soundscapes, or musical tones suitable for Freesound.org search queries.
                DO NOT use visual style or image generation prompts. The prompts should be short, descriptive audio search terms (e.g., "retro 8-bit jump sound", "dark ambient space hum", "laser blaster pew").
                Output ONLY valid JSON with the same structure as before.
            """.trimIndent()
        }

        return """
            The user is building a game with this theme: $theme.
            Previous choices:
            $previousChoices
            
            Now generate 4 variants for the $nextStageName.
            All variants must use the SAME style: $style.
            
            CRITICAL RULES FOR IMAGE PROMPTS:
            - The image prompts MUST be for raw, playable IN-GAME ASSETS (e.g., a cohesive background landscape, an isolated enemy sprite, an obstacle).
            - ABSOLUTELY NO "Game UI", "Mockups", "Collages", "HUDs", or multiple panels.
            - The asset must be a single cohesive scene or sprite with NO text, NO borders, and NO UI overlays.
            
            Output ONLY valid JSON with the same structure as before.
        """.trimIndent()
    }

    fun buildScriptGenerationPrompt(session: GameDesignSession): String {
        val theme = session.gamePlan?.theme ?: "Default Theme"
        val genre = session.gamePlan?.genre ?: "Arcade"
        val mode = session.gamePlan?.mode?.name ?: "2D"
        val description = session.gamePlan?.description ?: ""
        
        val entities = session.choices.mapNotNull { choice ->
            val stage = session.stages.find { it.name == choice.stageName }
            val variant = stage?.variants?.find { it.id == choice.variantId }
            if (variant != null) {
                "- ${choice.stageName} (Asset ID: ${variant.id}): ${variant.name}"
            } else {
                null
            }
        }.joinToString("\n")

        return """
            You are an expert game developer. Write the JavaScript logic for a $mode $genre game with the theme "$theme".
            Description: $description
            
            CRITICAL CONTEXT & ABSOLUTE RULES:
            - The screen dimensions are 800x600.
            - THE ONLY ALLOWED ENTITY IDs ARE EXACTLY: "player", "background", "obstacle_1", "item_1".
            - DO NOT USE ANY OTHER ENTITY IDs (like "bird", "enemy", "coin"). 
            - IF YOU USE AN ID THAT IS NOT IN THAT LIST, THE GAME WILL CRASH.
            
            Available Entities/Assets from User Choices:
            $entities
            
            ENGINE & GAMEPLAY BEST PRACTICES:
            - Movement: Use `dt` (delta time) for all movement calculations to ensure smooth frame-rate independent motion (e.g. `x += speed * dt`).
            - 2D Platformers: Implement "coyote time" (allow jumps briefly after walking off an edge) and jump buffering (register jump inputs just before landing).
            - 2D Physics: Use simple bounding boxes. Don't make the math overly complex.
            - 3D Games: Use simple primitive math (spheres, boxes) for logic.
            - Camera/Following: If following an entity, use simple linear interpolation (Lerp) to make it smooth, rather than snapping rigidly.
            - Algorithmic Art & Juiciness: Create a sense of organic emergence! Add screen shake on impact, or use math (sine waves, lerping) along with `spawnParticles` to create beautiful, procedural computational art effects in the background.
            
            You have a QuickJS engine with the following bound functions:
            function findEntity(id) // returns id if exists
            function move(entityId, dx, dy)
            function setPosition(entityId, x, y)
            function getEntityX(entityId) // returns float x position
            function getEntityY(entityId) // returns float y position
            function setRotation(entityId, angle)
            function setScale(entityId, scale)
            function spawn(templateId, x, y, width, height, assetId) // returns new id
            function destroy(entityId)
            function setText(entityId, text)
            function isTouchPressed() // returns boolean
            function isButtonPressed(name) // returns boolean
            function getJoystickInput() // returns {x: float, y: float} -> USE THIS FOR MOVEMENT
            function playSound(name)
            function spawnParticles(x, y, colorHex, count)
            function logError(msg)
            
            // 3D bindings (if 3D mode)
            function findEntity3D(id)
            function move3D(entityId, dx, dy, dz)
            function setPosition3D(entityId, x, y, z)
            function rotate3D(entityId, x, y, z)
            function scale3D(entityId, factor)
            function setCameraTarget(entityId)
            
            // Events
            function onCollision(callback) // callback takes (entityA_id, entityB_id) -> USE THIS FOR GAMEPLAY EVENTS
            
            FEW-SHOT SKELETON (Working Game Loop Example):
            // Init variables OUTSIDE update loop so they persist
            let score = 0;
            let playerSpeed = 200;
            let obstacleSpeed = 100;
            
            // Setup events
            onCollision(function(a, b) {
                if ((a === "player" && b === "item_1") || (b === "player" && a === "item_1")) {
                    score++;
                    destroy("item_1");
                    playSound("coin");
                }
            });
            
            // Required global update function
            function update(dt) {
                let input = getJoystickInput();
                move("player", input.x * playerSpeed * dt, input.y * playerSpeed * dt);
                
                let obsX = getEntityX("obstacle_1");
                if (obsX !== null) {
                    obsX -= obstacleSpeed * dt;
                    if (obsX < 0) obsX = 800;
                    setPosition("obstacle_1", obsX, getEntityY("obstacle_1"));
                }
                
                setText("player", "Score: " + score);
            }
            
            SELF-CRITIQUE / CONSTITUTIONAL AI REVIEW:
            Before finalizing your response, review your code against these rules:
            1. Does `function update(dt)` exist globally?
            2. MANDATORY CHECK: Did you use ONLY the exact entity IDs ("player", "background", "obstacle_1", "item_1")? Look at your `move()` and `onCollision` calls. If you used "bird", "enemy", or anything else, YOU MUST FIX IT to use "player" or "obstacle_1".
            3. Are you using `getJoystickInput()` for movement and `onCollision` for events?
            4. Did you declare state variables (e.g. tracking positions) OUTSIDE the update loop so they don't reset every frame?
            If any answer is no, you MUST rewrite your code to comply.
            
            You MUST provide a single global `function update(dt)` which will be called every frame with delta time.
            
            Output ONLY raw, complete JavaScript code. Do not wrap in markdown fences. No explanations.
        """.trimIndent()
    }
}
