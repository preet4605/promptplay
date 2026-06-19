package com.promptplay.app.data.llm

import com.promptplay.app.domain.api.LlmProvider
import com.promptplay.app.domain.api.RateLimitException
import com.promptplay.app.domain.api.ServerErrorException
import com.promptplay.app.domain.model.ChatMessage
import com.promptplay.app.domain.model.ProviderConfig
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProviderManagerTest {

    private lateinit var keyStore: UserKeyStore
    private lateinit var provider1: LlmProvider
    private lateinit var provider2: LlmProvider
    private lateinit var manager: ProviderManager

    @Before
    fun setup() {
        keyStore = mockk()
        provider1 = mockk()
        provider2 = mockk()

        val config1 = ProviderConfig(name = "Provider1", baseUrl = "", model = "")
        val config2 = ProviderConfig(name = "Provider2", baseUrl = "", model = "")

        every { provider1.config } returns config1
        every { provider2.config } returns config2

        manager = ProviderManager(listOf(provider1, provider2), keyStore)
    }

    @Test
    fun `chat skips provider if key is missing`() = runTest {
        every { keyStore.getKey("Provider1") } returns null
        every { keyStore.getKey("Provider2") } returns "key2"
        coEvery { provider2.chat(any()) } returns Result.success("Success2")

        val result = manager.chat(emptyList())

        assertTrue(result.isSuccess)
        assertEquals("Success2", result.getOrNull())
    }

    @Test
    fun `chat retries on RateLimitException and succeeds`() = runTest {
        every { keyStore.getKey(any()) } returns "key"
        
        coEvery { provider1.chat(any()) } returnsMany listOf(
            Result.failure(RateLimitException()),
            Result.failure(RateLimitException()),
            Result.success("SuccessAfterRetry")
        )

        val result = manager.chat(emptyList())

        assertTrue(result.isSuccess)
        assertEquals("SuccessAfterRetry", result.getOrNull())
    }

    @Test
    fun `chat falls back to next provider on ServerErrorException`() = runTest {
        every { keyStore.getKey(any()) } returns "key"
        
        coEvery { provider1.chat(any()) } returns Result.failure(ServerErrorException())
        coEvery { provider2.chat(any()) } returns Result.success("Provider2Success")

        val result = manager.chat(emptyList())

        assertTrue(result.isSuccess)
        assertEquals("Provider2Success", result.getOrNull())
        assertEquals(ProviderStatus.UNHEALTHY, manager.getHealth(provider1).status)
        assertEquals(ProviderStatus.HEALTHY, manager.getHealth(provider2).status)
    }
}
