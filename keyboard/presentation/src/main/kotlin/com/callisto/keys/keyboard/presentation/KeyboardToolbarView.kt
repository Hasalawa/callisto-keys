package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardState
import com.callisto.keys.core.clipboard.model.ClipboardTab
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.core.media.model.EmojiItem
import com.callisto.keys.core.media.model.MediaPanelState
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.layout.KeyIcon

/**
 * Top strip housing the compact language mode switcher (`EN` / `සිං` / `සිං Ph`),
 * offline Sinhala suggestion candidate strip, status badges, and cursor controls.
 */
class KeyboardToolbarView(context: Context) : LinearLayout(context) {

    var onCursorMoveClick: ((CursorDirection) -> Unit)? = null
    var onCycleLanguageClick: (() -> Unit)? = null
    var onLanguageModeClick: ((LanguageMode) -> Unit)? = null
    var onCandidateClick: ((WordCandidate) -> Unit)? = null
    var onSuggestionClick: ((AISuggestion) -> Unit)? = null
    var onDismissSuggestionsClick: (() -> Unit)? = null
    var onSentenceAssistClick: ((RewriteStyle) -> Unit)? = null
    var onApplySentenceAssistClick: ((AISuggestion) -> Unit)? = null
    var onDismissSentenceAssistClick: (() -> Unit)? = null
    var onVoiceMicClick: (() -> Unit)? = null
    var onVoiceStopClick: (() -> Unit)? = null
    var onVoiceCancelClick: (() -> Unit)? = null
    var onVoiceConfirmClick: (() -> Unit)? = null
    var onVoiceCycleLanguageClick: (() -> Unit)? = null
    var onVoiceRetryOrPermissionClick: (() -> Unit)? = null
    var onClipboardToggleClick: (() -> Unit)? = null
    var onClipboardSearchDoneClick: (() -> Unit)? = null
    var onClipboardSearchClearClick: (() -> Unit)? = null
    var onClipboardSearchQuickPasteClick: ((ClipboardItem) -> Unit)? = null
    var onClipboardSearchQuickSnippetClick: ((TextSnippet) -> Unit)? = null
    var onMediaToggleClick: (() -> Unit)? = null
    var onMediaSearchDoneClick: (() -> Unit)? = null
    var onMediaSearchClearClick: (() -> Unit)? = null
    var onMediaSearchQuickEmojiClick: ((EmojiItem) -> Unit)? = null

    private val iconRenderer = KeyboardIconRenderer()
    private val density = resources.displayMetrics.density
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val statusLabelView = ToolbarStatusView(context)
    private val globeButton = ToolbarGlobeButton(context) {
        triggerHaptic()
        onCycleLanguageClick?.invoke()
    }
    private val centerSlot = FixedToolbarSlot(context)
    private val modeSwitcherContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val assistEntryPill = ToolbarPillView(context).apply {
        visibility = GONE
        setOnClickListener {
            triggerHaptic()
            onSentenceAssistClick?.invoke(RewriteStyle.GRAMMAR_FIX)
        }
    }
    private val candidateScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val candidateContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var candidateViews: List<ToolbarPillView>? = null
    private var dismissSuggestionsPill: ToolbarPillView? = null
    private var assistTriggerInStripPill: ToolbarPillView? = null
    private var candidateContainerAttached: Boolean = false

    private val sentenceAssistScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val sentenceAssistContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var assistStylePills: Map<RewriteStyle, ToolbarPillView>? = null
    private var assistResultPills: List<ToolbarPillView>? = null
    private var assistClosePill: ToolbarPillView? = null
    private var sentenceAssistAttached: Boolean = false

    private val voiceBarScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val voiceBarContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var voiceLanguagePill: ToolbarPillView? = null
    private var voiceStatusPill: ToolbarPillView? = null
    private var voicePrimaryActionPill: ToolbarPillView? = null
    private var voiceCancelPill: ToolbarPillView? = null
    private var voiceBarAttached: Boolean = false

    private val clipboardSearchScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val clipboardSearchContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var clipQueryPill: ToolbarPillView? = null
    private var clipDonePill: ToolbarPillView? = null
    private var clipQuickMatchPills: List<ToolbarPillView>? = null
    private var clipClearPill: ToolbarPillView? = null
    private var clipboardSearchAttached: Boolean = false

    private val mediaSearchScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val mediaSearchContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var mediaQueryPill: ToolbarPillView? = null
    private var mediaDonePill: ToolbarPillView? = null
    private var mediaQuickMatchPills: List<ToolbarPillView>? = null
    private var mediaClearPill: ToolbarPillView? = null
    private var mediaSearchAttached: Boolean = false

    private val mediaButton = ToolbarMediaButton(context, iconRenderer)
    val mediaButtonView: View
        get() = mediaButton

    private val clipboardButton = ToolbarClipboardButton(context, iconRenderer)
    val clipboardButtonView: View
        get() = clipboardButton

    private val micButton = ToolbarMicButton(context, iconRenderer)
    val micButtonView: View
        get() = micButton

    private val cursorLeftButton = ToolbarCursorButton(
        context = context,
        icon = KeyIcon.CURSOR_LEFT,
        accessibilityLabel = "Move cursor left",
        iconRenderer = iconRenderer,
    )
    private val cursorRightButton = ToolbarCursorButton(
        context = context,
        icon = KeyIcon.CURSOR_RIGHT,
        accessibilityLabel = "Move cursor right",
        iconRenderer = iconRenderer,
    )

    private val modeButtons: Map<LanguageMode, ToolbarPillView>

    private var tokens: KeyboardVisualTokens? = null
    private var hapticEnabled: Boolean = true

    private var renderedSensitive: Boolean? = null
    private var renderedCursorControl: Boolean? = null
    private var renderedLanguageMode: LanguageMode? = null
    private var renderedPhoneticEnabled: Boolean? = null
    private var renderedCandidates: List<WordCandidate> = emptyList()
    private var renderedSmartSuggestions: List<AISuggestion> = emptyList()
    private var renderedSuggestionsEnabled: Boolean? = null
    private var renderedAiLoading: Boolean = false
    private var renderedHasSelection: Boolean = false
    private var renderedSentenceAssistEnabled: Boolean = false
    private var renderedSentenceAssistVisible: Boolean = false
    private var renderedSentenceAssistStyle: RewriteStyle = RewriteStyle.GRAMMAR_FIX
    private var renderedSentenceAssistSuggestions: List<AISuggestion> = emptyList()
    private var renderedVoiceTypingEnabled: Boolean = true
    private var renderedVoiceSnapshot: VoiceSessionSnapshot = VoiceSessionSnapshot()
    private var renderedClipboardPanelOpen: Boolean = false
    private var renderedClipboardSearchActive: Boolean = false
    private var renderedClipboardState: ClipboardState = ClipboardState()
    private var renderedMediaPanelOpen: Boolean = false
    private var renderedMediaSearchActive: Boolean = false
    private var renderedMediaState: MediaPanelState = MediaPanelState()

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setWillNotDraw(false)

