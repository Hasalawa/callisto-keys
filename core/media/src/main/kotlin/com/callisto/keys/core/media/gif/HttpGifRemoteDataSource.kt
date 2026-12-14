package com.callisto.keys.core.media.gif

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaError
import com.callisto.keys.core.media.common.MediaResult
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withContext

private const val TAG = "HttpGifDataSource"
private const val CONNECT_TIMEOUT_MS = 8_000
private const val READ_TIMEOUT_MS = 10_000
private const val MAX_JSON_BYTES = 2 * 1024 * 1024 // 2 MB JSON cap
private const val MAX_THUMBNAIL_BYTES = 4 * 1024 * 1024 // 4 MB thumbnail cap
private const val MAX_MEDIA_BYTES = 8 * 1024 * 1024 // 8 MB GIF download cap
private const val USER_AGENT = "CallistoKeys-Android/1.0"

/**
 * Bounded, HTTPS-only remote transport for GIF JSON queries, lazy thumbnails, and GIF file downloads.
 */
@Singleton
class HttpGifRemoteDataSource @Inject constructor(
    private val cacheManager: MediaCacheManager,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    suspend fun getJson(url: String): MediaResult<String> = withContext(dispatchers.io) {
        if (!GifUrlValidator.isSafeHttpsUrl(url)) {
            return@withContext MediaResult.Failure(MediaError.InvalidMediaUrl)
        }
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext MediaResult.Failure(MediaError.HttpFailure(code))
            }
            val body = connection.inputStream.use { stream ->
                readBoundedBytes(stream.readBytesBounded(MAX_JSON_BYTES))
            } ?: return@withContext MediaResult.Failure(MediaError.FileTooLarge)
            MediaResult.Success(String(body, Charsets.UTF_8))
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: SocketTimeoutException) {
            MediaResult.Failure(MediaError.Timeout)
        } catch (_: UnknownHostException) {
            MediaResult.Failure(MediaError.NetworkUnavailable)
        } catch (t: Throwable) {
            logger.warn(TAG, "GIF JSON fetch failed", t)
            MediaResult.Failure(MediaError.NetworkUnavailable)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun loadThumbnailBitmap(url: String): Bitmap? = withContext(dispatchers.io) {
        if (!GifUrlValidator.isSafeHttpsUrl(url)) return@withContext null
        cacheManager.getBitmap(url)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val bytes = connection.inputStream.use { it.readBytesBounded(MAX_THUMBNAIL_BYTES) }
                ?: return@withContext null
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: return@withContext null
            cacheManager.putBitmap(url, bmp)
            bmp
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadGifFile(url: String): MediaResult<File> = withContext(dispatchers.io) {
        if (!GifUrlValidator.isSafeHttpsUrl(url)) {
            return@withContext MediaResult.Failure(MediaError.InvalidMediaUrl)
        }
        val target = cacheManager.getCachedGifFile(url)
        if (!cacheManager.isPathInsideApprovedRoots(target)) {
            return@withContext MediaResult.Failure(MediaError.StorageFailure("Invalid cache path"))
        }
        if (target.exists() && target.length() in 1L..MAX_MEDIA_BYTES.toLong()) {
            return@withContext MediaResult.Success(target)
        }

        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext MediaResult.Failure(MediaError.HttpFailure(code))
            }
            val declaredLen = connection.contentLengthLong
            if (declaredLen > MAX_MEDIA_BYTES) {
                return@withContext MediaResult.Failure(MediaError.FileTooLarge)
            }
            val bytes = connection.inputStream.use { it.readBytesBounded(MAX_MEDIA_BYTES) }
                ?: return@withContext MediaResult.Failure(MediaError.FileTooLarge)

            val tempFile = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tempFile).use { it.write(bytes) }
            if (!tempFile.renameTo(target)) {
                tempFile.copyTo(target, overwrite = true)
                tempFile.delete()
            }
            cacheManager.pruneExpiredAndEnforceCap()
            MediaResult.Success(target)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: SocketTimeoutException) {
            MediaResult.Failure(MediaError.Timeout)
        } catch (_: UnknownHostException) {
            MediaResult.Failure(MediaError.NetworkUnavailable)
        } catch (t: Throwable) {
            logger.warn(TAG, "GIF media download failed", t)
            MediaResult.Failure(MediaError.StorageFailure("Download failed"))
        } finally {
            connection?.disconnect()
        }
    }

    private fun readBoundedBytes(bytes: ByteArray?): ByteArray? = bytes

    private fun java.io.InputStream.readBytesBounded(maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}
