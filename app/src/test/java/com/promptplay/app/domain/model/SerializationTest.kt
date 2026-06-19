package com.promptplay.app.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun testGamePlanSerialization() {
        val original = SampleData.gamePlan
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<GamePlan>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testVariantSerialization() {
        val original = SampleData.variant
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<Variant>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testDesignStageSerialization() {
        val original = SampleData.designStage
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<DesignStage>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testChoiceSerialization() {
        val original = SampleData.choice
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<Choice>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testGeneratedAssetSerialization() {
        val original = SampleData.generatedAsset
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<GeneratedAsset>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testGameDesignSessionSerialization() {
        val original = SampleData.gameDesignSession
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<GameDesignSession>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testAssetRefSerialization() {
        val original = SampleData.assetRef
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<AssetRef>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testEntityDataSerialization() {
        val original = SampleData.entityData
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<EntityData>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testGameInfoSerialization() {
        val original = SampleData.gameInfo
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<GameInfo>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testGameManifestSerialization() {
        val original = SampleData.gameManifest
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<GameManifest>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testProviderConfigSerialization() {
        val original = SampleData.providerConfig
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<ProviderConfig>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testChatMessageSerialization() {
        val original = SampleData.chatMessage
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<ChatMessage>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testChatRequestSerialization() {
        val original = SampleData.chatRequest
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<ChatRequest>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testChoiceDtoSerialization() {
        val original = SampleData.choiceDto
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<ChoiceDto>(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun testChatResponseSerialization() {
        val original = SampleData.chatResponse
        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<ChatResponse>(serialized)
        assertEquals(original, deserialized)
    }
}
