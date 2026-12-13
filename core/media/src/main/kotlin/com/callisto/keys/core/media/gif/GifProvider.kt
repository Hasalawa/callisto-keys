package com.callisto.keys.core.media.gif

import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.model.GifCategoryPreset
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.domain.model.GifProviderOption

/**
 * Runtime configuration for third-party GIF providers.
 * API keys are NEVER hardcoded in source or APK resources; users or integrators supply
 * an HTTPS proxy endpoint (recommended) or runtime provider config.
 */
data class GifProviderConfig(
    val option: GifProviderOption = GifProviderOption.TENOR,
    val apiKey: String = "",
    val proxyBaseUrl: String = "",
)

/**
 * Provider-independent abstraction for GIF search, trending discovery, suggestions, and categories.
 */
interface GifProvider {
    val providerId: String
    val providerName: String
    val attributionLabel: String

    fun isConfigured(config: GifProviderConfig): Boolean
    suspend fun search(
        query: String,
        cursor: String?,
        limit: Int,
        config: GifProviderConfig,
    ): MediaResult<GifPage>

    suspend fun trending(
        cursor: String?,
        limit: Int,
        config: GifProviderConfig,
    ): MediaResult<GifPage>

    suspend fun suggestions(query: String, config: GifProviderConfig): List<String>

    fun popularCategories(): List<GifCategoryPreset> = DEFAULT_CATEGORIES

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            GifCategoryPreset("trending", "Trending"),
            GifCategoryPreset("happy", "Happy"),
            GifCategoryPreset("thumbs up", "Yes"),
            GifCategoryPreset("love heart", "Love"),
            GifCategoryPreset("funny laugh", "Laugh"),
            GifCategoryPreset("thank you", "Thanks"),
            GifCategoryPreset("celebrate", "Party"),
            GifCategoryPreset("coffee", "Coffee"),
        )
    }
}
