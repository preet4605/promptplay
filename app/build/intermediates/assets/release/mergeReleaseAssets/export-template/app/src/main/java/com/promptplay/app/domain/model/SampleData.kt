package com.promptplay.app.domain.model

object SampleData {
    val gamePlan = GamePlan(
        title = "Neon Jumper",
        genre = "Platformer",
        theme = "Cyberpunk",
        mode = GameMode.MODE_2D,
        description = "A fast-paced jumping game in a neon-lit city."
    )

    val variant = Variant(
        id = "v-1",
        name = "Neon Cyan",
        prompt = "Cyan glowing hero character",
        seed = 42
    )

    val designStage = DesignStage(
        name = "Main Character",
        question = "What should the main character look like?",
        variants = listOf(variant)
    )

    val choice = Choice(
        stageName = "Main Character",
        variantId = "v-1",
        variantName = "Neon Cyan"
    )

    val generatedAsset = GeneratedAsset(
        id = "asset-1",
        type = AssetType.IMAGE,
        localPath = "file:///local/path/to/asset.png",
        sourceUrl = "https://example.com/asset.png",
        prompt = "Cyan glowing hero character"
    )

    val gameDesignSession = GameDesignSession(
        gamePlan = gamePlan,
        currentStageIndex = 0,
        stages = listOf(designStage),
        choices = listOf(choice),
        generatedAssets = mapOf("Main Character" to listOf(generatedAsset))
    )

    val assetRef = AssetRef(
        id = "asset-1",
        type = AssetType.IMAGE,
        src = "assets/asset.png"
    )

    val entityData = EntityData(
        id = "entity-1",
        type = "sprite",
        x = 100f,
        y = 200f,
        z = 0f,
        width = 64f,
        height = 64f,
        rotation = 0f,
        scale = 1f,
        assetId = "asset-1"
    )

    val gameInfo = GameInfo(
        title = "Neon Jumper",
        genre = "Platformer",
        theme = "Cyberpunk",
        mode = GameMode.MODE_2D,
        width = 1280,
        height = 720,
        orientation = "landscape"
    )

    val gameManifest = GameManifest(
        version = 1,
        game = gameInfo,
        assets = listOf(assetRef),
        entities = listOf(entityData),
        scripts = listOf("main.js")
    )

    val providerConfig = ProviderConfig(
        name = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        model = "gpt-4o",
        needsKey = true,
        isImageProvider = false,
        isLlmProvider = true,
        is3DProvider = false
    )

    val chatMessage = ChatMessage(
        role = "user",
        content = "Create a platformer game."
    )

    val chatRequest = ChatRequest(
        model = "gpt-4o",
        messages = listOf(chatMessage),
        response_format = mapOf("type" to "json_object")
    )

    val choiceDto = ChoiceDto(
        message = ChatMessage(role = "assistant", content = "Done."),
        finish_reason = "stop"
    )

    val chatResponse = ChatResponse(
        choices = listOf(choiceDto)
    )
}
