package com.callisto.keys.core.media.gif

import com.callisto.keys.core.media.common.MediaError
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.domain.model.GifProviderOption
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

/**
 * Provider-independent GIF client supporting official Tenor v2, GIPHY v1, or a custom HTTPS
 * proxy endpoint. Never bundles secret API keys inside the client APK.
 */
@Singleton
class ConfigurableGifProvider @Inject constructor(
    private val remoteDataSource: HttpGifRemoteDataSource,
) : GifProvider {

    override val providerId: String = "configurable"
    override val providerName: String = "GIF Provider"
    override val attributionLabel: String = "Powered by configured GIF provider"

    override fun isConfigured(config: GifProviderConfig): Boolean = when (config.option) {
        GifProviderOption.DISABLED -> false
        GifProviderOption.TENOR,
        GifProviderOption.GIPHY,
        -> true
        GifProviderOption.CUSTOM_PROXY -> GifUrlValidator.isSafeHttpsUrl(config.proxyBaseUrl)
    }

    private fun hasRemoteConfig(config: GifProviderConfig): Boolean =
        GifUrlValidator.isSafeHttpsUrl(config.proxyBaseUrl) || config.apiKey.isNotBlank()

    private fun usesBuiltInFallback(config: GifProviderConfig): Boolean =
        (config.option == GifProviderOption.TENOR || config.option == GifProviderOption.GIPHY) &&
            !hasRemoteConfig(config)

    override suspend fun search(
        query: String,
        cursor: String?,
        limit: Int,
        config: GifProviderConfig,
    ): MediaResult<GifPage> {
        if (!isConfigured(config)) {
            return MediaResult.Failure(MediaError.ProviderNotConfigured(config.option.displayName))
        }
        if (usesBuiltInFallback(config)) {
            return MediaResult.Success(BuiltInGifCatalog.search(query, cursor, limit))
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return trending(cursor, limit, config)

        val url = buildUrl(
            config = config,
            endpoint = "search",
            query = cleanQuery,
            cursor = cursor,
            limit = limit,
        ) ?: return MediaResult.Failure(MediaError.ProviderNotConfigured(config.option.displayName))

        return when (val json = remoteDataSource.getJson(url)) {
            is MediaResult.Success -> parseResponse(json.data, config.option, cursor, limit)
            is MediaResult.Failure -> json
        }
    }

    override suspend fun trending(
        cursor: String?,
        limit: Int,
        config: GifProviderConfig,
    ): MediaResult<GifPage> {
        if (!isConfigured(config)) {
            return MediaResult.Failure(MediaError.ProviderNotConfigured(config.option.displayName))
        }
        if (usesBuiltInFallback(config)) {
            return MediaResult.Success(BuiltInGifCatalog.trending(cursor, limit))
        }
        val url = buildUrl(
            config = config,
            endpoint = "trending",
            query = null,
            cursor = cursor,
            limit = limit,
        ) ?: return MediaResult.Failure(MediaError.ProviderNotConfigured(config.option.displayName))

        return when (val json = remoteDataSource.getJson(url)) {
            is MediaResult.Success -> parseResponse(json.data, config.option, cursor, limit)
            is MediaResult.Failure -> json
        }
    }

    override suspend fun suggestions(query: String, config: GifProviderConfig): List<String> {
        if (!isConfigured(config)) return emptyList()
        if (usesBuiltInFallback(config)) return BuiltInGifCatalog.suggestions(query)
        val clean = query.trim()
        if (clean.length < 2) return emptyList()
        val url = if (GifUrlValidator.isSafeHttpsUrl(config.proxyBaseUrl)) {
            val base = config.proxyBaseUrl.trimEnd('/')
            "$base/suggestions?q=${encode(clean)}"
        } else if (config.option == GifProviderOption.TENOR && config.apiKey.isNotBlank()) {
            "https://tenor.googleapis.com/v2/autocomplete?q=${encode(clean)}&key=${encode(config.apiKey)}&limit=6"
        } else {
            return emptyList()
        }
        val res = remoteDataSource.getJson(url) as? MediaResult.Success ?: return emptyList()
        return runCatching {
            val root = JSONObject(res.data)
            val arr = root.optJSONArray("results") ?: root.optJSONArray("suggestions") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun buildUrl(
        config: GifProviderConfig,
        endpoint: String,
        query: String?,
        cursor: String?,
        limit: Int,
    ): String? {
        val safeLimit = limit.coerceIn(1, 30)
        if (GifUrlValidator.isSafeHttpsUrl(config.proxyBaseUrl)) {
            val base = config.proxyBaseUrl.trimEnd('/')
            val qp = buildList {
                if (!query.isNullOrBlank()) add("q=${encode(query)}")
                if (!cursor.isNullOrBlank()) add("pos=${encode(cursor)}")
                add("limit=$safeLimit")
                add("provider=${config.option.name.lowercase()}")
            }.joinToString("&")
            return "$base/$endpoint?$qp"
        }
        val key = config.apiKey.trim()
        if (key.isEmpty()) return null
        return when (config.option) {
            GifProviderOption.TENOR -> {
                val path = if (endpoint == "search") "search" else "featured"
                val pos = if (!cursor.isNullOrBlank()) "&pos=${encode(cursor)}" else ""
                val q = if (!query.isNullOrBlank()) "&q=${encode(query)}" else ""
                "https://tenor.googleapis.com/v2/$path?key=${encode(key)}&client_key=callisto_keys$q$pos&limit=$safeLimit&media_filter=gif,tinygif"
            }
            GifProviderOption.GIPHY -> {
                val path = if (endpoint == "search") "search" else "trending"
                val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                val q = if (!query.isNullOrBlank()) "&q=${encode(query)}" else ""
                "https://api.giphy.com/v1/gifs/$path?api_key=${encode(key)}$q&offset=$offset&limit=$safeLimit&rating=pg"
            }
            GifProviderOption.DISABLED,
            GifProviderOption.CUSTOM_PROXY,
            -> null
        }
    }

    internal fun parseResponse(
        rawJson: String,
        option: GifProviderOption,
        cursor: String?,
        limit: Int,
    ): MediaResult<GifPage> {
        return runCatching {
            val root = JSONObject(rawJson)
            // Custom proxy unified format (`items`) or Tenor v2 (`results`) or GIPHY v1 (`data`)
            val items = when {
                root.has("items") -> parseUnifiedProxyArray(root)
                root.has("results") -> parseTenorArray(root)
                root.has("data") -> parseGiphyArray(root)
                else -> return MediaResult.Failure(MediaError.InvalidResponse)
            }
            val next = when {
                root.has("next") -> root.optString("next").takeIf { it.isNotBlank() && it != "0" }
                root.has("pagination") -> {
                    val p = root.getJSONObject("pagination")
                    val offset = p.optInt("offset", cursor?.toIntOrNull() ?: 0)
                    val count = p.optInt("count", items.size)
                    val total = p.optInt("total_count", 0)
                    if (offset + count < total) (offset + count).toString() else null
                }
                items.size >= limit -> ((cursor?.toIntOrNull() ?: 0) + items.size).toString()
                else -> null
            }
            MediaResult.Success(
                GifPage(
                    items = items.distinctBy { it.id },
                    nextCursor = next,
                    hasMore = next != null && items.isNotEmpty(),
                ),
            )
        }.getOrElse {
            MediaResult.Failure(MediaError.InvalidResponse)
        }
    }

    private fun parseUnifiedProxyArray(root: JSONObject): List<GifItem> {
        val arr = root.getJSONArray("items")
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val preview = obj.optString("previewUrl")
                val media = obj.optString("mediaUrl")
                if (!GifUrlValidator.isSafeHttpsUrl(preview) || !GifUrlValidator.isSafeHttpsUrl(media)) {
                    continue
                }
                add(
                    GifItem(
                        id = obj.optString("id").ifBlank { media },
                        providerId = obj.optString("provider", "proxy"),
                        title = obj.optString("title", "GIF"),
                        contentDescription = obj.optString("title", "Animated GIF"),
                        previewUrl = preview,
                        mediaUrl = media,
                        linkUrl = obj.optString("linkUrl").takeIf { GifUrlValidator.isSafeHttpsUrl(it) } ?: media,
                        width = obj.optInt("width", 240).coerceAtLeast(60),
                        height = obj.optInt("height", 180).coerceAtLeast(60),
                        attributionText = obj.optString("attribution", "GIF"),
                    ),
                )
            }
        }
    }

    private fun parseTenorArray(root: JSONObject): List<GifItem> {
        val arr = root.getJSONArray("results")
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val formats = obj.optJSONObject("media_formats") ?: continue
                val tiny = formats.optJSONObject("tinygif") ?: formats.optJSONObject("gif") ?: continue
                val full = formats.optJSONObject("gif") ?: tiny
                val previewUrl = tiny.optString("url")
                val mediaUrl = full.optString("url")
                if (!GifUrlValidator.isSafeHttpsUrl(previewUrl) || !GifUrlValidator.isSafeHttpsUrl(mediaUrl)) {
                    continue
                }
                val dims = tiny.optJSONArray("dims")
                add(
                    GifItem(
                        id = obj.optString("id").ifBlank { mediaUrl },
                        providerId = "tenor",
                        title = obj.optString("content_description").ifBlank { "Tenor GIF" },
                        contentDescription = obj.optString("content_description").ifBlank { "Animated GIF" },
                        previewUrl = previewUrl,
                        mediaUrl = mediaUrl,
                        linkUrl = obj.optString("itemurl").takeIf { GifUrlValidator.isSafeHttpsUrl(it) } ?: mediaUrl,
                        width = dims?.optInt(0, 240)?.coerceAtLeast(60) ?: 240,
                        height = dims?.optInt(1, 180)?.coerceAtLeast(60) ?: 180,
                        attributionText = "Powered by Tenor",
                    ),
                )
            }
        }
    }

    private fun parseGiphyArray(root: JSONObject): List<GifItem> {
        val arr = root.getJSONArray("data")
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val images = obj.optJSONObject("images") ?: continue
                val preview = images.optJSONObject("fixed_width_small") ?: images.optJSONObject("fixed_width") ?: continue
                val full = images.optJSONObject("downsized_medium") ?: images.optJSONObject("original") ?: preview
                val previewUrl = preview.optString("url")
                val mediaUrl = full.optString("url")
                if (!GifUrlValidator.isSafeHttpsUrl(previewUrl) || !GifUrlValidator.isSafeHttpsUrl(mediaUrl)) {
                    continue
                }
                add(
                    GifItem(
                        id = obj.optString("id").ifBlank { mediaUrl },
                        providerId = "giphy",
                        title = obj.optString("title").ifBlank { "GIPHY GIF" },
                        contentDescription = obj.optString("title").ifBlank { "Animated GIF" },
                        previewUrl = previewUrl,
                        mediaUrl = mediaUrl,
                        linkUrl = obj.optString("url").takeIf { GifUrlValidator.isSafeHttpsUrl(it) } ?: mediaUrl,
                        width = preview.optInt("width", 200).coerceAtLeast(60),
                        height = preview.optInt("height", 150).coerceAtLeast(60),
                        attributionText = "Powered by GIPHY",
                    ),
                )
            }
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
