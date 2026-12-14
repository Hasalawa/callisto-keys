package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.core.media.common.MediaLoadingState
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.core.media.model.EmojiItem
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.MediaPanelState
import com.callisto.keys.core.media.model.MediaPanelTab
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Unified, theme-reactive Media Panel supporting Emoji, GIF, and Stickers inside [CallistoKeyboardView].
 */
class KeyboardMediaPanelView(
    context: Context,
    private var coroutineScope: CoroutineScope,
) : LinearLayout(context) {

    var onTabSelected: ((MediaPanelTab) -> Unit)? = null
    var onSearchToggleClick: (() -> Unit)? = null
    var onSearchClearClick: (() -> Unit)? = null
    var onBackspaceClick: (() -> Unit)? = null
    var onCloseClick: (() -> Unit)? = null

    var onEmojiCategorySelected: ((EmojiCategory) -> Unit)? = null
    var onSkinToneSelected: ((EmojiSkinTonePreference) -> Unit)? = null
    var onEmojiClick: ((EmojiItem) -> Unit)? = null
    var onEmojiFavoriteToggleClick: ((EmojiItem) -> Unit)? = null
    var onRemoveRecentEmojiClick: ((EmojiItem) -> Unit)? = null
    var onClearRecentEmojisClick: (() -> Unit)? = null

    var onGifCategoryClick: ((String) -> Unit)? = null
    var onGifSelectForPreview: ((GifItem) -> Unit)? = null
    var onGifInsertClick: ((GifItem) -> Unit)? = null
    var onGifFavoriteToggleClick: ((GifItem) -> Unit)? = null
    var onGifDismissPreview: (() -> Unit)? = null
    var onGifLoadMoreClick: (() -> Unit)? = null
    var onGifRetryClick: (() -> Unit)? = null

    var onStickerPackSelected: ((String) -> Unit)? = null
    var onStickerSelectForPreview: ((Sticker) -> Unit)? = null
    var onStickerInsertClick: ((Sticker) -> Unit)? = null
    var onStickerFavoriteToggleClick: ((Sticker) -> Unit)? = null
    var onStickerDismissPreview: (() -> Unit)? = null

    var onShareFallbackClick: (() -> Unit)? = null
    var onCopyLinkFallbackClick: (() -> Unit)? = null
    var onDismissFallbackClick: (() -> Unit)? = null

    var onLoadGifThumbnail: (suspend (String) -> Bitmap?)? = null
    var onLoadGifPreviewFile: (suspend (GifItem) -> File?)? = null
    var onLoadStickerThumbnail: (suspend (Sticker) -> Bitmap?)? = null

    private val density = resources.displayMetrics.density
    private var tokens: KeyboardVisualTokens? = null
    private var hapticEnabled: Boolean = true
    private var lastRenderedState: MediaPanelState? = null
    private var lastContentSignature: Any? = null
    private var gifFilterMode: GifSpecialFilter = GifSpecialFilter.SEARCH_OR_TRENDING
    private var stickerSpecialTab: StickerSpecialTab = StickerSpecialTab.PACK
    private val activeImageJobs = mutableListOf<Job>()

    private val headerRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
    }
    private val tabButtons: Map<MediaPanelTab, TextView>
    private val searchBtn = createPill("🔍", "Search emoji, GIFs, or stickers") {
        triggerHaptic()
        onSearchToggleClick?.invoke()
    }
    private val backspaceBtn = createPill("⌫", "Backspace") {
        triggerHaptic()
        onBackspaceClick?.invoke()
    }
    private val closeBtn = createPill("ABC", "Return to keyboard") {
        triggerHaptic()
        onCloseClick?.invoke()
    }

    private val bannerRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        visibility = GONE
        setPadding(dp(10), dp(4), dp(10), dp(4))
    }
    private val bannerText = TextView(context).apply {
        typeface = CallistoTypefaces.primaryMedium
        textSize = 11.5f
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val bannerBtn1 = createPill("Share", "Share via Android") {}
    private val bannerBtn2 = createPill("Link", "Copy link") {}
    private val bannerBtnClose = createPill("×", "Dismiss") {
        triggerHaptic()
        onDismissFallbackClick?.invoke()
    }

    private val secondaryStripScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
    }
    private val secondaryStripContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(3), dp(8), dp(3))
    }

    private val skinToneStripScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
        visibility = GONE
    }
    private val skinToneStripContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(2), dp(8), dp(4))
    }
    private val skinToneButtons: Map<EmojiSkinTonePreference, TextView>

    private val contentFrame = FrameLayout(context)
    private val gridScroll = ScrollView(context).apply {
        isVerticalScrollBarEnabled = true
        overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
    }
    private val gridContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(dp(8), dp(4), dp(8), dp(8))
    }
    private val previewContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        visibility = GONE
        setPadding(dp(16), dp(10), dp(16), dp(10))
    }

    private enum class GifSpecialFilter { SEARCH_OR_TRENDING, RECENT, FAVORITES }
    private enum class StickerSpecialTab { PACK, RECENT, FAVORITES }

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.TRANSPARENT)

        val tabContainer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tabButtons = MediaPanelTab.entries.associateWith { tab ->
            TextView(context).apply {
                text = tab.label
                typeface = CallistoTypefaces.primaryMedium
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(5), dp(10), dp(5))
                isClickable = true
                contentDescription = "${tab.label} tab"
                setButtonRole(this)
                setOnClickListener {
                    triggerHaptic()
                    onTabSelected?.invoke(tab)
                }
                tabContainer.addView(
                    this,
                    LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply { marginEnd = dp(4) },
                )
            }
        }
        headerRow.addView(tabContainer, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        listOf(searchBtn, backspaceBtn, closeBtn).forEach { btn ->
            headerRow.addView(
                btn,
                LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply { marginStart = dp(4) },
            )
        }
        addView(headerRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        bannerRow.addView(bannerText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bannerRow.addView(bannerBtn1, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginStart = dp(6) })
        bannerRow.addView(bannerBtn2, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginStart = dp(4) })
        bannerRow.addView(bannerBtnClose, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginStart = dp(4) })
        addView(bannerRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        secondaryStripScroll.addView(
            secondaryStripContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        addView(secondaryStripScroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        skinToneButtons = EmojiSkinTonePreference.entries.associateWith { tone ->
            TextView(context).apply {
                text = tone.swatch
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(2), dp(8), dp(2))
                isClickable = true
                contentDescription = "Skin tone ${tone.displayName}"
                setButtonRole(this)
                setOnClickListener {
                    triggerHaptic()
                    onSkinToneSelected?.invoke(tone)
                }
                skinToneStripContainer.addView(
                    this,
                    LayoutParams(dp(34), dp(26)).apply { marginEnd = dp(4) },
                )
            }
        }
        skinToneStripScroll.addView(
            skinToneStripContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        addView(skinToneStripScroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        gridScroll.addView(
            gridContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        contentFrame.addView(
            gridScroll,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        contentFrame.addView(
            previewContainer,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        addView(contentFrame, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun attachScope(scope: CoroutineScope) {
        coroutineScope = scope
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            headerRow.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
            bannerRow.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
            secondaryStripScroll.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
            skinToneStripScroll.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
            lastContentSignature = null
            lastRenderedState?.let { renderState(it) }
        }
    }

    fun renderState(state: MediaPanelState) {
        val visualTokens = tokens
        val previous = lastRenderedState
        lastRenderedState = state

        if (visualTokens != null) {
            styleHeader(state, visualTokens)
            renderBanner(state, visualTokens)
            styleSkinToneStrip(state, visualTokens)
        }

        val sig = listOf(
            state.activeTab,
            state.isSensitiveField,
            state.searchQuery,
            state.selectedEmojiCategory,
            state.skinTone,
            state.showRecentEmojis,
            state.emojis,
            state.gifQuery,
            state.gifLoadingState,
            state.gifResults,
            state.gifSuggestions,
            state.recentGifs,
            state.favoriteGifs,
            state.previewGif,
            gifFilterMode,
            state.selectedStickerPackId,
            state.stickerPacks,
            state.recentStickers,
            state.favoriteStickers,
            state.previewSticker,
            stickerSpecialTab,
            resources.configuration.orientation,
        )
        if (sig == lastContentSignature && previous != null) {
            return
        }
        lastContentSignature = sig
        cancelImageJobs()

        val vt = visualTokens ?: return
        skinToneStripScroll.visibility = if (state.activeTab == MediaPanelTab.EMOJI && !state.isSensitiveField) {
            VISIBLE
        } else {
            GONE
        }

        when {
            state.isSensitiveField -> {
                secondaryStripContainer.removeAllViews()
                previewContainer.visibility = GONE
                gridScroll.visibility = VISIBLE
                gridContainer.removeAllViews()
                gridContainer.addView(
                    buildMessageCard("Media picker is disabled in password and sensitive fields.", vt),
                )
            }

            state.activeTab == MediaPanelTab.EMOJI -> {
                renderEmojiCategoryStrip(state, vt)
                previewContainer.visibility = GONE
                gridScroll.visibility = VISIBLE
                renderEmojiGrid(state, vt)
            }

            state.activeTab == MediaPanelTab.GIF -> {
                renderGifCategoryStrip(state, vt)
                val preview = state.previewGif
                if (preview != null) {
                    gridScroll.visibility = GONE
                    previewContainer.visibility = VISIBLE
                    renderGifPreview(preview, vt)
                } else {
                    previewContainer.visibility = GONE
                    gridScroll.visibility = VISIBLE
                    renderGifBody(state, vt)
                }
            }

            state.activeTab == MediaPanelTab.STICKERS -> {
                renderStickerPackStrip(state, vt)
                val preview = state.previewSticker
                if (preview != null) {
                    gridScroll.visibility = GONE
                    previewContainer.visibility = VISIBLE
                    renderStickerPreview(preview, vt)
                } else {
                    previewContainer.visibility = GONE
                    gridScroll.visibility = VISIBLE
                    renderStickerBody(state, vt)
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        cancelImageJobs()
        super.onDetachedFromWindow()
    }

    private fun styleHeader(state: MediaPanelState, vt: KeyboardVisualTokens) {
        tabButtons.forEach { (tab, view) ->
            stylePillView(view, active = tab == state.activeTab, vt = vt)
        }
        stylePillView(searchBtn, active = state.isSearchActive || state.searchQuery.isNotBlank(), vt = vt)
        backspaceBtn.visibility = if (state.activeTab == MediaPanelTab.EMOJI) VISIBLE else GONE
        stylePillView(backspaceBtn, active = false, vt = vt)
        stylePillView(closeBtn, active = false, vt = vt)
    }

    private fun styleSkinToneStrip(state: MediaPanelState, vt: KeyboardVisualTokens) {
        skinToneButtons.forEach { (tone, view) ->
            stylePillView(view, active = tone == state.skinTone, vt = vt)
        }
    }

    private fun renderBanner(state: MediaPanelState, vt: KeyboardVisualTokens) {
        val fallback = state.fallbackPrompt
        when {
            fallback != null -> {
                bannerRow.visibility = VISIBLE
                bannerText.text = "App doesn't accept ${fallback.mimeType}. Send via:"
                bannerText.setTextColor(vt.primaryTextArgb)
                if (!fallback.shareUriString.isNullOrBlank()) {
                    bannerBtn1.visibility = VISIBLE
                    bannerBtn1.text = "Share"
                    bannerBtn1.setOnClickListener {
                        triggerHaptic()
                        onShareFallbackClick?.invoke()
                    }
                    stylePillView(bannerBtn1, active = true, vt = vt)
                } else {
                    bannerBtn1.visibility = GONE
                }
                if (!fallback.linkUrl.isNullOrBlank()) {
                    bannerBtn2.visibility = VISIBLE
                    bannerBtn2.text = "Copy Link"
                    bannerBtn2.setOnClickListener {
                        triggerHaptic()
                        onCopyLinkFallbackClick?.invoke()
                    }
                    stylePillView(bannerBtn2, active = false, vt = vt)
                } else {
                    bannerBtn2.visibility = GONE
                }
                bannerBtnClose.visibility = VISIBLE
                stylePillView(bannerBtnClose, active = false, vt = vt)
            }

            state.searchQuery.isNotBlank() && !state.isSearchActive -> {
                bannerRow.visibility = VISIBLE
                bannerText.text = "Filter: \"${state.searchQuery}\""
                bannerText.setTextColor(vt.accentArgb)
                bannerBtn1.visibility = VISIBLE
                bannerBtn1.text = "Clear"
                bannerBtn1.setOnClickListener {
                    triggerHaptic()
                    onSearchClearClick?.invoke()
                }
                stylePillView(bannerBtn1, active = false, vt = vt)
                bannerBtn2.visibility = GONE
                bannerBtnClose.visibility = GONE
            }

            !state.statusMessage.isNullOrBlank() -> {
                bannerRow.visibility = VISIBLE
                bannerText.text = state.statusMessage
                bannerText.setTextColor(vt.accentArgb)
                bannerBtn1.visibility = GONE
                bannerBtn2.visibility = GONE
                bannerBtnClose.visibility = GONE
            }

            else -> bannerRow.visibility = GONE
        }
    }

    private fun renderEmojiCategoryStrip(state: MediaPanelState, vt: KeyboardVisualTokens) {
        secondaryStripContainer.removeAllViews()
        val cats = buildList {
            if (state.showRecentEmojis) add(EmojiCategory.FREQUENTLY_USED)
            add(EmojiCategory.FAVORITES)
            addAll(EmojiCategory.standardCategories)
        }
        cats.forEach { cat ->
            val pill = createPill(cat.icon, cat.label) {
                triggerHaptic()
                onEmojiCategorySelected?.invoke(cat)
            }
            stylePillView(pill, active = state.searchQuery.isBlank() && cat == state.selectedEmojiCategory, vt = vt)
            secondaryStripContainer.addView(
                pill,
                LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) },
            )
        }
    }

    private fun renderEmojiGrid(state: MediaPanelState, vt: KeyboardVisualTokens) {
        gridContainer.removeAllViews()
        if (state.selectedEmojiCategory == EmojiCategory.FREQUENTLY_USED &&
            state.searchQuery.isBlank() &&
            state.recentEmojis.isNotEmpty()
        ) {
            val clearRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.END
                setPadding(0, 0, 0, dp(4))
            }
            val hint = TextView(context).apply {
                text = "Tap to insert · Hold to remove"
                textSize = 11f
                setTextColor(vt.secondaryTextArgb)
            }
            val clearBtn = createPill("Clear Recent", "Clear recent emojis") {
                triggerHaptic()
                onClearRecentEmojisClick?.invoke()
            }
            stylePillView(clearBtn, active = false, vt = vt)
            clearRow.addView(hint, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            clearRow.addView(clearBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(24)))
            gridContainer.addView(clearRow)
        }

        val list = state.emojis
        if (list.isEmpty()) {
            val msg = when {
                state.searchQuery.isNotBlank() -> "No emojis match \"${state.searchQuery}\"."
                state.selectedEmojiCategory == EmojiCategory.FREQUENTLY_USED ->
                    "No recently used emojis yet. Tap any emoji to track it here."
                state.selectedEmojiCategory == EmojiCategory.FAVORITES ->
                    "No favorite emojis yet. Long-press any emoji to bookmark it."
                else -> "No emojis in this category."
            }
            gridContainer.addView(buildMessageCard(msg, vt))
            return
        }

        val cols = if (isLandscape()) 12 else 8
        list.chunked(cols).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(2)
                }
            }
            for (i in 0 until cols) {
                val item = chunk.getOrNull(i)
                if (item == null) {
                    row.addView(View(context), LayoutParams(0, dp(40), 1f))
                } else {
                    val cell = TextView(context).apply {
                        text = item.unicode
                        textSize = 22f * vt.fontScale.coerceIn(0.85f, 1.15f)
                        gravity = Gravity.CENTER
                        isClickable = true
                        isLongClickable = true
                        contentDescription = if (item.isFavorite) "${item.name} (favorite)" else item.name
                        setButtonRole(this)
                        background = GradientDrawable().apply {
                            cornerRadius = dp(6).toFloat()
                            setColor(if (item.isFavorite) Color.argb(38, Color.red(vt.accentArgb), Color.green(vt.accentArgb), Color.blue(vt.accentArgb)) else Color.TRANSPARENT)
                        }
                        setOnClickListener {
                            triggerHaptic()
                            onEmojiClick?.invoke(item)
                        }
                        setOnLongClickListener {
                            triggerHaptic()
                            if (state.selectedEmojiCategory == EmojiCategory.FREQUENTLY_USED && state.searchQuery.isBlank()) {
                                onRemoveRecentEmojiClick?.invoke(item)
                            } else {
                                onEmojiFavoriteToggleClick?.invoke(item)
                            }
                            true
                        }
                    }
                    row.addView(cell, LayoutParams(0, dp(40), 1f))
                }
            }
            gridContainer.addView(row)
        }
    }

    private fun renderGifCategoryStrip(state: MediaPanelState, vt: KeyboardVisualTokens) {
        secondaryStripContainer.removeAllViews()
        val recentBtn = createPill("🕒", "Recent GIFs") {
            triggerHaptic()
            gifFilterMode = GifSpecialFilter.RECENT
            lastContentSignature = null
            renderState(state)
        }
        stylePillView(recentBtn, active = gifFilterMode == GifSpecialFilter.RECENT, vt = vt)
        secondaryStripContainer.addView(
            recentBtn,
            LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) },
        )

        val favBtn = createPill("★", "Favorite GIFs") {
            triggerHaptic()
            gifFilterMode = GifSpecialFilter.FAVORITES
            lastContentSignature = null
            renderState(state)
        }
        stylePillView(favBtn, active = gifFilterMode == GifSpecialFilter.FAVORITES, vt = vt)
        secondaryStripContainer.addView(
            favBtn,
            LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) },
        )

        state.gifCategories.forEach { cat ->
            val active = gifFilterMode == GifSpecialFilter.SEARCH_OR_TRENDING && (
                (cat.query == "trending" && state.gifQuery.isBlank()) ||
                    state.gifQuery.equals(cat.query, ignoreCase = true)
                )
            val pill = createPill(cat.label, "Search ${cat.label} GIFs") {
                triggerHaptic()
                gifFilterMode = GifSpecialFilter.SEARCH_OR_TRENDING
                onGifCategoryClick?.invoke(cat.query)
            }
            stylePillView(pill, active = active, vt = vt)
            secondaryStripContainer.addView(
                pill,
                LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) },
            )
        }
    }

    private fun renderGifBody(state: MediaPanelState, vt: KeyboardVisualTokens) {
        gridContainer.removeAllViews()
        val displayed = when (gifFilterMode) {
            GifSpecialFilter.RECENT -> state.recentGifs
            GifSpecialFilter.FAVORITES -> state.favoriteGifs
            GifSpecialFilter.SEARCH_OR_TRENDING -> state.gifResults
        }

        if (gifFilterMode == GifSpecialFilter.SEARCH_OR_TRENDING) {
            if (state.gifSuggestions.isNotEmpty()) {
                val sugRow = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    setPadding(0, 0, 0, dp(4))
                }
                state.gifSuggestions.take(4).forEach { s ->
                    val pill = createPill(s, "Search $s") {
                        triggerHaptic()
                        onGifCategoryClick?.invoke(s)
                    }
                    stylePillView(pill, active = false, vt = vt)
                    sugRow.addView(pill, LayoutParams(LayoutParams.WRAP_CONTENT, dp(24)).apply { marginEnd = dp(4) })
                }
                gridContainer.addView(sugRow)
            }

            when (val load = state.gifLoadingState) {
                is MediaLoadingState.Loading -> {
                    if (displayed.isEmpty()) {
                        gridContainer.addView(buildMessageCard("Searching GIFs...", vt))
                        return
                    }
                }
                is MediaLoadingState.Error -> {
                    val card = LinearLayout(context).apply {
                        orientation = VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        background = createCardDrawable(vt, highlighted = false)
                    }
                    val txt = TextView(context).apply {
                        text = load.error.userMessage
                        textSize = 12.5f
                        gravity = Gravity.CENTER
                        setTextColor(vt.secondaryTextArgb)
                    }
                    val retry = createPill("Retry", "Retry GIF search") {
                        triggerHaptic()
                        onGifRetryClick?.invoke()
                    }
                    stylePillView(retry, active = true, vt = vt)
                    card.addView(txt)
                    card.addView(retry, LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply { topMargin = dp(8) })
                    gridContainer.addView(card)
                    return
                }
                else -> Unit
            }
        }

        if (displayed.isEmpty()) {
            val emptyMsg = when (gifFilterMode) {
                GifSpecialFilter.RECENT -> "No recently inserted GIFs yet."
                GifSpecialFilter.FAVORITES -> "No favorite GIFs yet."
                GifSpecialFilter.SEARCH_OR_TRENDING ->
                    if (state.gifQuery.isNotBlank()) "No GIFs found for \"${state.gifQuery}\"."
                    else "Tap a category or 🔍 Search to browse GIFs."
            }
            gridContainer.addView(buildMessageCard(emptyMsg, vt))
            return
        }

        val cols = if (isLandscape()) 3 else 2
        displayed.chunked(cols).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            for (i in 0 until cols) {
                val gif = chunk.getOrNull(i)
                if (gif == null) {
                    row.addView(View(context), LayoutParams(0, dp(88), 1f))
                } else {
                    row.addView(
                        buildGifCard(gif, vt),
                        LayoutParams(0, dp(90), 1f).apply {
                            if (i < cols - 1) marginEnd = dp(6)
                        },
                    )
                }
            }
            gridContainer.addView(row)
        }

        if (gifFilterMode == GifSpecialFilter.SEARCH_OR_TRENDING && state.gifHasMore) {
            val loadMore = createPill("Load More GIFs", "Load more GIF results") {
                triggerHaptic()
                onGifLoadMoreClick?.invoke()
            }
            stylePillView(loadMore, active = false, vt = vt)
            gridContainer.addView(
                loadMore,
                LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    topMargin = dp(4)
                },
            )
        }
    }

    private fun buildGifCard(gif: GifItem, vt: KeyboardVisualTokens): View {
        val frame = FrameLayout(context).apply {
            background = createCardDrawable(vt, highlighted = gif.isFavorite)
            isClickable = true
            contentDescription = gif.contentDescription
            setButtonRole(this)
            setOnClickListener {
                triggerHaptic()
                onGifSelectForPreview?.invoke(gif)
            }
        }
        val image = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        val badge = TextView(context).apply {
            text = "GIF"
            textSize = 9f
            setPadding(dp(5), dp(1), dp(5), dp(1))
            setTextColor(vt.accentArgb)
            setBackgroundColor(Color.argb(165, 0, 0, 0))
        }
        val label = TextView(context).apply {
            text = gif.title
            textSize = 10.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(6), dp(2), dp(6), dp(2))
            setTextColor(vt.primaryTextArgb)
            setBackgroundColor(Color.argb(145, 0, 0, 0))
        }
        frame.addView(image, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        frame.addView(badge, FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
        frame.addView(label, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))

        val loader = onLoadGifThumbnail
        if (loader != null) {
            val job = coroutineScope.launch {
                val bmp = loader(gif.previewUrl)
                if (bmp != null && !bmp.isRecycled) {
                    image.setImageBitmap(bmp)
                }
            }
            activeImageJobs.add(job)
        }
        return frame
    }

    private fun renderGifPreview(gif: GifItem, vt: KeyboardVisualTokens) {
        previewContainer.removeAllViews()
        val img = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = createCardDrawable(vt, highlighted = true)
        }
        val previewFileLoader = onLoadGifPreviewFile
        val loader = onLoadGifThumbnail
        if (previewFileLoader != null || loader != null) {
            val job = coroutineScope.launch {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && previewFileLoader != null) {
                    val file = previewFileLoader(gif)
                    if (file != null && file.exists()) {
                        val drawable = runCatching {
                            ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
                        }.getOrNull()
                        if (drawable != null) {
                            img.setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                            return@launch
                        }
                    }
                }
                val bmp = loader?.invoke(gif.previewUrl)
                if (bmp != null && !bmp.isRecycled) img.setImageBitmap(bmp)
            }
            activeImageJobs.add(job)
        }
        val titleView = TextView(context).apply {
            text = "${gif.title}${if (gif.attributionText.isNotBlank()) " · ${gif.attributionText}" else ""}"
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(vt.secondaryTextArgb)
        }
        val actionRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        val insertBtn = createPill("Send GIF", "Insert ${gif.title}") {
            triggerHaptic()
            onGifInsertClick?.invoke(gif)
        }
        val favBtn = createPill(if (gif.isFavorite) "★ Saved" else "☆ Save", "Toggle favorite GIF") {
            triggerHaptic()
            onGifFavoriteToggleClick?.invoke(gif)
        }
        val backBtn = createPill("Back", "Back to GIF grid") {
            triggerHaptic()
            onGifDismissPreview?.invoke()
        }
        stylePillView(insertBtn, active = true, vt = vt)
        stylePillView(favBtn, active = gif.isFavorite, vt = vt)
        stylePillView(backBtn, active = false, vt = vt)

        actionRow.addView(insertBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply { marginEnd = dp(5) })
        actionRow.addView(favBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply { marginEnd = dp(5) })
        actionRow.addView(backBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)))

        val detailsCol = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        detailsCol.addView(titleView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        detailsCol.addView(actionRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        val cardRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        cardRow.addView(img, LayoutParams(dp(84), dp(84)).apply { marginEnd = dp(10) })
        cardRow.addView(detailsCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        previewContainer.addView(cardRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private fun renderStickerPackStrip(state: MediaPanelState, vt: KeyboardVisualTokens) {
        secondaryStripContainer.removeAllViews()
        val recPill = createPill("🕒 Recent", "Recent stickers") {
            triggerHaptic()
            stickerSpecialTab = StickerSpecialTab.RECENT
            lastContentSignature = null
            renderState(state)
        }
        stylePillView(recPill, active = stickerSpecialTab == StickerSpecialTab.RECENT, vt = vt)
        secondaryStripContainer.addView(recPill, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) })

        val favPill = createPill("★ Fav", "Favorite stickers") {
            triggerHaptic()
            stickerSpecialTab = StickerSpecialTab.FAVORITES
            lastContentSignature = null
            renderState(state)
        }
        stylePillView(favPill, active = stickerSpecialTab == StickerSpecialTab.FAVORITES, vt = vt)
        secondaryStripContainer.addView(favPill, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) })

        state.stickerPacks.forEach { pack ->
            val pill = createPill("${pack.badgeEmoji} ${pack.name}", "${pack.name} sticker pack") {
                triggerHaptic()
                stickerSpecialTab = StickerSpecialTab.PACK
                onStickerPackSelected?.invoke(pack.id)
            }
            stylePillView(
                pill,
                active = stickerSpecialTab == StickerSpecialTab.PACK && pack.id == state.selectedStickerPackId,
                vt = vt,
            )
            secondaryStripContainer.addView(pill, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(4) })
        }
    }

    private fun renderStickerBody(state: MediaPanelState, vt: KeyboardVisualTokens) {
        gridContainer.removeAllViews()
        val query = state.searchQuery.trim()
        val baseStickers = when {
            query.isNotEmpty() -> state.stickerPacks.flatMap { it.stickers }.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                    it.subtitle.contains(query, ignoreCase = true)
            }
            stickerSpecialTab == StickerSpecialTab.RECENT -> state.recentStickers
            stickerSpecialTab == StickerSpecialTab.FAVORITES -> state.favoriteStickers
            else -> state.stickerPacks.firstOrNull { it.id == state.selectedStickerPackId }?.stickers.orEmpty()
        }

        if (baseStickers.isEmpty()) {
            val msg = when {
                query.isNotEmpty() -> "No stickers match \"$query\"."
                stickerSpecialTab == StickerSpecialTab.RECENT -> "No recently used stickers yet."
                stickerSpecialTab == StickerSpecialTab.FAVORITES -> "No favorite stickers yet."
                state.selectedStickerPackId == BuiltInStickerCatalog.CUSTOM_PACK_ID ->
                    "No custom stickers imported yet. Add PNG/WebP images in Settings → Media."
                else -> "This sticker pack has no items."
            }
            gridContainer.addView(buildMessageCard(msg, vt))
            return
        }

        val cols = if (isLandscape()) 5 else 3
        baseStickers.chunked(cols).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            for (i in 0 until cols) {
                val sticker = chunk.getOrNull(i)
                if (sticker == null) {
                    row.addView(View(context), LayoutParams(0, dp(88), 1f))
                } else {
                    row.addView(
                        buildStickerCard(sticker, vt),
                        LayoutParams(0, dp(88), 1f).apply {
                            if (i < cols - 1) marginEnd = dp(6)
                        },
                    )
                }
            }
            gridContainer.addView(row)
        }
    }

    private fun buildStickerCard(sticker: Sticker, vt: KeyboardVisualTokens): View {
        val card = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = createCardDrawable(vt, highlighted = sticker.isFavorite)
            isClickable = true
            isLongClickable = true
            contentDescription = "Send sticker ${sticker.displayName}"
            setButtonRole(this)
            setOnClickListener {
                triggerHaptic()
                onStickerInsertClick?.invoke(sticker)
            }
            setOnLongClickListener {
                triggerHaptic()
                onStickerSelectForPreview?.invoke(sticker)
                true
            }
        }
        val image = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val fallbackLabel = TextView(context).apply {
            text = "${sticker.badgeEmoji} ${sticker.displayName}"
            textSize = 11f
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(vt.primaryTextArgb)
        }
        card.addView(image, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        card.addView(fallbackLabel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val loader = onLoadStickerThumbnail
        if (loader != null) {
            val job = coroutineScope.launch {
                val bmp = loader(sticker)
                if (bmp != null && !bmp.isRecycled) {
                    image.setImageBitmap(bmp)
                }
            }
            activeImageJobs.add(job)
        }
        return card
    }

    private fun renderStickerPreview(sticker: Sticker, vt: KeyboardVisualTokens) {
        previewContainer.removeAllViews()
        val image = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = createCardDrawable(vt, highlighted = true)
        }
        val loader = onLoadStickerThumbnail
        if (loader != null) {
            val job = coroutineScope.launch {
                val bmp = loader(sticker)
                if (bmp != null && !bmp.isRecycled) image.setImageBitmap(bmp)
            }
            activeImageJobs.add(job)
        }
        val titleView = TextView(context).apply {
            text = "${sticker.displayName}${if (sticker.subtitle.isNotBlank()) " · ${sticker.subtitle}" else ""}"
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(vt.primaryTextArgb)
        }
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        val insertBtn = createPill("Send", "Insert ${sticker.displayName}") {
            triggerHaptic()
            onStickerInsertClick?.invoke(sticker)
        }
        val favBtn = createPill(if (sticker.isFavorite) "★ Saved" else "☆ Fav", "Favorite sticker") {
            triggerHaptic()
            onStickerFavoriteToggleClick?.invoke(sticker)
        }
        val backBtn = createPill("Back", "Back to sticker pack") {
            triggerHaptic()
            onStickerDismissPreview?.invoke()
        }
        stylePillView(insertBtn, active = true, vt = vt)
        stylePillView(favBtn, active = sticker.isFavorite, vt = vt)
        stylePillView(backBtn, active = false, vt = vt)

        row.addView(insertBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply { marginEnd = dp(5) })
        row.addView(favBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply { marginEnd = dp(5) })
        row.addView(backBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)))

        val detailsCol = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        detailsCol.addView(titleView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        detailsCol.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })

        val cardRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        cardRow.addView(image, LayoutParams(dp(76), dp(76)).apply { marginEnd = dp(10) })
        cardRow.addView(detailsCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        previewContainer.addView(cardRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private fun buildMessageCard(message: String, vt: KeyboardVisualTokens): View =
        TextView(context).apply {
            text = message
            typeface = CallistoTypefaces.secondaryRegular
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(vt.secondaryTextArgb)
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }

    private fun createPill(label: String, accessibility: String, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            typeface = CallistoTypefaces.primaryMedium
            textSize = 11.5f
            gravity = Gravity.CENTER
            minWidth = dp(30)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            isClickable = true
            contentDescription = accessibility
            setButtonRole(this)
            setOnClickListener { onClick() }
        }

    private fun stylePillView(view: TextView, active: Boolean, vt: KeyboardVisualTokens) {
        view.setTextColor(if (active) 0xFFFFFFFF.toInt() else vt.primaryTextArgb)
        view.background = GradientDrawable().apply {
            cornerRadius = dp(7).toFloat()
            setColor(if (active) vt.accentArgb else vt.functionalKeyArgb)
            if (!active) setStroke(dp(1), vt.keyStrokeArgb)
        }
    }

    private fun createCardDrawable(vt: KeyboardVisualTokens, highlighted: Boolean): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = (vt.keyCornerRadiusDp * density).coerceIn(dp(5).toFloat(), dp(12).toFloat())
            setColor(vt.standardKeyArgb)
            setStroke(dp(1), if (highlighted) vt.accentArgb else vt.keyStrokeArgb)
        }

    private fun setButtonRole(view: View) {
        view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        ViewCompat.setAccessibilityDelegate(
            view,
            object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfoCompat,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                }
            },
        )
    }

    private fun cancelImageJobs() {
        activeImageJobs.forEach { it.cancel() }
        activeImageJobs.clear()
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    private fun triggerHaptic() {
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
