package com.callisto.keys.core.media.cache

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

private const val TAG = "MediaCacheMgr"
private const val CACHE_DIR_NAME = "media_share"
private const val MAX_DISK_CACHE_BYTES = 20L * 1024L * 1024L // 20 MB bounded cache
private const val DISK_TTL_MS = 7L * 24L * 60L * 60L * 1000L

/**
 * Memory-safe LRU thumbnail bitmap cache and path-confined disk cache for GIFs and Stickers.
 */
@Singleton
class MediaCacheManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L / 16L)
        .toInt()
        .coerceIn(2048, 8192)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxMemoryKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    val mediaShareRoot: File
        get() = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }

    val gifCacheDir: File
        get() = File(mediaShareRoot, "gifs").apply { mkdirs() }

    val stickerCacheDir: File
        get() = File(mediaShareRoot, "stickers").apply { mkdirs() }

    val importedStickersDir: File
        get() = File(context.filesDir, "stickers/imported").apply { mkdirs() }

    fun getBitmap(key: String): Bitmap? = bitmapCache.get(key)

    fun putBitmap(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            bitmapCache.put(key, bitmap)
        }
    }

    fun getCachedGifFile(url: String): File {
        val hash = sha256(url)
        return File(gifCacheDir, "$hash.gif")
    }

    /**
     * Validates that [targetFile] resolves inside [mediaShareRoot] or [importedStickersDir]
     * using canonical path comparison (CWE-22 path confinement).
     */
    fun isPathInsideApprovedRoots(targetFile: File): Boolean {
        return runCatching {
            val canonicalTarget = targetFile.canonicalPath
            val cacheRoot = mediaShareRoot.canonicalPath + File.separator
            val importedRoot = importedStickersDir.canonicalPath + File.separator
            canonicalTarget.startsWith(cacheRoot) || canonicalTarget.startsWith(importedRoot)
        }.getOrDefault(false)
    }

    suspend fun clearGifCache() = withContext(dispatchers.io) {
        bitmapCache.evictAll()
        runCatching {
            gifCacheDir.listFiles()?.forEach { it.delete() }
        }.onFailure {
            logger.warn(TAG, "Unable to clear GIF cache", it)
        }
    }

    suspend fun pruneExpiredAndEnforceCap() = withContext(dispatchers.io) {
        runCatching {
            val now = System.currentTimeMillis()
            val files = gifCacheDir.listFiles()?.toList().orEmpty()
            files.filter { now - it.lastModified() > DISK_TTL_MS }.forEach { it.delete() }

            val remaining = gifCacheDir.listFiles()
                ?.sortedBy { it.lastModified() }
                .orEmpty()
            var totalBytes = remaining.sumOf { it.length() }
            for (file in remaining) {
                if (totalBytes <= MAX_DISK_CACHE_BYTES) break
                val len = file.length()
                if (file.delete()) {
                    totalBytes -= len
                }
            }
        }.onFailure {
            logger.warn(TAG, "Cache maintenance skipped", it)
        }
    }

    fun releaseMemoryCache() {
        bitmapCache.evictAll()
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
