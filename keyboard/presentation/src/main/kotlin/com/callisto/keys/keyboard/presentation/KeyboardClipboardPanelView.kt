package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.clipboard.history.ClipboardFormatter
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardState
import com.callisto.keys.core.clipboard.model.ClipboardTab
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.domain.model.ClipboardViewDensity
import kotlin.math.roundToInt

/**
 * Compact, theme-reactive clipboard & snippet browser rendered directly inside
 * [CallistoKeyboardView] using [KeyboardVisualTokens] with zero hardcoded colors.
 */
class KeyboardClipboardPanelView(context: Context) : LinearLayout(context) {

    var onTabSelected: ((ClipboardTab) -> Unit)? = null
    var onSearchToggleClick: (() -> Unit)? = null
    var onSearchClearClick: (() -> Unit)? = null
    var onManualCaptureClick: (() -> Unit)? = null
    var onTogglePauseClick: (() -> Unit)? = null
    var onClearRequestedClick: (() -> Unit)? = null
    var onClearConfirmedClick: ((preservePinned: Boolean) -> Unit)? = null
    var onClearCancelledClick: (() -> Unit)? = null
    var onCloseClick: (() -> Unit)? = null
    var onPasteItemClick: ((ClipboardItem) -> Unit)? = null
    var onPasteSnippetClick: ((TextSnippet) -> Unit)? = null
    var onPinToggleClick: ((ClipboardItem) -> Unit)? = null
    var onFavoriteToggleClick: ((ClipboardItem) -> Unit)? = null
    var onDeleteItemClick: ((ClipboardItem) -> Unit)? = null
    var onUndoDeleteClick: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private var tokens: KeyboardVisualTokens? = null
    private var hapticEnabled: Boolean = true
    private var lastRenderedState: ClipboardState? = null
    private var lastListSignature: Any? = null

