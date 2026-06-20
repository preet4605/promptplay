package com.promptplay.app.data.assets

import android.content.Context
import com.promptplay.app.domain.api.AssetCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class AssetCacheImpl(
    private val context: Context,
    private val maxCacheSize: Long = 250L * 1024 * 1024 // 250 MB
) : AssetCache {

    private val cacheDir: File by lazy {
        File(context.cacheDir, "assets").apply {
            if (!exists()) mkdirs()
        }
    }

    private val mutex = Mutex()

    private fun hashKey(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(key.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override suspend fun get(key: String): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val hashed = hashKey(key)
            val files = cacheDir.listFiles() ?: return@withLock null
            val file = files.find { it.nameWithoutExtension == hashed }
            if (file != null && file.exists()) {
                file.setLastModified(System.currentTimeMillis())
                file.absolutePath
            } else {
                null
            }
        }
    }

    override suspend fun put(key: String, data: ByteArray, extension: String): String = withContext(Dispatchers.IO) {
        val hashed = hashKey(key)
        val filename = "$hashed.$extension"
        val file = File(cacheDir, filename)
        
        mutex.withLock {
            file.writeBytes(data)
            file.setLastModified(System.currentTimeMillis())

            // Trim inside the same lock so size check + eviction are atomic with the write.
            val files = cacheDir.listFiles()?.toMutableList() ?: return@withLock
            var currentSize = files.sumOf { it.length() }
            if (currentSize > maxCacheSize) {
                files.sortBy { it.lastModified() }
                for (f in files) {
                    if (currentSize <= maxCacheSize) break
                    val sz = f.length()
                    if (f.delete()) {
                        currentSize -= sz
                    }
                }
            }
        }
        
        file.absolutePath
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    override suspend fun trimToSize(maxBytes: Long) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val files = cacheDir.listFiles()?.toMutableList() ?: return@withLock
                var currentSize = files.sumOf { it.length() }
                if (currentSize <= maxBytes) return@withLock

                files.sortBy { it.lastModified() }
                for (file in files) {
                    if (currentSize <= maxBytes) break
                    val size = file.length()
                    if (file.delete()) {
                        currentSize -= size
                    }
                }
            }
        }
    }

    override fun getSize(): Long {
        return cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }
}
