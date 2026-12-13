package com.callisto.keys.core.media.model

import com.callisto.keys.core.media.common.MediaLoadingState
import com.callisto.keys.domain.model.EmojiSkinTonePreference

enum class MediaPanelTab(val label: String) {
    EMOJI("Emoji"),
    GIF("GIF"),
    STICKERS("Stickers"),
}

enum class EmojiCategory(val label: String, val icon: String) {
    FREQUENTLY_USED("Recent", "🕒"),
    FAVORITES("Favorites", "★"),
    SMILEYS_EMOTION("Smileys & Emotions", "😀"),
    PEOPLE_BODY("People & Body", "👋"),
    ANIMALS_NATURE("Animals & Nature", "🌿"),
    FOOD_DRINK("Food & Drink", "🍔"),
    TRAVEL_PLACES("Travel & Places", "✈️"),
    ACTIVITIES("Activities", "⚽"),
    OBJECTS("Objects", "💡"),
    SYMBOLS("Symbols", "💠"),
    FLAGS("Flags", "🏁"),
    ;

    companion object {
        val standardCategories: List<EmojiCategory> = listOf(
            SMILEYS_EMOTION,
            PEOPLE_BODY,
            ANIMALS_NATURE,
            FOOD_DRINK,
            TRAVEL_PLACES,
            ACTIVITIES,
            OBJECTS,
            SYMBOLS,
            FLAGS,
        )
    }
}

data class EmojiItem(
    val unicode: String,
    val name: String,
    val keywords: List<String>,
    val sinhalaKeywords: List<String> = emptyList(),
    val category: EmojiCategory,
    val supportsSkinTone: Boolean = false,
    val isFavorite: Boolean = false,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L,
) {
    val searchCorpus: String
        get() = buildString {
            append(name.lowercase())
            append(' ')
            keywords.forEach {
                append(it.lowercase())
                append(' ')
            }
            sinhalaKeywords.forEach {
                append(it)
                append(' ')
            }
            append(category.label.lowercase())
        }
}

data class GifItem(
    val id: String,
    val providerId: String,
    val title: String,
    val contentDescription: String = title,
    val previewUrl: String,
    val mediaUrl: String,
    val linkUrl: String = mediaUrl,
    val width: Int = 240,
    val height: Int = 180,
    val mimeType: String = "image/gif",
    val attributionText: String = "",
    val isFavorite: Boolean = false,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L,
)

data class GifPage(
    val items: List<GifItem>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

data class GifCategoryPreset(
    val query: String,
    val label: String,
)

data class Sticker(
    val id: String,
    val packId: String,
    val displayName: String,
    val subtitle: String = "",
    val accentHex: Long = 0xFF4C8DFFL,
    val badgeEmoji: String = "✨",
    val mimeType: String = "image/png",
    val localFilePath: String = "",
    val thumbnailPath: String = localFilePath,
    val fileSizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L,
)

data class StickerPack(
    val id: String,
    val name: String,
    val description: String,
    val author: String,
    val badgeEmoji: String,
    val isBuiltIn: Boolean = true,
    val isEnabled: Boolean = true,
    val stickers: List<Sticker> = emptyList(),
)

sealed class RichContentInsertResult {
    data object Inserted : RichContentInsertResult()
    data class UnsupportedByEditor(
        val mimeType: String,
        val shareUriString: String?,
        val linkUrl: String?,
        val displayTitle: String,
    ) : RichContentInsertResult()

    data object BlockedSensitiveField : RichContentInsertResult()
    data class Failed(val reason: String) : RichContentInsertResult()
}

data class MediaFallbackPrompt(
    val displayTitle: String,
    val mimeType: String,
    val shareUriString: String?,
    val linkUrl: String?,
)

sealed interface MediaInsertEvent {
    data class CommitEmoji(val text: String) : MediaInsertEvent
    data class InsertRichContent(
        val filePath: String,
        val mimeType: String,
        val description: String,
        val linkUrl: String?,
        val inputSessionToken: Long,
        val gifId: String? = null,
        val stickerId: String? = null,
    ) : MediaInsertEvent

    data class ShareExternalUri(
        val uriString: String,
        val mimeType: String,
        val title: String,
    ) : MediaInsertEvent

    data class CopyLinkFallback(
        val label: String,
        val url: String,
    ) : MediaInsertEvent
}

data class MediaPanelState(
    val isPanelOpen: Boolean = false,
    val isSearchActive: Boolean = false,
    val activeTab: MediaPanelTab = MediaPanelTab.EMOJI,
    val searchQuery: String = "",
    val selectedEmojiCategory: EmojiCategory = EmojiCategory.SMILEYS_EMOTION,
    val skinTone: EmojiSkinTonePreference = EmojiSkinTonePreference.DEFAULT,
    val showRecentEmojis: Boolean = true,
    val emojis: List<EmojiItem> = emptyList(),
    val recentEmojis: List<EmojiItem> = emptyList(),
    val favoriteEmojis: List<EmojiItem> = emptyList(),
    val gifSearchEnabled: Boolean = true,
    val gifQuery: String = "",
    val gifResults: List<GifItem> = emptyList(),
    val gifLoadingState: MediaLoadingState = MediaLoadingState.Idle,
    val gifHasMore: Boolean = false,
    val gifSuggestions: List<String> = emptyList(),
    val gifCategories: List<GifCategoryPreset> = emptyList(),
    val recentGifs: List<GifItem> = emptyList(),
    val favoriteGifs: List<GifItem> = emptyList(),
    val previewGif: GifItem? = null,
    val stickerPacks: List<StickerPack> = emptyList(),
    val selectedStickerPackId: String = "callisto_greetings",
    val recentStickers: List<Sticker> = emptyList(),
    val favoriteStickers: List<Sticker> = emptyList(),
    val previewSticker: Sticker? = null,
    val fallbackPrompt: MediaFallbackPrompt? = null,
    val statusMessage: String? = null,
    val isSensitiveField: Boolean = false,
)
