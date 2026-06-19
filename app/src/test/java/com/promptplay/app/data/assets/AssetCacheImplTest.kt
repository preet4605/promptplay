package com.promptplay.app.data.assets

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AssetCacheImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var cacheDir: File

    @Before
    fun setup() {
        context = mockk<Context>()
        cacheDir = tempFolder.newFolder("cache")
        every { context.cacheDir } returns cacheDir
    }

    @Test
    fun `put and get stores and retrieves file paths`() = runTest {
        val cache = AssetCacheImpl(context)
        val data = "test data".toByteArray()
        val path = cache.put("my_key", data, "txt")
        
        assertTrue(path.endsWith(".txt"))
        val retrieved = cache.get("my_key")
        assertEquals(path, retrieved)
        
        val file = File(path)
        assertTrue(file.exists())
        assertEquals("test data", file.readText())
    }

    @Test
    fun `get returns null for missing key`() = runTest {
        val cache = AssetCacheImpl(context)
        val retrieved = cache.get("missing_key")
        assertNull(retrieved)
    }

    @Test
    fun `trimToSize removes oldest files when exceeding limit`() = runTest {
        val cache = AssetCacheImpl(context, maxCacheSize = 10L) // 10 bytes max
        
        // Put first file (5 bytes)
        val path1 = cache.put("key1", "12345".toByteArray(), "txt")
        
        // Put second file (5 bytes)
        val path2 = cache.put("key2", "67890".toByteArray(), "txt")
        
        // Manually space out lastModified to bypass filesystem precision limits in tests
        File(path1).setLastModified(1000)
        File(path2).setLastModified(2000)
        
        assertEquals(10L, cache.getSize())
        
        // Put third file (5 bytes), this should trigger eviction of key1
        cache.put("key3", "abcde".toByteArray(), "txt")
        
        assertEquals(10L, cache.getSize())
        assertNull(cache.get("key1")) // Evicted
        assertTrue(cache.get("key2") != null) // Retained
        assertTrue(cache.get("key3") != null) // Newly added
    }

    @Test
    fun `clear removes all files`() = runTest {
        val cache = AssetCacheImpl(context)
        cache.put("key1", "12345".toByteArray(), "txt")
        cache.put("key2", "67890".toByteArray(), "txt")
        
        assertTrue(cache.getSize() > 0)
        cache.clear()
        assertEquals(0L, cache.getSize())
    }
}