    private val headerRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
    }

    private val tabScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
    }
    private val tabContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val tabViews: Map<ClipboardTab, TextView>

    private val searchBtn = createActionBadge("🔍", "Search clipboard history") {
        triggerHaptic()
        onSearchToggleClick?.invoke()
    }
    private val captureBtn = createActionBadge("+", "Save current clipboard text") {
        triggerHaptic()
        onManualCaptureClick?.invoke()
    }
    private val pauseBtn = createActionBadge("⏸", "Pause or resume capture") {
        triggerHaptic()
        onTogglePauseClick?.invoke()
    }
    private val clearBtn = createActionBadge("🗑", "Clear clipboard history") {
        triggerHaptic()
        onClearRequestedClick?.invoke()
    }
    private val closeBtn = createActionBadge("ABC", "Return to keyboard") {
        triggerHaptic()
        onCloseClick?.invoke()
    }

    private val bannerContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        visibility = GONE
        setPadding(dp(10), dp(4), dp(10), dp(4))
    }
    private val bannerTextView = TextView(context).apply {
        typeface = CallistoTypefaces.primaryMedium
        textSize = 11.5f
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private val bannerAction1 = createActionBadge("Undo", "Confirm action") {}
    private val bannerAction2 = createActionBadge("Cancel", "Cancel action") {}

    private val contentFrame = FrameLayout(context)
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = true
        overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
    }
    private val listContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(dp(8), dp(2), dp(8), dp(6))
    }
    private val emptyStateText = TextView(context).apply {
        typeface = CallistoTypefaces.secondaryRegular
        textSize = 13f
        gravity = Gravity.CENTER
        setPadding(dp(20), dp(16), dp(20), dp(16))
        visibility = GONE
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.TRANSPARENT)

        tabViews = ClipboardTab.entries.associateWith { tab ->
            TextView(context).apply {
                text = tab.shortLabel
                typeface = CallistoTypefaces.primaryMedium
                textSize = 11.5f
                gravity = Gravity.CENTER
                setPadding(dp(9), dp(5), dp(9), dp(5))
                isClickable = true
                contentDescription = "${tab.shortLabel} clipboard tab"
                setButtonAccessibility(this)
                setOnClickListener {
                    triggerHaptic()
                    onTabSelected?.invoke(tab)
                }
                val lp = LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply {
                    marginEnd = dp(4)
                }
                tabContainer.addView(this, lp)
            }
        }
        tabScroll.addView(
            tabContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        headerRow.addView(tabScroll, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        listOf(searchBtn, captureBtn, pauseBtn, clearBtn, closeBtn).forEach { btn ->
            val lp = LayoutParams(LayoutParams.WRAP_CONTENT, dp(28)).apply {
                marginStart = dp(4)
            }
            headerRow.addView(btn, lp)
        }
        addView(headerRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        bannerContainer.addView(bannerTextView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bannerContainer.addView(bannerAction1, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply {
            marginStart = dp(6)
        })
        bannerContainer.addView(bannerAction2, LayoutParams(LayoutParams.WRAP_CONTENT, dp(26)).apply {
            marginStart = dp(4)
        })
        addView(bannerContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        scrollView.addView(
            listContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        contentFrame.addView(
            scrollView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        contentFrame.addView(
            emptyStateText,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        addView(contentFrame, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            restyleStaticControls(visualTokens)
            lastListSignature = null
            lastRenderedState?.let { renderState(it) }
        }
    }

    fun renderState(state: ClipboardState) {
        val visualTokens = tokens
        val previous = lastRenderedState
        lastRenderedState = state

        if (visualTokens != null) {
            styleTabPills(state.activeTab, visualTokens)
            styleActionPill(searchBtn, active = state.isSearchActive || state.searchQuery.isNotEmpty(), visualTokens)
            styleActionPill(captureBtn, active = false, visualTokens)
            pauseBtn.text = if (state.isCapturePaused) "▶" else "⏸"
            pauseBtn.contentDescription = if (state.isCapturePaused) "Resume capture" else "Pause capture"
            styleActionPill(pauseBtn, active = state.isCapturePaused, visualTokens)
            styleActionPill(clearBtn, active = state.clearConfirmationPending, visualTokens)
            styleActionPill(closeBtn, active = false, visualTokens)
            renderBanner(state, visualTokens)
        }

        val itemsToRender: List<Any> = when {
            state.isSensitiveField -> emptyList()
            state.activeTab == ClipboardTab.RECENT -> state.recentItems.take(MAX_RENDERED_CARDS)
            state.activeTab == ClipboardTab.PINNED -> state.pinnedItems.take(MAX_RENDERED_CARDS)
            state.activeTab == ClipboardTab.FAVORITES -> state.favoriteItems.take(MAX_RENDERED_CARDS)
            state.activeTab == ClipboardTab.SNIPPETS -> state.snippets.take(MAX_RENDERED_CARDS)
            else -> emptyList()
        }

        val sig = listOf(
            state.activeTab,
            state.isSensitiveField,
            state.isHistoryEnabled,
            state.isCapturePaused,
            state.searchQuery,
            state.viewDensity,
            state.showTimestamps,
            itemsToRender,
        )
        if (sig == lastListSignature && previous != null) {
            return
        }
        lastListSignature = sig

        if (itemsToRender.isEmpty()) {
            scrollView.visibility = GONE
            emptyStateText.visibility = VISIBLE
            emptyStateText.text = resolveEmptyMessage(state)
            if (visualTokens != null) {
                emptyStateText.setTextColor(visualTokens.secondaryTextArgb)
            }
            listContainer.removeAllViews()
            return
        }

        emptyStateText.visibility = GONE
        scrollView.visibility = VISIBLE
        listContainer.removeAllViews()

        val currentTokens = visualTokens ?: return
        val nowMs = System.currentTimeMillis()
        itemsToRender.forEach { entry ->
            val card = when (entry) {
                is ClipboardItem -> buildHistoryCard(entry, state, currentTokens, nowMs)
                is TextSnippet -> buildSnippetCard(entry, state, currentTokens)
                else -> null
            }
            if (card != null) {
                listContainer.addView(card)
            }
        }
    }

    private fun renderBanner(state: ClipboardState, visualTokens: KeyboardVisualTokens) {
        when {
            state.clearConfirmationPending -> {
                bannerContainer.visibility = VISIBLE
                bannerTextView.text = "Clear unpinned history?"
                bannerTextView.setTextColor(visualTokens.primaryTextArgb)
                bannerAction1.visibility = VISIBLE
                bannerAction1.text = "Clear"
                bannerAction1.contentDescription = "Confirm clear unpinned history"
                bannerAction1.setOnClickListener {
                    triggerHaptic()
                    onClearConfirmedClick?.invoke(true)
                }
                bannerAction2.visibility = VISIBLE
                bannerAction2.text = "Cancel"
                bannerAction2.contentDescription = "Cancel clear"
                bannerAction2.setOnClickListener {
                    triggerHaptic()
                    onClearCancelledClick?.invoke()
                }
                styleActionPill(bannerAction1, active = true, visualTokens)
                styleActionPill(bannerAction2, active = false, visualTokens)
            }

            state.lastDeletedItem != null -> {
                bannerContainer.visibility = VISIBLE
                bannerTextView.text = "Clip removed"
                bannerTextView.setTextColor(visualTokens.secondaryTextArgb)
                bannerAction1.visibility = VISIBLE
                bannerAction1.text = "Undo"
                bannerAction1.contentDescription = "Undo delete clipboard item"
                bannerAction1.setOnClickListener {
                    triggerHaptic()
                    onUndoDeleteClick?.invoke()
                }
                bannerAction2.visibility = GONE
                styleActionPill(bannerAction1, active = true, visualTokens)
            }

            state.searchQuery.isNotEmpty() -> {
                bannerContainer.visibility = VISIBLE
                bannerTextView.text = "Filter: \"${state.searchQuery}\""
                bannerTextView.setTextColor(visualTokens.accentArgb)
                bannerAction1.visibility = VISIBLE
                bannerAction1.text = "Clear"
                bannerAction1.contentDescription = "Clear clipboard search filter"
                bannerAction1.setOnClickListener {
                    triggerHaptic()
                    onSearchClearClick?.invoke()
                }
                bannerAction2.visibility = GONE
                styleActionPill(bannerAction1, active = false, visualTokens)
            }

            !state.statusMessage.isNullOrBlank() -> {
                bannerContainer.visibility = VISIBLE
                bannerTextView.text = state.statusMessage
                bannerTextView.setTextColor(visualTokens.accentArgb)
                bannerAction1.visibility = GONE
                bannerAction2.visibility = GONE
            }

            else -> {
                bannerContainer.visibility = GONE
            }
        }
    }

    private fun buildHistoryCard(
        item: ClipboardItem,
        state: ClipboardState,
        visualTokens: KeyboardVisualTokens,
        nowMs: Long,
    ): View {
        val compact = state.viewDensity == ClipboardViewDensity.COMPACT
        val padV = dp(if (compact) 6 else 9)
        val padH = dp(10)

        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, dp(6), padV)
            background = createCardDrawable(visualTokens, highlighted = item.isPinned)
            isClickable = true
            contentDescription = "Paste clipboard item: ${item.previewText}"
            setButtonAccessibility(this)
            setOnClickListener {
                triggerHaptic()
                onPasteItemClick?.invoke(item)
            }
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(if (compact) 4 else 6)
            }
        }

        val textCol = LinearLayout(context).apply {
            orientation = VERTICAL
        }

        val metaParts = buildList {
            if (item.isPinned) add("Pinned")
            add(item.category.displayLabel)
            if (state.showTimestamps) {
                add(ClipboardFormatter.formatRelativeTime(item.updatedAt, nowMs))
            }
        }
        val metaView = TextView(context).apply {
            text = metaParts.joinToString(" · ")
            typeface = CallistoTypefaces.primaryMedium
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * visualTokens.fontScale.coerceIn(0.85f, 1.2f))
            setTextColor(if (item.isPinned) visualTokens.accentArgb else visualTokens.secondaryTextArgb)
            maxLines = 1
        }
        val bodyView = TextView(context).apply {
            text = item.previewText
            typeface = CallistoTypefaces.secondaryRegular
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (compact) 12.5f else 13.5f) * visualTokens.fontScale.coerceIn(0.85f, 1.2f))
            setTextColor(visualTokens.primaryTextArgb)
            maxLines = if (compact) 1 else 2
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(metaView)
        textCol.addView(bodyView)
        row.addView(textCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val pinBtn = createItemActionIcon(
            label = if (item.isPinned) "📌" else "Pin",
            accessibility = if (item.isPinned) "Unpin clipboard item" else "Pin clipboard item",
            active = item.isPinned,
            visualTokens = visualTokens,
        ) {
            triggerHaptic()
            onPinToggleClick?.invoke(item)
        }
        val favBtn = createItemActionIcon(
            label = if (item.isFavorite) "★" else "☆",
            accessibility = if (item.isFavorite) "Remove favorite" else "Mark favorite",
            active = item.isFavorite,
            visualTokens = visualTokens,
        ) {
            triggerHaptic()
            onFavoriteToggleClick?.invoke(item)
        }
        val delBtn = createItemActionIcon(
            label = "×",
            accessibility = "Delete clipboard item",
            active = false,
            visualTokens = visualTokens,
        ) {
            triggerHaptic()
            onDeleteItemClick?.invoke(item)
        }

        row.addView(pinBtn)
        row.addView(favBtn)
        row.addView(delBtn)
        return row
    }

    private fun buildSnippetCard(
        snippet: TextSnippet,
        state: ClipboardState,
        visualTokens: KeyboardVisualTokens,
    ): View {
        val compact = state.viewDensity == ClipboardViewDensity.COMPACT
        val padV = dp(if (compact) 6 else 9)
        val padH = dp(10)

        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, dp(8), padV)
            background = createCardDrawable(visualTokens, highlighted = snippet.isFavorite)
            isClickable = true
            contentDescription = "Insert snippet ${snippet.title}"
            setButtonAccessibility(this)
            setOnClickListener {
                triggerHaptic()
                onPasteSnippetClick?.invoke(snippet)
            }
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(if (compact) 4 else 6)
            }
        }

        val textCol = LinearLayout(context).apply { orientation = VERTICAL }
        val titleView = TextView(context).apply {
            text = "${if (snippet.isFavorite) "★ " else ""}${snippet.title} · ${snippet.category.displayName}"
            typeface = CallistoTypefaces.primaryMedium
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f * visualTokens.fontScale.coerceIn(0.85f, 1.2f))
            setTextColor(visualTokens.accentArgb)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val bodyView = TextView(context).apply {
            text = ClipboardFormatter.buildPreviewText(snippet.content)
            typeface = CallistoTypefaces.secondaryRegular
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * visualTokens.fontScale.coerceIn(0.85f, 1.2f))
            setTextColor(visualTokens.primaryTextArgb)
            maxLines = if (compact) 1 else 2
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(titleView)
        textCol.addView(bodyView)
        row.addView(textCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val insertBadge = TextView(context).apply {
            text = "Insert"
            typeface = CallistoTypefaces.primaryMedium
            textSize = 11f
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setTextColor(0xFFFFFFFF.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(visualTokens.accentArgb)
            }
        }
        row.addView(insertBadge, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(6)
        })
        return row
    }

    private fun resolveEmptyMessage(state: ClipboardState): String = when {
        state.isSensitiveField -> "Clipboard is disabled in password and sensitive fields for privacy."
        state.activeTab == ClipboardTab.SNIPPETS ->
            if (state.searchQuery.isNotBlank()) "No snippets match \"${state.searchQuery}\"."
            else "No saved snippets yet. Create reusable Sinhala or English snippets in Settings → Text Snippets."
        !state.isHistoryEnabled -> "Clipboard history is turned off. Enable it in Callisto Keys Settings → Clipboard."
        state.searchQuery.isNotBlank() -> "No clipboard items match \"${state.searchQuery}\"."
        state.activeTab == ClipboardTab.PINNED -> "No pinned items yet. Tap Pin on any copied item to keep it permanently."
        state.activeTab == ClipboardTab.FAVORITES -> "No favorite items yet. Tap ☆ on any item to save it to Favorites."
        state.isCapturePaused -> "Capture is paused. Tap + above to save the current clipboard item manually."
        else -> "No recent clips captured yet. Copied text saves automatically while Callisto Keys is open, or tap + to read the current clip."
    }

    private fun restyleStaticControls(visualTokens: KeyboardVisualTokens) {
        headerRow.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
        bannerContainer.setBackgroundColor(visualTokens.toolbarBackgroundArgb)
        styleTabPills(lastRenderedState?.activeTab ?: ClipboardTab.RECENT, visualTokens)
    }

    private fun styleTabPills(activeTab: ClipboardTab, visualTokens: KeyboardVisualTokens) {
        tabViews.forEach { (tab, view) ->
            val selected = tab == activeTab
            view.setTextColor(if (selected) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb)
            view.background = GradientDrawable().apply {
                cornerRadius = dp(7).toFloat()
                setColor(if (selected) visualTokens.accentArgb else visualTokens.functionalKeyArgb)
                if (!selected) {
                    setStroke(dp(1), visualTokens.keyStrokeArgb)
                }
            }
        }
    }

    private fun styleActionPill(view: TextView, active: Boolean, visualTokens: KeyboardVisualTokens) {
        view.setTextColor(if (active) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb)
        view.background = GradientDrawable().apply {
            cornerRadius = dp(7).toFloat()
            setColor(if (active) visualTokens.accentArgb else visualTokens.functionalKeyArgb)
            if (!active) {
                setStroke(dp(1), visualTokens.keyStrokeArgb)
            }
        }
    }

    private fun createCardDrawable(visualTokens: KeyboardVisualTokens, highlighted: Boolean): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = (visualTokens.keyCornerRadiusDp * density).coerceIn(dp(4).toFloat(), dp(12).toFloat())
            setColor(visualTokens.standardKeyArgb)
            setStroke(
                dp(1),
                if (highlighted) visualTokens.accentArgb else visualTokens.keyStrokeArgb,
            )
        }

    private fun createActionBadge(label: String, accessibility: String, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            typeface = CallistoTypefaces.primaryMedium
            textSize = 11.5f
            gravity = Gravity.CENTER
            minWidth = dp(28)
            setPadding(dp(7), dp(3), dp(7), dp(3))
            isClickable = true
            contentDescription = accessibility
            setButtonAccessibility(this)
            setOnClickListener { onClick() }
        }

    private fun createItemActionIcon(
        label: String,
        accessibility: String,
        active: Boolean,
        visualTokens: KeyboardVisualTokens,
        onClick: () -> Unit,
    ): TextView = TextView(context).apply {
        text = label
        typeface = CallistoTypefaces.primaryMedium
        textSize = 12f
        gravity = Gravity.CENTER
        minWidth = dp(32)
        minHeight = dp(32)
        setPadding(dp(6), dp(4), dp(6), dp(4))
        setTextColor(if (active) visualTokens.accentArgb else visualTokens.secondaryTextArgb)
        isClickable = true
        contentDescription = accessibility
        setButtonAccessibility(this)
        setOnClickListener { onClick() }
    }

    private fun setButtonAccessibility(view: View) {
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

    private fun triggerHaptic() {
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun dp(value: Int): Int = (value * density).roundToInt()

    companion object {
        private const val MAX_RENDERED_CARDS = 40
    }
}
