package com.promptplay.app.domain.api

/**
 * Interface for managing cached assets on the device.
 */
interface AssetCache {
    /**
     * Retrieves an asset from the cache by its key.
     * @param key The unique key of the asset.
     * @return The local file path or URI of the cached asset, or null if not found.
     */
    suspend fun get(key: String): String?

    /**
     * Stores an asset in the cache.
     * @param key The unique key to identify the asset.
     * @param data The binary data of the asset.
     * @param extension The file extension (e.g., "png", "glb").
     * @return The local file path or URI where the asset was stored.
     */
    suspend fun put(key: String, data: ByteArray, extension: String): String

    /**
     * Clears all assets from the cache.
     */
    suspend fun clear()

    /**
     * Trims the cache to ensure it does not exceed the specified maximum size in bytes.
     * Elements are typically removed based on least recent usage.
     * @param maxBytes The maximum allowed size of the cache in bytes.
     */
    suspend fun trimToSize(maxBytes: Long)

    /**
     * Gets the current total size of the cache.
     * @return The total size in bytes.
     */
    fun getSize(): Long
}