        val pillHeight = (28f * density).toInt()
        val pillMarginEnd = (4f * density).toInt()

        modeButtons = LanguageMode.entries.associateWith { mode ->
            ToolbarPillView(context).apply {
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = pillMarginEnd
                }
                setOnClickListener {
                    triggerHaptic()
                    animate().scaleX(0.95f).scaleY(0.95f).setDuration(60L).withEndAction {
                        animate().scaleX(1f).scaleY(1f).setDuration(80L).start()
                    }.start()
                    onLanguageModeClick?.invoke(mode)
                }
                modeSwitcherContainer.addView(this)
            }
        }
        assistEntryPill.apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                marginEnd = pillMarginEnd
            }
            bind(text = "✦ Fix", active = false, accessibility = "Open grammar and rewrite assist")
            modeSwitcherContainer.addView(this)
        }

        val globeWidth = (44f * density).toInt()
        addView(globeButton, LayoutParams(globeWidth, LayoutParams.MATCH_PARENT))
        statusLabelView.visibility = INVISIBLE
        centerSlot.addView(
            modeSwitcherContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        centerSlot.addView(
            statusLabelView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        addView(centerSlot, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))

        val buttonWidth = (34f * density).toInt()
        val actionBtnWidth = (34f * density).toInt()
        mediaButton.setOnClickListener {
            triggerHaptic()
            onMediaToggleClick?.invoke()
        }
        clipboardButton.setOnClickListener {
            triggerHaptic()
            onClipboardToggleClick?.invoke()
        }
        micButton.setOnClickListener {
            triggerHaptic()
            onVoiceMicClick?.invoke()
        }
        cursorLeftButton.setOnClickListener {
            triggerHaptic()
            onCursorMoveClick?.invoke(CursorDirection.LEFT)
        }
        cursorRightButton.setOnClickListener {
            triggerHaptic()
            onCursorMoveClick?.invoke(CursorDirection.RIGHT)
        }

        addView(mediaButton, LayoutParams(actionBtnWidth, LayoutParams.MATCH_PARENT))
        addView(clipboardButton, LayoutParams(actionBtnWidth, LayoutParams.MATCH_PARENT))
        addView(micButton, LayoutParams(actionBtnWidth, LayoutParams.MATCH_PARENT))
        addView(cursorLeftButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
        addView(cursorRightButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
    }

    private fun ensureCandidateStrip(): List<ToolbarPillView> {
        candidateViews?.let { return it }
        val pillHeight = (28f * density).toInt()
        val list = List(5) {
            ToolbarPillView(context).apply {
                visibility = GONE
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = (6f * density).toInt()
                }
                tokens?.let { applyTokens(it) }
                candidateContainer.addView(this)
            }
        }
        val assistPill = ToolbarPillView(context).apply {
            visibility = GONE
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                marginEnd = (6f * density).toInt()
            }
            tokens?.let { applyTokens(it) }
            bind(text = "✦ Fix", active = false, accessibility = "Improve selected text")
            setOnClickListener {
                triggerHaptic()
                onSentenceAssistClick?.invoke(RewriteStyle.GRAMMAR_FIX)
            }
            candidateContainer.addView(this)
        }
        val dismissPill = ToolbarPillView(context).apply {
            visibility = GONE
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                marginEnd = (4f * density).toInt()
            }
            tokens?.let { applyTokens(it) }
            bind(text = "×", active = false, accessibility = "Dismiss suggestions")
            setOnClickListener {
                triggerHaptic()
                onDismissSuggestionsClick?.invoke()
            }
            candidateContainer.addView(this)
        }
        assistTriggerInStripPill = assistPill
        dismissSuggestionsPill = dismissPill

        candidateScrollView.addView(
            candidateContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        if (!candidateContainerAttached) {
            centerSlot.addView(
                candidateScrollView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            candidateContainerAttached = true
        }
        candidateViews = list
        return list
    }

    private fun ensureSentenceAssistStrip() {
        if (sentenceAssistAttached) return
        val pillHeight = (28f * density).toInt()
        val styles = listOf(
            RewriteStyle.GRAMMAR_FIX to "Fix",
            RewriteStyle.SHORTER to "Short",
            RewriteStyle.PROFESSIONAL to "Pro",
            RewriteStyle.FRIENDLY to "Friendly",
        )
        val styleMap = LinkedHashMap<RewriteStyle, ToolbarPillView>()
        styles.forEach { (style, label) ->
            val pill = ToolbarPillView(context).apply {
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = (5f * density).toInt()
                }
                tokens?.let { applyTokens(it) }
                bind(text = label, active = false, accessibility = "Rewrite style ${style.displayName}")
                setOnClickListener {
                    triggerHaptic()
                    onSentenceAssistClick?.invoke(style)
                }
                sentenceAssistContainer.addView(this)
            }
            styleMap[style] = pill
        }
        val results = List(3) {
            ToolbarPillView(context).apply {
                visibility = GONE
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = (6f * density).toInt()
                }
                tokens?.let { applyTokens(it) }
                sentenceAssistContainer.addView(this)
            }
        }
        val close = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight)
            tokens?.let { applyTokens(it) }
            bind(text = "×", active = false, accessibility = "Close sentence assist")
            setOnClickListener {
                triggerHaptic()
                onDismissSentenceAssistClick?.invoke()
            }
            sentenceAssistContainer.addView(this)
        }
        assistStylePills = styleMap
        assistResultPills = results
        assistClosePill = close

        sentenceAssistScrollView.addView(
            sentenceAssistContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        centerSlot.addView(
            sentenceAssistScrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        sentenceAssistAttached = true
    }

    private fun ensureVoiceBar() {
        if (voiceBarAttached) return
        val pillHeight = (28f * density).toInt()
        val gap = (5f * density).toInt()
        val langPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            setOnClickListener {
                triggerHaptic()
                onVoiceCycleLanguageClick?.invoke()
            }
            voiceBarContainer.addView(this)
        }
        val statusPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            voiceBarContainer.addView(this)
        }
        val actionPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            voiceBarContainer.addView(this)
        }
        val cancelPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight)
            tokens?.let { applyTokens(it) }
            bind(text = "×", active = false, accessibility = "Cancel voice typing")
            setOnClickListener {
                triggerHaptic()
                onVoiceCancelClick?.invoke()
            }
            voiceBarContainer.addView(this)
        }
        voiceLanguagePill = langPill
        voiceStatusPill = statusPill
        voicePrimaryActionPill = actionPill
        voiceCancelPill = cancelPill

        voiceBarScrollView.addView(
            voiceBarContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        centerSlot.addView(
            voiceBarScrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        voiceBarAttached = true
    }

    private fun ensureClipboardSearchBar() {
        if (clipboardSearchAttached) return
        val pillHeight = (28f * density).toInt()
        val gap = (5f * density).toInt()
        val queryPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            setOnClickListener {
                triggerHaptic()
                onClipboardSearchDoneClick?.invoke()
            }
            clipboardSearchContainer.addView(this)
        }
        val donePill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            setOnClickListener {
                triggerHaptic()
                onClipboardSearchDoneClick?.invoke()
            }
            clipboardSearchContainer.addView(this)
        }
        val matches = List(2) {
            ToolbarPillView(context).apply {
                visibility = GONE
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
                tokens?.let { applyTokens(it) }
                clipboardSearchContainer.addView(this)
            }
        }
        val clearPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight)
            tokens?.let { applyTokens(it) }
            bind(text = "×", active = false, accessibility = "Cancel clipboard search")
            setOnClickListener {
                triggerHaptic()
                onClipboardSearchClearClick?.invoke()
            }
            clipboardSearchContainer.addView(this)
        }
        clipQueryPill = queryPill
        clipDonePill = donePill
        clipQuickMatchPills = matches
        clipClearPill = clearPill

        clipboardSearchScrollView.addView(
            clipboardSearchContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        centerSlot.addView(
            clipboardSearchScrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        clipboardSearchAttached = true
    }

    private fun ensureMediaSearchBar() {
        if (mediaSearchAttached) return
        val pillHeight = (28f * density).toInt()
        val gap = (5f * density).toInt()
        val queryPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            setOnClickListener {
                triggerHaptic()
                onMediaSearchDoneClick?.invoke()
            }
            mediaSearchContainer.addView(this)
        }
        val donePill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
            tokens?.let { applyTokens(it) }
            setOnClickListener {
                triggerHaptic()
                onMediaSearchDoneClick?.invoke()
            }
            mediaSearchContainer.addView(this)
        }
        val matches = List(4) {
            ToolbarPillView(context).apply {
                visibility = GONE
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply { marginEnd = gap }
                tokens?.let { applyTokens(it) }
                mediaSearchContainer.addView(this)
            }
        }
        val clearPill = ToolbarPillView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight)
            tokens?.let { applyTokens(it) }
            bind(text = "×", active = false, accessibility = "Cancel media search")
            setOnClickListener {
                triggerHaptic()
                onMediaSearchClearClick?.invoke()
            }
            mediaSearchContainer.addView(this)
        }
        mediaQueryPill = queryPill
        mediaDonePill = donePill
        mediaQuickMatchPills = matches
        mediaClearPill = clearPill

        mediaSearchScrollView.addView(
            mediaSearchContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        centerSlot.addView(
            mediaSearchScrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        mediaSearchAttached = true
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            val bgColor = if (visualTokens.backgroundType == com.callisto.keys.keyboard.theme.model.BackgroundStyleType.SOLID) {
                visualTokens.toolbarBackgroundArgb
            } else {
                android.graphics.Color.TRANSPARENT
            }
            setBackgroundColor(bgColor)
            globeButton.applyTokens(visualTokens)
            statusLabelView.applyTokens(visualTokens)
            modeButtons.values.forEach { it.applyTokens(visualTokens) }
            assistEntryPill.applyTokens(visualTokens)
            candidateViews?.forEach { it.applyTokens(visualTokens) }
            dismissSuggestionsPill?.applyTokens(visualTokens)
            assistTriggerInStripPill?.applyTokens(visualTokens)
            assistStylePills?.values?.forEach { it.applyTokens(visualTokens) }
            assistResultPills?.forEach { it.applyTokens(visualTokens) }
            assistClosePill?.applyTokens(visualTokens)
            voiceLanguagePill?.applyTokens(visualTokens)
            voiceStatusPill?.applyTokens(visualTokens)
            voicePrimaryActionPill?.applyTokens(visualTokens)
            voiceCancelPill?.applyTokens(visualTokens)
            clipQueryPill?.applyTokens(visualTokens)
            clipDonePill?.applyTokens(visualTokens)
            clipQuickMatchPills?.forEach { it.applyTokens(visualTokens) }
            clipClearPill?.applyTokens(visualTokens)
            mediaQueryPill?.applyTokens(visualTokens)
            mediaDonePill?.applyTokens(visualTokens)
            mediaQuickMatchPills?.forEach { it.applyTokens(visualTokens) }
            mediaClearPill?.applyTokens(visualTokens)
            mediaButton.applyTokens(visualTokens)
            clipboardButton.applyTokens(visualTokens)
            micButton.applyTokens(visualTokens)
            cursorLeftButton.applyTokens(visualTokens)
            cursorRightButton.applyTokens(visualTokens)
            invalidate()
        }
    }

    fun renderState(
        sensitive: Boolean,
        cursorControlActive: Boolean,
        languageMode: LanguageMode = LanguageMode.ENGLISH,
        phoneticEnabled: Boolean = true,
        candidates: List<WordCandidate> = emptyList(),
        suggestionsEnabled: Boolean = true,
        smartSuggestions: List<AISuggestion> = emptyList(),
        isAiLoading: Boolean = false,
        hasSelection: Boolean = false,
        sentenceAssistEnabled: Boolean = false,
        sentenceAssistVisible: Boolean = false,
        sentenceAssistStyle: RewriteStyle = RewriteStyle.GRAMMAR_FIX,
        sentenceAssistSuggestions: List<AISuggestion> = emptyList(),
        voiceTypingEnabled: Boolean = renderedVoiceTypingEnabled,
        voiceSnapshot: VoiceSessionSnapshot = renderedVoiceSnapshot,
        clipboardState: ClipboardState = renderedClipboardState,
        mediaState: MediaPanelState = renderedMediaState,
    ) {
        val visibleCandidates = if (!sensitive && !cursorControlActive && suggestionsEnabled) {
            candidates.take(5)
        } else {
            emptyList()
        }
        val visibleSmart = if (!sensitive && !cursorControlActive && suggestionsEnabled) {
            smartSuggestions.take(5)
        } else {
            emptyList()
        }
        val showVoice = !sensitive && !cursorControlActive && voiceTypingEnabled &&
            voiceSnapshot.state != VoiceInputState.IDLE &&
            voiceSnapshot.state != VoiceInputState.STOPPED
        val showClipSearch = !sensitive && !cursorControlActive && !showVoice &&
            clipboardState.isPanelOpen && clipboardState.isSearchActive
        val showMediaSearch = !sensitive && !cursorControlActive && !showVoice && !showClipSearch &&
            mediaState.isPanelOpen && mediaState.isSearchActive
        val showAssist = !sensitive && !cursorControlActive && !showVoice && !showClipSearch && !showMediaSearch &&
            sentenceAssistEnabled && sentenceAssistVisible

        if (
            renderedSensitive == sensitive &&
            renderedCursorControl == cursorControlActive &&
            renderedLanguageMode == languageMode &&
            renderedPhoneticEnabled == phoneticEnabled &&
            renderedCandidates == visibleCandidates &&
            renderedSmartSuggestions == visibleSmart &&
            renderedSuggestionsEnabled == suggestionsEnabled &&
            renderedAiLoading == isAiLoading &&
            renderedHasSelection == hasSelection &&
            renderedSentenceAssistEnabled == sentenceAssistEnabled &&
            renderedSentenceAssistVisible == showAssist &&
            renderedSentenceAssistStyle == sentenceAssistStyle &&
            renderedSentenceAssistSuggestions == sentenceAssistSuggestions &&
            renderedVoiceTypingEnabled == voiceTypingEnabled &&
            renderedVoiceSnapshot == voiceSnapshot &&
            renderedClipboardPanelOpen == clipboardState.isPanelOpen &&
            renderedClipboardSearchActive == showClipSearch &&
            (!showClipSearch || renderedClipboardState == clipboardState) &&
            renderedMediaPanelOpen == mediaState.isPanelOpen &&
            renderedMediaSearchActive == showMediaSearch &&
            (!showMediaSearch || renderedMediaState == mediaState)
        ) {
            return
        }

        renderedSensitive = sensitive
        renderedCursorControl = cursorControlActive
        renderedLanguageMode = languageMode
        renderedPhoneticEnabled = phoneticEnabled
        renderedCandidates = visibleCandidates
        renderedSmartSuggestions = visibleSmart
        renderedSuggestionsEnabled = suggestionsEnabled
        renderedAiLoading = isAiLoading
        renderedHasSelection = hasSelection
        renderedSentenceAssistEnabled = sentenceAssistEnabled
        renderedSentenceAssistVisible = showAssist
        renderedSentenceAssistStyle = sentenceAssistStyle
        renderedSentenceAssistSuggestions = sentenceAssistSuggestions
        renderedVoiceTypingEnabled = voiceTypingEnabled
        renderedVoiceSnapshot = voiceSnapshot
        renderedClipboardPanelOpen = clipboardState.isPanelOpen
        renderedClipboardSearchActive = showClipSearch
        renderedClipboardState = clipboardState
        renderedMediaPanelOpen = mediaState.isPanelOpen
        renderedMediaSearchActive = showMediaSearch
        renderedMediaState = mediaState

        mediaButton.visibility = if (!sensitive && !cursorControlActive) VISIBLE else INVISIBLE
        mediaButton.setActive(mediaState.isPanelOpen)
        clipboardButton.visibility = if (!sensitive && !cursorControlActive) VISIBLE else INVISIBLE
        clipboardButton.setActive(clipboardState.isPanelOpen)
        micButton.visibility = if (!sensitive && !cursorControlActive && voiceTypingEnabled) VISIBLE else INVISIBLE
        micButton.renderVoiceState(voiceSnapshot)

        centerSlot.withBatchedLayout {
            when {
                cursorControlActive || sensitive -> {
                    globeButton.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    statusLabelView.visibility = VISIBLE
                    statusLabelView.setState(sensitive = sensitive, cursorControlActive = cursorControlActive)
                }

                showVoice -> {
                    statusLabelView.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel(voiceSnapshot.activeLanguage.shortLabel)
                    ensureVoiceBar()
                    voiceBarScrollView.visibility = VISIBLE
                    bindVoiceBar(voiceSnapshot)
                }

                showClipSearch -> {
                    statusLabelView.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel(languageMode.compactLabel)
                    ensureClipboardSearchBar()
                    clipboardSearchScrollView.visibility = VISIBLE
                    bindClipboardSearchBar(clipboardState)
                }

                showMediaSearch -> {
                    statusLabelView.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel(languageMode.compactLabel)
                    ensureMediaSearchBar()
                    mediaSearchScrollView.visibility = VISIBLE
                    bindMediaSearchBar(mediaState)
                }

                showAssist -> {
                    statusLabelView.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel("✦")
                    ensureSentenceAssistStrip()
                    sentenceAssistScrollView.visibility = VISIBLE

                    assistStylePills?.forEach { (style, pill) ->
                        val label = when (style) {
                            RewriteStyle.GRAMMAR_FIX -> "Fix"
                            RewriteStyle.SHORTER -> "Short"
                            RewriteStyle.PROFESSIONAL -> "Pro"
                            RewriteStyle.FRIENDLY -> "Friendly"
                            else -> style.displayName
                        }
                        pill.bind(
                            text = label,
                            active = style == sentenceAssistStyle,
                            accessibility = "Rewrite style ${style.displayName}",
                        )
                    }

                    val results = assistResultPills.orEmpty()
                    results.forEachIndexed { idx, pill ->
                        val sug = sentenceAssistSuggestions.getOrNull(idx)
                        if (sug == null) {
                            pill.visibility = GONE
                            pill.setOnClickListener(null)
                        } else {
                            pill.visibility = VISIBLE
                            pill.bind(
                                text = "✓ ${sug.text}",
                                active = idx == 0,
                                accessibility = "Apply rewrite ${sug.text}",
                            )
                            pill.setOnClickListener {
                                triggerHaptic()
                                onApplySentenceAssistClick?.invoke(sug)
                            }
                        }
                    }
                    sentenceAssistScrollView.scrollTo(0, 0)
                }

                visibleSmart.isNotEmpty() || visibleCandidates.isNotEmpty() -> {
                    statusLabelView.visibility = INVISIBLE
                    modeSwitcherContainer.visibility = INVISIBLE
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel(
                        if (isAiLoading) "${languageMode.compactLabel}✦" else languageMode.compactLabel,
                    )
                    val chips = ensureCandidateStrip()
                    candidateScrollView.visibility = VISIBLE

                    if (visibleSmart.isNotEmpty()) {
                        chips.forEachIndexed { index, pill ->
                            val suggestion = visibleSmart.getOrNull(index)
                            if (suggestion == null) {
                                pill.visibility = GONE
                                pill.setOnClickListener(null)
                            } else {
                                pill.visibility = VISIBLE
                                val displayText = if (suggestion.isAiGenerated ||
                                    suggestion.suggestionType == SuggestionType.AUTOCORRECTION ||
                                    suggestion.suggestionType == SuggestionType.GRAMMAR_CORRECTION
                                ) {
                                    "✦ ${suggestion.text}"
                                } else {
                                    suggestion.text
                                }
                                pill.bind(
                                    text = displayText,
                                    active = index == 0,
                                    accessibility = "Suggestion ${suggestion.text}",
                                )
                                pill.setOnClickListener {
                                    triggerHaptic()
                                    onSuggestionClick?.invoke(suggestion)
                                }
                            }
                        }
                    } else {
                        chips.forEachIndexed { index, pill ->
                            val candidate = visibleCandidates.getOrNull(index)
                            if (candidate == null) {
                                pill.visibility = GONE
                                pill.setOnClickListener(null)
                            } else {
                                pill.visibility = VISIBLE
                                pill.bind(
                                    text = candidate.text,
                                    active = index == 0,
                                    accessibility = "Suggestion ${candidate.text}",
                                )
                                pill.setOnClickListener {
                                    triggerHaptic()
                                    onCandidateClick?.invoke(candidate)
                                }
                            }
                        }
                    }
                    assistTriggerInStripPill?.visibility =
                        if (hasSelection && sentenceAssistEnabled) VISIBLE else GONE
                    dismissSuggestionsPill?.visibility = VISIBLE
                }

                else -> {
                    statusLabelView.visibility = INVISIBLE
                    if (candidateContainerAttached) {
                        candidateScrollView.visibility = INVISIBLE
                    }
                    if (sentenceAssistAttached) {
                        sentenceAssistScrollView.visibility = INVISIBLE
                    }
                    if (voiceBarAttached) {
                        voiceBarScrollView.visibility = INVISIBLE
                    }
                    if (clipboardSearchAttached) {
                        clipboardSearchScrollView.visibility = INVISIBLE
                    }
                    if (mediaSearchAttached) {
                        mediaSearchScrollView.visibility = INVISIBLE
                    }
                    globeButton.visibility = VISIBLE
                    globeButton.setBadgeLabel(if (isAiLoading) "✦" else null)
                    modeSwitcherContainer.visibility = VISIBLE
                    assistEntryPill.visibility =
                        if (hasSelection && sentenceAssistEnabled) VISIBLE else GONE

                    modeButtons.forEach { (mode, pill) ->
                        val available = mode != LanguageMode.SINHALA_PHONETIC || phoneticEnabled
                        pill.visibility = if (available) VISIBLE else GONE
                        if (available) {
                            pill.bind(
                                text = mode.compactLabel,
                                active = mode == languageMode,
                                accessibility = "Switch to ${mode.displayName}",
                            )
                        }
                    }
                }
            }
        }
        if (candidateContainerAttached && candidateScrollView.visibility == VISIBLE) {
            candidateScrollView.scrollTo(0, 0)
            candidateContainer.invalidate()
            candidateScrollView.invalidate()
        }

        val desc = when {
            cursorControlActive -> "Cursor control mode active"
            sensitive -> "Secure password input mode"
            showVoice -> "Voice typing ${voiceSnapshot.state.name.lowercase()}"
            showClipSearch -> "Clipboard search open"
            showMediaSearch -> "Media search open"
            showAssist -> "Sentence assistant open"
            else -> "Callisto Keys toolbar · ${languageMode.displayName}"
        }
        if (contentDescription != desc) {
            contentDescription = desc
        }
    }

    fun renderVoiceState(
        voiceTypingEnabled: Boolean,
        sensitive: Boolean,
        voiceSnapshot: VoiceSessionSnapshot,
    ) {
        renderState(
            sensitive = sensitive,
            cursorControlActive = renderedCursorControl ?: false,
            languageMode = renderedLanguageMode ?: LanguageMode.ENGLISH,
            phoneticEnabled = renderedPhoneticEnabled ?: true,
            candidates = renderedCandidates,
            suggestionsEnabled = renderedSuggestionsEnabled ?: true,
            smartSuggestions = renderedSmartSuggestions,
            isAiLoading = renderedAiLoading,
            hasSelection = renderedHasSelection,
            sentenceAssistEnabled = renderedSentenceAssistEnabled,
            sentenceAssistVisible = renderedSentenceAssistVisible,
            sentenceAssistStyle = renderedSentenceAssistStyle,
            sentenceAssistSuggestions = renderedSentenceAssistSuggestions,
            voiceTypingEnabled = voiceTypingEnabled,
            voiceSnapshot = voiceSnapshot,
            clipboardState = renderedClipboardState,
        )
    }

    fun renderClipboardState(clipboardState: ClipboardState, sensitive: Boolean) {
        renderState(
            sensitive = sensitive,
            cursorControlActive = renderedCursorControl ?: false,
            languageMode = renderedLanguageMode ?: LanguageMode.ENGLISH,
            phoneticEnabled = renderedPhoneticEnabled ?: true,
            candidates = renderedCandidates,
            suggestionsEnabled = renderedSuggestionsEnabled ?: true,
            smartSuggestions = renderedSmartSuggestions,
            isAiLoading = renderedAiLoading,
            hasSelection = renderedHasSelection,
            sentenceAssistEnabled = renderedSentenceAssistEnabled,
            sentenceAssistVisible = renderedSentenceAssistVisible,
            sentenceAssistStyle = renderedSentenceAssistStyle,
            sentenceAssistSuggestions = renderedSentenceAssistSuggestions,
            voiceTypingEnabled = renderedVoiceTypingEnabled,
            voiceSnapshot = renderedVoiceSnapshot,
            clipboardState = clipboardState,
            mediaState = renderedMediaState,
        )
    }

    fun renderMediaState(mediaState: MediaPanelState, sensitive: Boolean) {
        renderState(
            sensitive = sensitive,
            cursorControlActive = renderedCursorControl ?: false,
            languageMode = renderedLanguageMode ?: LanguageMode.ENGLISH,
            phoneticEnabled = renderedPhoneticEnabled ?: true,
            candidates = renderedCandidates,
            suggestionsEnabled = renderedSuggestionsEnabled ?: true,
            smartSuggestions = renderedSmartSuggestions,
            isAiLoading = renderedAiLoading,
            hasSelection = renderedHasSelection,
            sentenceAssistEnabled = renderedSentenceAssistEnabled,
            sentenceAssistVisible = renderedSentenceAssistVisible,
            sentenceAssistStyle = renderedSentenceAssistStyle,
            sentenceAssistSuggestions = renderedSentenceAssistSuggestions,
            voiceTypingEnabled = renderedVoiceTypingEnabled,
            voiceSnapshot = renderedVoiceSnapshot,
            clipboardState = renderedClipboardState,
            mediaState = mediaState,
        )
    }

    private fun bindMediaSearchBar(state: MediaPanelState) {
        val label = when (state.activeTab) {
            com.callisto.keys.core.media.model.MediaPanelTab.EMOJI ->
                if (state.searchQuery.isEmpty()) "🔍 Search emojis..." else "🔍 ${state.searchQuery}"
            com.callisto.keys.core.media.model.MediaPanelTab.GIF ->
                if (state.gifQuery.isEmpty()) "🔍 Search GIFs..." else "🔍 ${state.gifQuery}"
            com.callisto.keys.core.media.model.MediaPanelTab.STICKERS ->
                if (state.searchQuery.isEmpty()) "🔍 Search stickers..." else "🔍 ${state.searchQuery}"
        }
        mediaQueryPill?.bind(
            text = label,
            active = false,
            accessibility = "Media search query",
        )
        val count = when (state.activeTab) {
            com.callisto.keys.core.media.model.MediaPanelTab.EMOJI -> state.emojis.size
            com.callisto.keys.core.media.model.MediaPanelTab.GIF -> state.gifResults.size
            com.callisto.keys.core.media.model.MediaPanelTab.STICKERS -> {
                val query = state.searchQuery.trim()
                val allEnabled = state.stickerPacks.filter { it.isEnabled }.flatMap { it.stickers }
                if (query.isEmpty()) {
                    allEnabled.size
                } else {
                    allEnabled.count {
                        it.displayName.contains(query, ignoreCase = true) ||
                            it.subtitle.contains(query, ignoreCase = true)
                    }
                }
            }
        }
        mediaDonePill?.bind(
            text = "Done ($count)",
            active = true,
            accessibility = "View $count results",
        )
        val quickPills = mediaQuickMatchPills.orEmpty()
        if (state.activeTab == com.callisto.keys.core.media.model.MediaPanelTab.EMOJI) {
            quickPills.forEachIndexed { idx, pill ->
                val emoji = state.emojis.getOrNull(idx)
                if (emoji == null) {
                    pill.visibility = GONE
                    pill.setOnClickListener(null)
                } else {
                    pill.visibility = VISIBLE
                    pill.bind(
                        text = emoji.unicode,
                        active = false,
                        accessibility = "Insert ${emoji.name}",
                    )
                    pill.setOnClickListener {
                        triggerHaptic()
                        onMediaSearchQuickEmojiClick?.invoke(emoji)
                    }
                }
            }
        } else {
            quickPills.forEach { pill ->
                pill.visibility = GONE
                pill.setOnClickListener(null)
            }
        }
        mediaSearchScrollView.scrollTo(0, 0)
    }

    private fun bindClipboardSearchBar(state: ClipboardState) {
        val queryLabel = if (state.searchQuery.isEmpty()) {
            "🔍 Type to search..."
        } else {
            "🔍 ${state.searchQuery}"
        }
        clipQueryPill?.bind(
            text = queryLabel,
            active = false,
            accessibility = "Clipboard search query ${state.searchQuery}",
        )
        val count = when (state.activeTab) {
            ClipboardTab.SNIPPETS -> state.snippets.size
            ClipboardTab.PINNED -> state.pinnedItems.size
            ClipboardTab.FAVORITES -> state.favoriteItems.size
            ClipboardTab.RECENT -> state.recentItems.size
        }
        clipDonePill?.bind(
            text = "View ($count)",
            active = true,
            accessibility = "View $count matching clipboard results",
        )
        val quickPills = clipQuickMatchPills.orEmpty()
        if (state.activeTab == ClipboardTab.SNIPPETS) {
            quickPills.forEachIndexed { idx, pill ->
                val snippet = state.snippets.getOrNull(idx)
                if (snippet == null) {
                    pill.visibility = GONE
                    pill.setOnClickListener(null)
                } else {
                    pill.visibility = VISIBLE
                    pill.bind(
                        text = snippet.title.take(18),
                        active = false,
                        accessibility = "Insert snippet ${snippet.title}",
                    )
                    pill.setOnClickListener {
                        triggerHaptic()
                        onClipboardSearchQuickSnippetClick?.invoke(snippet)
                    }
                }
            }
        } else {
            val items = when (state.activeTab) {
                ClipboardTab.PINNED -> state.pinnedItems
                ClipboardTab.FAVORITES -> state.favoriteItems
                else -> state.recentItems
            }
            quickPills.forEachIndexed { idx, pill ->
                val item = items.getOrNull(idx)
                if (item == null) {
                    pill.visibility = GONE
                    pill.setOnClickListener(null)
                } else {
                    pill.visibility = VISIBLE
                    pill.bind(
                        text = item.previewText.take(18),
                        active = false,
                        accessibility = "Paste ${item.previewText}",
                    )
                    pill.setOnClickListener {
                        triggerHaptic()
                        onClipboardSearchQuickPasteClick?.invoke(item)
                    }
                }
            }
        }
        clipboardSearchScrollView.scrollTo(0, 0)
    }

    private fun bindVoiceBar(snapshot: VoiceSessionSnapshot) {
        voiceLanguagePill?.bind(
            text = snapshot.activeLanguage.shortLabel,
            active = false,
            accessibility = "Voice language ${snapshot.activeLanguage.displayName}. Tap to switch.",
        )

        val statusText = when (snapshot.state) {
            VoiceInputState.REQUESTING_PERMISSION -> "Microphone access needed"
            VoiceInputState.INITIALIZING -> "Starting mic..."
            VoiceInputState.LISTENING -> if (snapshot.isOnDeviceActive) "Listening (Offline)..." else "Listening..."
            VoiceInputState.PARTIAL_RESULT -> snapshot.partialTranscript.ifBlank { "Listening..." }
            VoiceInputState.PROCESSING -> snapshot.partialTranscript.ifBlank { "Processing..." }
            VoiceInputState.FINAL_RESULT -> snapshot.finalTranscript.ifBlank { "Ready to insert" }
            VoiceInputState.ERROR -> snapshot.error?.userMessage ?: "Voice error"
            VoiceInputState.IDLE, VoiceInputState.STOPPED -> ""
        }
        voiceStatusPill?.bind(
            text = statusText,
            active = snapshot.state == VoiceInputState.PARTIAL_RESULT || snapshot.state == VoiceInputState.LISTENING,
            accessibility = statusText,
        )

        val actionPill = voicePrimaryActionPill ?: return
        when {
            snapshot.state.isRecordingActive -> {
                actionPill.visibility = VISIBLE
                actionPill.bind(text = "■ Stop", active = true, accessibility = "Stop listening")
                actionPill.setOnClickListener {
                    triggerHaptic()
                    onVoiceStopClick?.invoke()
                }
            }

            snapshot.state == VoiceInputState.FINAL_RESULT && snapshot.awaitingConfirmation -> {
                actionPill.visibility = VISIBLE
                actionPill.bind(text = "✓ Insert", active = true, accessibility = "Insert recognized text")
                actionPill.setOnClickListener {
                    triggerHaptic()
                    onVoiceConfirmClick?.invoke()
                }
            }

            snapshot.state == VoiceInputState.REQUESTING_PERMISSION -> {
                actionPill.visibility = VISIBLE
                actionPill.bind(text = "Allow", active = true, accessibility = "Allow microphone permission")
                actionPill.setOnClickListener {
                    triggerHaptic()
                    onVoiceRetryOrPermissionClick?.invoke()
                }
            }

            snapshot.state == VoiceInputState.ERROR -> {
                val errCode = snapshot.error?.code
                if (errCode == VoiceErrorCode.PERMISSION_DENIED || errCode == VoiceErrorCode.PERMISSION_PERMANENTLY_DENIED) {
                    actionPill.visibility = VISIBLE
                    val label = if (errCode == VoiceErrorCode.PERMISSION_PERMANENTLY_DENIED) "Settings" else "Allow"
                    actionPill.bind(text = label, active = true, accessibility = "Grant microphone access")
                    actionPill.setOnClickListener {
                        triggerHaptic()
                        onVoiceRetryOrPermissionClick?.invoke()
                    }
                } else if (snapshot.error?.isRecoverable == true) {
                    actionPill.visibility = VISIBLE
                    actionPill.bind(text = "Retry", active = true, accessibility = "Retry voice input")
                    actionPill.setOnClickListener {
                        triggerHaptic()
                        onVoiceMicClick?.invoke()
                    }
                } else {
                    actionPill.visibility = GONE
                    actionPill.setOnClickListener(null)
                }
            }

            else -> {
                actionPill.visibility = GONE
                actionPill.setOnClickListener(null)
            }
        }
        voiceBarScrollView.scrollTo(0, 0)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        centerSlot.enableInPlaceRelayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightDp = (tokens?.toolbarHeightDp ?: 38f).coerceAtLeast(38f)
        val desiredHeight = (heightDp * density).toInt()
        val exactHeightSpec = MeasureSpec.makeMeasureSpec(desiredHeight, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, exactHeightSpec)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val visualTokens = tokens ?: return
        dividerPaint.color = visualTokens.toolbarDividerArgb
        dividerPaint.strokeWidth = 1f * density
        val h = height.toFloat()
        canvas.drawLine(0f, h - 0.5f * density, width.toFloat(), h - 0.5f * density, dividerPaint)
    }

    private fun triggerHaptic() {
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private class FixedToolbarSlot(context: Context) : FrameLayout(context) {
        private var lockBounds: Boolean = false
        private var relayoutingInPlace: Boolean = false
        private var batchDepth: Int = 0
        private var pendingRelayout: Boolean = false

        fun enableInPlaceRelayout() {
            lockBounds = true
        }

        fun withBatchedLayout(block: () -> Unit) {
            batchDepth++
            try {
                block()
            } finally {
                if (batchDepth > 0) {
                    batchDepth--
                }
                if (batchDepth == 0 && pendingRelayout) {
                    pendingRelayout = false
                    performInPlaceRelayout()
                }
            }
        }

        override fun requestLayout() {
            if (lockBounds && !relayoutingInPlace && !isInLayout && width > 0 && height > 0) {
                if (batchDepth > 0) {
                    pendingRelayout = true
                    return
                }
                performInPlaceRelayout()
                return
            }
            super.requestLayout()
        }

        private fun performInPlaceRelayout() {
            if (relayoutingInPlace || isInLayout || width <= 0 || height <= 0) return
            relayoutingInPlace = true
            try {
                forceLayout()
                measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
                )
                layout(left, top, right, bottom)
                invalidate()
            } finally {
                relayoutingInPlace = false
            }
        }
    }

    private class ToolbarGlobeButton(
        context: Context,
        onClick: () -> Unit,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var badgeLabel: String? = null
        private val density = resources.displayMetrics.density
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = CallistoTypefaces.primaryMedium
            letterSpacing = 0f
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10f, resources.displayMetrics)
        }

        init {
            isClickable = true
            isFocusable = false
            contentDescription = "Cycle keyboard language"
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            setOnClickListener { onClick() }
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setBadgeLabel(label: String?) {
            if (badgeLabel != label) {
                badgeLabel = label
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            rect.set(padX, padY, width - padX, height - padY)
            bgPaint.color = if (isPressed) visualTokens.pressedKeyArgb else visualTokens.functionalKeyArgb
            canvas.drawRoundRect(rect, 7f * density, 7f * density, bgPaint)

            val label = badgeLabel
            if (label != null) {
                textPaint.color = visualTokens.accentArgb
                val fm = textPaint.fontMetrics
                val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(label, rect.centerX(), baseline, textPaint)
            } else {
                ringPaint.color = visualTokens.accentArgb
                val cx = rect.centerX()
                val cy = rect.centerY()
                val r = 6.5f * density
                canvas.drawCircle(cx, cy, r, ringPaint)
                canvas.drawLine(cx - r, cy, cx + r, cy, ringPaint)
                canvas.drawOval(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r, ringPaint)
            }
        }
    }

    private class ToolbarPillView(context: Context) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var labelText: String = ""
        private var isActive: Boolean = false

        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        private val pillRect = RectF()
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = CallistoTypefaces.primaryMedium
            letterSpacing = 0f
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                12.5f,
                resources.displayMetrics,
            )
        }

        init {
            isClickable = true
            isFocusable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                        info.isSelected = isActive
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun bind(text: String, active: Boolean, accessibility: String) {
            val changed = labelText != text || isActive != active
            labelText = text
            isActive = active
            if (contentDescription != accessibility) {
                contentDescription = accessibility
            }
            if (changed) {
                requestLayout()
                invalidate()
            }
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val measuredTextWidth = textPaint.measureText(labelText)
            val horizontalPadding = 20f * density
            val desiredWidth = (measuredTextWidth + horizontalPadding).toInt().coerceAtLeast((36f * density).toInt())
            val desiredHeight = MeasureSpec.getSize(heightMeasureSpec).coerceAtLeast((26f * density).toInt())
            setMeasuredDimension(desiredWidth, desiredHeight)
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            pillRect.set(0.5f * density, 1f * density, width - 0.5f * density, height - 1f * density)
            val corner = 7f * density

            pillPaint.color = when {
                isPressed -> visualTokens.pressedKeyArgb
                isActive -> visualTokens.accentArgb
                else -> visualTokens.functionalKeyArgb
            }
            canvas.drawRoundRect(pillRect, corner, corner, pillPaint)

            if (!isActive) {
                borderPaint.color = visualTokens.keyStrokeArgb
                canvas.drawRoundRect(pillRect, corner, corner, borderPaint)
            }

            textPaint.color = if (isActive) {
                0xFFFFFFFF.toInt()
            } else {
                visualTokens.primaryTextArgb
            }
            val fm = textPaint.fontMetrics
            val baseline = pillRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(labelText, pillRect.centerX(), baseline, textPaint)
        }
    }

    private class ToolbarStatusView(context: Context) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var isSensitive: Boolean = false
        private var isCursorControl: Boolean = false

        private val density = resources.displayMetrics.density
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = CallistoTypefaces.primaryMedium
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                11f,
                resources.displayMetrics,
            )
            letterSpacing = 0.08f
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setState(sensitive: Boolean, cursorControlActive: Boolean) {
            if (isSensitive != sensitive || isCursorControl != cursorControlActive) {
                isSensitive = sensitive
                isCursorControl = cursorControlActive
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val h = height.toFloat()
            val dotRadius = 3.5f * density
            val startX = 12f * density
            val centerY = h * 0.5f

            dotPaint.color = when {
                isCursorControl -> visualTokens.accentArgb
                isSensitive -> visualTokens.secureBadgeArgb
                else -> visualTokens.accentArgb
            }
            canvas.drawCircle(startX + dotRadius, centerY, dotRadius, dotPaint)

            textPaint.color = if (isCursorControl) {
                visualTokens.primaryTextArgb
            } else {
                visualTokens.secondaryTextArgb
            }

            val label = when {
                isCursorControl -> "CURSOR · SLIDE SPACEBAR"
                isSensitive -> "CALLISTO · SECURE INPUT"
                else -> "CALLISTO KEYS"
            }
            val fm = textPaint.fontMetrics
            val baseline = centerY - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(label, startX + dotRadius * 2f + 8f * density, baseline, textPaint)
        }
    }

    private class ToolbarCursorButton(
        context: Context,
        private val icon: KeyIcon,
        accessibilityLabel: String,
        private val iconRenderer: KeyboardIconRenderer,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pillRect = RectF()

        init {
            isClickable = true
            isFocusable = false
            contentDescription = accessibilityLabel
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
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

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            pillRect.set(padX, padY, width - padX, height - padY)
            pillPaint.color = if (isPressed) visualTokens.pressedKeyArgb else visualTokens.functionalKeyArgb
            val r = 6f * density
            canvas.drawRoundRect(pillRect, r, r, pillPaint)

            iconRenderer.drawIcon(
                canvas = canvas,
                icon = icon,
                centerX = pillRect.centerX(),
                centerY = pillRect.centerY(),
                iconSize = 13f * density,
                colorArgb = visualTokens.primaryTextArgb,
                strokeWidthPx = 1.8f * density,
            )
        }
    }

    private class ToolbarMicButton(
        context: Context,
        private val iconRenderer: KeyboardIconRenderer,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var voiceState: VoiceInputState = VoiceInputState.IDLE
        private var errorCode: VoiceErrorCode? = null
        private var rmsLevel: Float = 0f

        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
        }
        private val pillRect = RectF()

        init {
            isClickable = true
            isFocusable = false
            contentDescription = "Voice typing microphone"
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                        info.stateDescription = when {
                            voiceState.isRecordingActive -> "Listening"
                            voiceState == VoiceInputState.ERROR -> "Error"
                            else -> "Ready"
                        }
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun renderVoiceState(snapshot: VoiceSessionSnapshot) {
            if (voiceState != snapshot.state ||
                errorCode != snapshot.error?.code ||
                kotlin.math.abs(rmsLevel - snapshot.rmsDb) > 0.6f
            ) {
                voiceState = snapshot.state
                errorCode = snapshot.error?.code
                rmsLevel = snapshot.rmsDb
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            pillRect.set(padX, padY, width - padX, height - padY)
            val recording = voiceState.isRecordingActive
            val isError = voiceState == VoiceInputState.ERROR

            pillPaint.color = when {
                isPressed -> visualTokens.pressedKeyArgb
                recording -> visualTokens.accentArgb
                else -> visualTokens.functionalKeyArgb
            }
            val r = 6f * density
            canvas.drawRoundRect(pillRect, r, r, pillPaint)

            if (recording) {
                val boost = (rmsLevel.coerceIn(0f, 10f) / 10f) * 1.5f * density
                ringPaint.color = visualTokens.accentArgb
                ringPaint.alpha = 180
                canvas.drawRoundRect(
                    pillRect.left - boost * 0.5f,
                    pillRect.top - boost * 0.5f,
                    pillRect.right + boost * 0.5f,
                    pillRect.bottom + boost * 0.5f,
                    r + boost * 0.5f,
                    r + boost * 0.5f,
                    ringPaint,
                )
            } else if (isError) {
                ringPaint.color = visualTokens.secureBadgeArgb
                ringPaint.alpha = 220
                canvas.drawRoundRect(pillRect, r, r, ringPaint)
            }

            iconRenderer.drawIcon(
                canvas = canvas,
                icon = KeyIcon.MICROPHONE,
                centerX = pillRect.centerX(),
                centerY = pillRect.centerY(),
                iconSize = 14f * density,
                colorArgb = if (recording) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb,
                strokeWidthPx = 1.6f * density,
            )
        }
    }

    private class ToolbarClipboardButton(
        context: Context,
        private val iconRenderer: KeyboardIconRenderer,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var active: Boolean = false
        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pillRect = RectF()

        init {
            isClickable = true
            isFocusable = false
            contentDescription = "Open clipboard manager"
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                        info.isSelected = active
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setActive(isOpen: Boolean) {
            if (active != isOpen) {
                active = isOpen
                contentDescription = if (isOpen) "Close clipboard manager" else "Open clipboard manager"
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            pillRect.set(padX, padY, width - padX, height - padY)
            pillPaint.color = when {
                isPressed -> visualTokens.pressedKeyArgb
                active -> visualTokens.accentArgb
                else -> visualTokens.functionalKeyArgb
            }
            val r = 6f * density
            canvas.drawRoundRect(pillRect, r, r, pillPaint)

            iconRenderer.drawIcon(
                canvas = canvas,
                icon = KeyIcon.CLIPBOARD,
                centerX = pillRect.centerX(),
                centerY = pillRect.centerY(),
                iconSize = 14f * density,
                colorArgb = if (active) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb,
                strokeWidthPx = 1.5f * density,
            )
        }
    }

    private class ToolbarMediaButton(
        context: Context,
        private val iconRenderer: KeyboardIconRenderer,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var active: Boolean = false
        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pillRect = RectF()

        init {
            isClickable = true
            isFocusable = false
            contentDescription = "Open emoji, GIF, and sticker panel"
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                        info.isSelected = active
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setActive(isOpen: Boolean) {
            if (active != isOpen) {
                active = isOpen
                contentDescription = if (isOpen) {
                    "Close emoji, GIF, and sticker panel"
                } else {
                    "Open emoji, GIF, and sticker panel"
                }
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            pillRect.set(padX, padY, width - padX, height - padY)
            pillPaint.color = when {
                isPressed -> visualTokens.pressedKeyArgb
                active -> visualTokens.accentArgb
                else -> visualTokens.functionalKeyArgb
            }
            val r = 6f * density
            canvas.drawRoundRect(pillRect, r, r, pillPaint)

            iconRenderer.drawIcon(
                canvas = canvas,
                icon = KeyIcon.EMOJI,
                centerX = pillRect.centerX(),
                centerY = pillRect.centerY(),
                iconSize = 14.5f * density,
                colorArgb = if (active) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb,
                strokeWidthPx = 1.5f * density,
            )
        }
    }
}
