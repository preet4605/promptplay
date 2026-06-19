package com.promptplay.app.data.llm.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DtoSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `test ChatRequest serialization and deserialization`() {
        val request = ChatRequest(
            model = "llama-3.3-70b-versatile",
            messages = listOf(
                ChatMessage(role = "system", content = "You are a helpful assistant."),
                ChatMessage(role = "user", content = "Hello!")
            ),
            responseFormat = JsonModeResponseFormat
        )

        val jsonString = json.encodeToString(request)
        
        // Output should contain response_format type json_object
        assertTrue(jsonString.contains(""""type":"json_object""""))

        val deserialized = json.decodeFromString<ChatRequest>(jsonString)
        assertEquals(request.model, deserialized.model)
        assertEquals(2, deserialized.messages.size)
        assertEquals("system", deserialized.messages[0].role)
        assertEquals(JsonModeResponseFormat, deserialized.responseFormat)
    }

    @Test
    fun `test ChatResponse serialization and deserialization`() {
        val jsonString = """
            {
              "id": "chatcmpl-123",
              "object": "chat.completion",
              "created": 1677652288,
              "model": "llama-3.3-70b-versatile",
              "choices": [{
                "index": 0,
                "message": {
                  "role": "assistant",
                  "content": "\n\nHello there, how may I assist you today?"
                },
                "finish_reason": "stop"
              }],
              "usage": {
                "prompt_tokens": 9,
                "completion_tokens": 12,
                "total_tokens": 21
              }
            }
        """.trimIndent()

        val response = json.decodeFromString<ChatResponse>(jsonString)
        
        assertEquals("chatcmpl-123", response.id)
        assertEquals("chat.completion", response.obj)
        assertEquals(1677652288L, response.created)
        assertEquals("llama-3.3-70b-versatile", response.model)
        assertEquals(1, response.choices.size)
        assertEquals("assistant", response.choices[0].message.role)
        assertEquals("\n\nHello there, how may I assist you today?", response.choices[0].message.content)
        assertEquals("stop", response.choices[0].finishReason)
        
        assertEquals(9, response.usage?.promptTokens)
        assertEquals(12, response.usage?.completionTokens)
        assertEquals(21, response.usage?.totalTokens)
        
        val reSerialized = json.encodeToString(response)
        assertTrue(reSerialized.contains("chatcmpl-123"))
    }

    @Test
    fun `test JsonSchema serialization`() {
        val schemaMap = mapOf(
            "type" to JsonPrimitive("object"),
            "properties" to JsonObject(mapOf(
                "name" to JsonObject(mapOf("type" to JsonPrimitive("string")))
            ))
        )
        
        val schemaFormat = JsonSchemaResponseFormat(
            jsonSchema = JsonSchema(
                name = "test_schema",
                description = "A test schema",
                schema = JsonObject(schemaMap),
                strict = true
            )
        )

        val jsonString = json.encodeToString(ResponseFormat.serializer(), schemaFormat)
        
        assertTrue(jsonString.contains(""""type":"json_schema""""))
        assertTrue(jsonString.contains("test_schema"))
        assertTrue(jsonString.contains(""""strict":true"""))
        
        val deserialized = json.decodeFromString(ResponseFormat.serializer(), jsonString)
        assertTrue(deserialized is JsonSchemaResponseFormat)
        val deserializedSchema = (deserialized as JsonSchemaResponseFormat).jsonSchema
        assertEquals("test_schema", deserializedSchema.name)
        assertEquals(true, deserializedSchema.strict)
    }
}
