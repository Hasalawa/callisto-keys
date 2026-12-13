package com.callisto.keys.core.clipboard.model

import com.callisto.keys.domain.model.ClipboardViewDensity

/**
 * Supported clipboard payload classifications for Phase 7 text clipboard management.
 */
enum class ClipboardItemType {
    PLAIN_TEXT,
    HTML_TEXT,
    URI_TEXT,
    ;

    companion object {
        fun fromName(value: String?): ClipboardItemType =
            entries.firstOrNull { it.name == value } ?: PLAIN_TEXT
    }
}

/**
 * Semantic grouping derived locally for copied text items without any network calls.
 */
enum class ClipboardCategory(val displayLabel: String) {
    GENERAL("Text"),
    URL("Link"),
    EMAIL("Email"),
    PHONE("Phone"),
    CODE("Code"),
    MULTILINE("Note"),
    ;

    companion object {
        fun fromName(value: String?): ClipboardCategory =
            entries.firstOrNull { it.name == value } ?: GENERAL
    }
}

/**
 * Locally persisted clipboard history entry.
 */
data class ClipboardItem(
    val id: Long = 0L,
    val content: String,
    val contentType: ClipboardItemType = ClipboardItemType.PLAIN_TEXT,
    val category: ClipboardCategory = ClipboardCategory.GENERAL,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val contentHash: String,
    val source: String? = null,
    val previewText: String,
    val isSensitive: Boolean = false,
    val characterCount: Int,
)

/**
 * Category tags for user-authored reusable text snippets.
 */
enum class SnippetCategory(val displayName: String) {
    GENERAL("General"),
    GREETING("Greeting"),
    SIGNATURE("Signature"),
    CONTACT("Contact"),
    ADDRESS("Address"),
    SINHALA("සිංහල"),
    WORK("Work"),
    CODE("Code"),
    ;

    companion object {
        fun fromName(value: String?): SnippetCategory =
            entries.firstOrNull { it.name == value } ?: GENERAL
    }
}

/**
 * Reusable user-authored text snippet stored separately from automatic clipboard history.
 */
data class TextSnippet(
    val id: Long = 0L,
    val title: String,
    val content: String,
    val category: SnippetCategory = SnippetCategory.GENERAL,
    val createdAt: Long,
    val updatedAt: Long,
    val usageCount: Int = 0,
    val isFavorite: Boolean = false,
)

/**
 * Navigation tabs displayed in the keyboard clipboard panel.
 */
enum class ClipboardTab(val shortLabel: String) {
    RECENT("Recent"),
    PINNED("Pinned"),
    FAVORITES("★ Fav"),
    SNIPPETS("Snippets"),
}

/**
 * Outcome returned when processing a system clipboard read or manual save.
 */
sealed class ClipboardCaptureOutcome {
    data class Saved(val item: ClipboardItem) : ClipboardCaptureOutcome()
    data class DuplicateUpdated(val item: ClipboardItem) : ClipboardCaptureOutcome()
    data object SkippedDisabled : ClipboardCaptureOutcome()
    data object SkippedPaused : ClipboardCaptureOutcome()
    data object SkippedEmpty : ClipboardCaptureOutcome()
    data object SkippedUnsupported : ClipboardCaptureOutcome()
    data object SkippedTooLarge : ClipboardCaptureOutcome()
    data object SkippedSensitiveMetadata : ClipboardCaptureOutcome()
    data object SkippedSensitiveHeuristic : ClipboardCaptureOutcome()
    data object UnavailableRestricted : ClipboardCaptureOutcome()
}

enum class ClipboardPasteSource {
    HISTORY_ITEM,
    SNIPPET,
}

/**
 * Validated request emitted to [CallistoKeyboardService] to insert text into the active editor.
 */
data class ClipboardPasteRequest(
    val text: String,
    val inputSessionToken: Long,
    val sourceType: ClipboardPasteSource,
    val snippetId: Long? = null,
)

/**
 * Immutable UI snapshot consumed by the keyboard clipboard panel and toolbar.
 */
data class ClipboardState(
    val isPanelOpen: Boolean = false,
    val isSearchActive: Boolean = false,
    val activeTab: ClipboardTab = ClipboardTab.RECENT,
    val searchQuery: String = "",
    val recentItems: List<ClipboardItem> = emptyList(),
    val pinnedItems: List<ClipboardItem> = emptyList(),
    val favoriteItems: List<ClipboardItem> = emptyList(),
    val snippets: List<TextSnippet> = emptyList(),
    val isHistoryEnabled: Boolean = true,
    val isCapturePaused: Boolean = false,
    val excludeSensitive: Boolean = true,
    val viewDensity: ClipboardViewDensity = ClipboardViewDensity.COMFORTABLE,
    val showTimestamps: Boolean = true,
    val showPinnedFirst: Boolean = true,
    val lastDeletedItem: ClipboardItem? = null,
    val statusMessage: String? = null,
    val isSensitiveField: Boolean = false,
    val clearConfirmationPending: Boolean = false,
)
