package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.keyboard.swipe.data.dictionary.DictionaryIndexer
import com.callisto.keys.keyboard.swipe.data.dictionary.LocalDictionaryDataSource
import com.callisto.keys.keyboard.swipe.data.dictionary.WordFrequencyStore
import com.callisto.keys.keyboard.swipe.data.repository.SwipeDictionaryRepositoryImpl
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateGenerator
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateRanker
import com.callisto.keys.keyboard.swipe.domain.decoder.DefaultSwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardState
import com.callisto.keys.core.clipboard.model.ClipboardTab
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.common.DefaultDispatcherProvider
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.common.SystemTimeProvider
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaLoadingState
import com.callisto.keys.core.media.emoji.UnicodeEmojiCatalog
import com.callisto.keys.core.media.gif.BuiltInGifCatalog
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.MediaPanelState
import com.callisto.keys.core.media.model.MediaPanelTab
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.keyboard.engine.config.AutoCapMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.model.ThemeBackgroundConfig
import com.callisto.keys.keyboard.theme.model.ThemeCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CallistoKeyboardViewTest {

    private class RecordingBridge : TextEditingBridge {
        val committed = mutableListOf<String>()
        val composingUpdates = mutableListOf<String>()
        var deleteCount = 0
        val keyEvents = mutableListOf<BridgeKeyCode>()
        val actions = mutableListOf<ImeActionType>()

        override fun commitText(text: String, newCursorPosition: Int): Boolean {
            committed.add(text)
            return true
        }

        override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean {
            composingUpdates.add(text.toString())
            return true
        }

        override fun finishComposingText(): Boolean = true

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            deleteCount++
            return true
        }

        override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
            deleteCount++
            return true
        }

        override fun getTextBeforeCursor(maxChars: Int): CharSequence? = "abc"
        override fun getTextAfterCursor(maxChars: Int): CharSequence? = "xyz"
        override fun getSelectedText(): CharSequence? = null
        override fun setSelection(start: Int, end: Int): Boolean = true

        override fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean {
            keyEvents.add(keyCode)
            return true
        }

        override fun performEditorAction(action: ImeActionType): Boolean {
            actions.add(action)
            return true
        }
    }

    @Test
    fun keyboardViewHandlesTouchLongPressRepeatShiftLayoutsCursorAndAccessibility() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        lateinit var keyboardView: CallistoKeyboardView
        lateinit var processor: KeyEventProcessor
        var coldInflateMeasureMs = 0.0
        var warmInflateMeasureMs = 0.0
        var modeSwitchLayoutMs = 0.0

        try {
            instrumentation.runOnMainSync {
                val startNs = System.nanoTime()
                processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                coldInflateMeasureMs = (System.nanoTime() - startNs) / 1_000_000.0

                val warmStartNs = System.nanoTime()
                val warmView = CallistoKeyboardView(context, externalScope = scope)
                warmView.renderState(processor.state.value)
                warmView.measure(widthSpec, heightSpec)
                warmView.layout(0, 0, warmView.measuredWidth, warmView.measuredHeight)
                warmInflateMeasureMs = (System.nanoTime() - warmStartNs) / 1_000_000.0
            }

            var warmRebindMeasureMs = 0.0
            instrumentation.runOnMainSync {
                val warmRebindStartNs = System.nanoTime()
                keyboardView.applyKeyboardTheme(BuiltInThemes.Obsidian)
                keyboardView.measure(
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                warmRebindMeasureMs = (System.nanoTime() - warmRebindStartNs) / 1_000_000.0
            }

            android.util.Log.i(
                "CallistoPerf",
                "cold_inflate_measure_ms=$coldInflateMeasureMs warm_inflate_measure_ms=$warmInflateMeasureMs warm_rebind_measure_ms=$warmRebindMeasureMs",
            )
            assertTrue("Expected measurable keyboard height", keyboardView.measuredHeight > 0)
            assertTrue("Expected fast warm layout latency, got $warmInflateMeasureMs ms", warmInflateMeasureMs < 750.0)
            assertTrue("Expected fast live theme rebind latency, got $warmRebindMeasureMs ms", warmRebindMeasureMs < 150.0)

            // 1. Tap 'q' via MotionEvent
            instrumentation.runOnMainSync {
                val qTile = findTileById(keyboardView, "key_q")
                tapTile(keyboardView.gridView, qTile)
            }
            assertEquals("q", bridge.committed.last())

            // 2. Shift tap -> ONESHOT -> uppercase 'W' -> auto-reset to OFF
            instrumentation.runOnMainSync {
                val shiftTile = findTileById(keyboardView, "key_shift")
                val nodeInfo = AccessibilityNodeInfoCompat.obtain()
                ViewCompat.onInitializeAccessibilityNodeInfo(shiftTile, nodeInfo)
                assertEquals(Button::class.java.name, nodeInfo.className)
                assertEquals("Off", nodeInfo.stateDescription?.toString())
                nodeInfo.recycle()

                tapTile(keyboardView.gridView, shiftTile)
                assertEquals(ShiftState.ONESHOT, processor.state.value.shiftState)

                val wTile = findTileById(keyboardView, "key_w")
                tapTile(keyboardView.gridView, wTile)
            }
            assertEquals("W", bridge.committed.last())
            assertEquals(ShiftState.OFF, processor.state.value.shiftState)

            // 3. Long-press '.' opens popup overlay and commits '?'
            instrumentation.runOnMainSync {
                val periodTile = findTileById(keyboardView, "key_period")
                val cx = (periodTile.left + periodTile.right) * 0.5f
                val cy = (periodTile.top + periodTile.bottom) * 0.5f
                val downTime = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, cx, cy, 0),
                )
            }
            Thread.sleep(500L)
            instrumentation.waitForIdleSync()

            instrumentation.runOnMainSync {
                assertEquals(View.VISIBLE, keyboardView.popupOverlayView.visibility)
                val periodTile = findTileById(keyboardView, "key_period")
                val cx = (periodTile.left + periodTile.right) * 0.5f
                val cy = (periodTile.top + periodTile.bottom) * 0.5f
                val now = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, cx, cy, 0),
                )
                assertEquals(View.INVISIBLE, keyboardView.popupOverlayView.visibility)
            }

            // 4. Layout switching (?123 -> NUMBER -> =\< -> SYMBOL -> ABC -> ALPHABET)
            instrumentation.runOnMainSync {
                val switchStartNs = System.nanoTime()
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_mode_switch"))
                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                modeSwitchLayoutMs = (System.nanoTime() - switchStartNs) / 1_000_000.0
                android.util.Log.i("CallistoPerf", "mode_switch_layout_ms=$modeSwitchLayoutMs")
                assertEquals(KeyboardMode.NUMBER, processor.state.value.mode)

                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_to_symbol"))
                assertEquals(KeyboardMode.SYMBOL, processor.state.value.mode)

                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_mode_switch"))
                assertEquals(KeyboardMode.ALPHABET, processor.state.value.mode)
            }

            // 5. Backspace hold triggers repeat deletion and stops cleanly on ACTION_UP
            val deletesBeforeHold = bridge.deleteCount
            instrumentation.runOnMainSync {
                val bsTile = findTileById(keyboardView, "key_backspace")
                val cx = (bsTile.left + bsTile.right) * 0.5f
                val cy = (bsTile.top + bsTile.bottom) * 0.5f
                val downTime = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, cx, cy, 0),
                )
            }
            Thread.sleep(620L)
            instrumentation.waitForIdleSync()

            var deletesAtRelease = 0
            instrumentation.runOnMainSync {
                val bsTile = findTileById(keyboardView, "key_backspace")
                val cx = (bsTile.left + bsTile.right) * 0.5f
                val cy = (bsTile.top + bsTile.bottom) * 0.5f
                val now = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, cx, cy, 0),
                )
                deletesAtRelease = bridge.deleteCount
            }
            assertTrue("Expected >= 2 backspace deletes during hold, got ${deletesAtRelease - deletesBeforeHold}", deletesAtRelease - deletesBeforeHold >= 2)

            Thread.sleep(200L)
            assertEquals("Repeat must stop immediately after ACTION_UP", deletesAtRelease, bridge.deleteCount)

            // 6. Toolbar cursor buttons dispatch cursor events & password mode updates toolbar
            instrumentation.runOnMainSync {
                keyboardView.toolbarView.onCursorMoveClick?.invoke(
                    com.callisto.keys.keyboard.engine.editing.CursorDirection.LEFT,
                )
                assertTrue(bridge.keyEvents.contains(BridgeKeyCode.DPAD_LEFT))
                processor.process(
                    KeyboardEvent.SessionStarted(
                        EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                assertTrue(keyboardView.toolbarView.contentDescription.toString().contains("Secure"))
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewSupportsLanguageSwitchingSinhalaDirectAndSuggestionChips() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)

                // Switch to Sinhala Phonetic via toolbar callback
                keyboardView.toolbarView.onLanguageModeClick?.invoke(
                    com.callisto.keys.domain.model.LanguageMode.SINHALA_PHONETIC,
                )
                assertEquals(
                    com.callisto.keys.domain.model.LanguageMode.SINHALA_PHONETIC,
                    processor.state.value.languageMode,
                )

                // Tap 'm' 'a' 'm' 'a' -> composes "මම" and populates suggestion chips
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_m"))
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_a"))
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_m"))
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_a"))
                assertEquals("මම", bridge.composingUpdates.last())
                assertTrue(processor.state.value.composingState.candidates.isNotEmpty())

                // Click suggestion candidate
                val firstCandidate = processor.state.value.composingState.candidates.first()
                keyboardView.toolbarView.onCandidateClick?.invoke(firstCandidate)
                assertTrue(bridge.committed.contains(firstCandidate.text))

                // CAP_SENTENCES session in Sinhala Phonetic keeps shift OFF and lays out visible suggestion pills
                processor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            defaultLanguageMode = LanguageMode.SINHALA_PHONETIC,
                            rememberLastLanguage = false,
                        ),
                    ),
                )
                processor.process(
                    KeyboardEvent.SessionStarted(
                        EditorConfiguration(
                            autoCapMode = AutoCapMode.SENTENCES,
                            initialShiftState = ShiftState.ONESHOT,
                        ),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                assertEquals(LanguageMode.SINHALA_PHONETIC, processor.state.value.languageMode)
                assertEquals(ShiftState.OFF, processor.state.value.shiftState)

                "hari".forEach { ch ->
                    tapTile(keyboardView.gridView, findTileById(keyboardView, "key_$ch"))
                }
                assertEquals("හරි", bridge.composingUpdates.last())
                val phoneticPill = findViewByContentDescription(keyboardView.toolbarView, "Suggestion හරි")
                assertTrue(
                    "Expected laid-out visible phonetic suggestion pill",
                    phoneticPill != null && phoneticPill.visibility == View.VISIBLE &&
                        phoneticPill.width > 0 && phoneticPill.height > 0,
                )

                // Switch to English mode and type Singlish "kohom" -> lays out visible Singlish suggestion pill
                keyboardView.toolbarView.onLanguageModeClick?.invoke(
                    com.callisto.keys.domain.model.LanguageMode.ENGLISH,
                )
                "kohom".forEach { ch ->
                    tapTile(keyboardView.gridView, findTileById(keyboardView, "key_$ch"))
                }
                val singlishPill = findViewByContentDescription(keyboardView.toolbarView, "Suggestion kohomada")
                assertTrue(
                    "Expected laid-out visible Singlish pill in English mode",
                    singlishPill != null && singlishPill.visibility == View.VISIBLE &&
                        singlishPill.width > 0 && singlishPill.height > 0,
                )
                singlishPill!!.performClick()
                assertTrue(bridge.committed.contains("kohomada"))

                // Switch to Sinhala Direct -> renders Sinhala Unicode tiles
                keyboardView.toolbarView.onLanguageModeClick?.invoke(
                    com.callisto.keys.domain.model.LanguageMode.SINHALA_DIRECT,
                )
                val kaTile = findTileById(keyboardView, "si_ka")
                assertEquals("ක", kaTile.keyDefinition?.primaryLabel)
                tapTile(keyboardView.gridView, kaTile)
                assertEquals("ක", bridge.composingUpdates.last())
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewAppliesThemesTapPreviewAndLayoutCustomizationLive() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val customPreferences = KeyboardPreferences(
                    customHeightDp = 260,
                    keySizePreset = KeySizePreset.LARGE,
                    keySpacingPreset = KeySpacingPreset.WIDE,
                    keyboardWidthPercent = 90,
                    keyShapePreset = KeyShapePreset.SQUARED,
                    fontScalePreset = FontScalePreset.LARGE,
                    keyPressPreviewEnabled = true,
                )
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val defaultHeight = keyboardView.measuredHeight
                val expectedDefaultHeight = keyboardView.toolbarView.measuredHeight +
                    keyboardView.gridView.measuredHeight +
                    keyboardView.paddingTop +
                    keyboardView.paddingBottom
                assertEquals(expectedDefaultHeight, defaultHeight)
                assertTrue("IME must wrap keyboard body instead of filling 2400px screen, was $defaultHeight", defaultHeight < 1200)

                processor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            customHeightDp = customPreferences.customHeightDp,
                            keySizePreset = customPreferences.keySizePreset,
                            keySpacingPreset = customPreferences.keySpacingPreset,
                            keyboardWidthPercent = customPreferences.keyboardWidthPercent,
                            keyShapePreset = customPreferences.keyShapePreset,
                            fontScalePreset = customPreferences.fontScalePreset,
                            keyPressPreviewEnabled = customPreferences.keyPressPreviewEnabled,
                        ),
                    ),
                )
                keyboardView.renderState(processor.state.value)

                val customTheme = KeyboardTheme(
                    id = "custom_live_test",
                    name = "Custom Live",
                    description = "Gradient theme for instrumentation check",
                    category = ThemeCategory.CUSTOM,
                    keyboardBackground = 0xFF141824.toInt(),
                    keyBackground = 0xFF232B3E.toInt(),
                    keyBackgroundPressed = 0xFF33415F.toInt(),
                    keyTextColor = 0xFFF4F6FA.toInt(),
                    secondaryTextColor = 0xFFA6B4CC.toInt(),
                    accentColor = 0xFF4C8DFF.toInt(),
                    specialKeyBackground = 0xFF1B2233.toInt(),
                    specialKeyTextColor = 0xFFF4F6FA.toInt(),
                    borderColor = 0xFF34415E.toInt(),
                    isCustom = true,
                    backgroundConfig = ThemeBackgroundConfig(
                        type = BackgroundStyleType.GRADIENT,
                        gradientStartArgb = 0xFF101828.toInt(),
                        gradientEndArgb = 0xFF1E293B.toInt(),
                    ),
                )

                val themesToApply = listOf(
                    BuiltInThemes.MinimalLight,
                    BuiltInThemes.Aurora,
                    BuiltInThemes.RoseGold,
                    customTheme,
                )

                themesToApply.forEach { theme ->
                    keyboardView.applyKeyboardTheme(theme, customPreferences)
                    keyboardView.measure(widthSpec, heightSpec)
                    keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                    assertTrue(keyboardView.measuredHeight >= defaultHeight)
                    assertTrue("Themed height must remain compact under AT_MOST(2400), was ${keyboardView.measuredHeight}", keyboardView.measuredHeight < 1200)

                    // Verify English, Sinhala Phonetic, and Sinhala Direct remain interactive after live theme swap.
                    keyboardView.toolbarView.onLanguageModeClick?.invoke(LanguageMode.ENGLISH)
                    tapTile(keyboardView.gridView, findTileById(keyboardView, "key_q"))
                    assertEquals("q", bridge.committed.last())

                    keyboardView.toolbarView.onLanguageModeClick?.invoke(LanguageMode.SINHALA_PHONETIC)
                    assertEquals(LanguageMode.SINHALA_PHONETIC, processor.state.value.languageMode)

                    keyboardView.toolbarView.onLanguageModeClick?.invoke(LanguageMode.SINHALA_DIRECT)
                    val kaTile = findTileById(keyboardView, "si_ka")
                    assertEquals("ක", kaTile.keyDefinition?.primaryLabel)
                }

                // Verify live key press preview popup opens on ACTION_DOWN and closes on ACTION_UP without triggering relayout.
                keyboardView.toolbarView.onLanguageModeClick?.invoke(LanguageMode.ENGLISH)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val qTile = findTileById(keyboardView, "key_q")
                val cx = (qTile.left + qTile.right) * 0.5f
                val cy = (qTile.top + qTile.bottom) * 0.5f
                val now = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, cx, cy, 0),
                )
                assertEquals(View.VISIBLE, keyboardView.popupOverlayView.visibility)
                assertFalse("Popup overlay show must not force keyboard relayout", keyboardView.isLayoutRequested)
                keyboardView.gridView.onTouchEvent(
                    MotionEvent.obtain(now, now + 20L, MotionEvent.ACTION_UP, cx, cy, 0),
                )
                assertEquals(View.INVISIBLE, keyboardView.popupOverlayView.visibility)
                assertFalse("Popup overlay hide must not force keyboard relayout", keyboardView.isLayoutRequested)

                // Verify rapid multi-character typing never drops keystrokes.
                val startCommitCount = bridge.committed.size
                listOf("key_h", "key_e", "key_l", "key_l", "key_o").forEach { keyId ->
                    tapTile(keyboardView.gridView, findTileById(keyboardView, keyId))
                }
                assertEquals(listOf("h", "e", "l", "l", "o"), bridge.committed.drop(startCommitCount))
                assertFalse("Normal typing must not force keyboard relayout", keyboardView.isLayoutRequested)

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewRendersEnglishNextWordSuggestionsSentenceAssistAndKeepsZeroRelayout() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        val editableBridge = object : TextEditingBridge {
            val buffer = StringBuilder()
            var selected: String? = null

            override fun commitText(text: String, newCursorPosition: Int): Boolean {
                buffer.append(text)
                selected = null
                return true
            }

            override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean = true
            override fun finishComposingText(): Boolean = true

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                val del = beforeLength.coerceAtMost(buffer.length)
                if (del > 0) buffer.delete(buffer.length - del, buffer.length)
                return true
            }

            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
                deleteSurroundingText(beforeLength, afterLength)

            override fun getTextBeforeCursor(maxChars: Int): CharSequence? = buffer.takeLast(maxChars)
            override fun getTextAfterCursor(maxChars: Int): CharSequence? = ""
            override fun getSelectedText(): CharSequence? = selected
            override fun setSelection(start: Int, end: Int): Boolean = true
            override fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean = true
            override fun performEditorAction(action: ImeActionType): Boolean = true
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(editableBridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertTrue("Expected compact keyboard height < 1200, was ${keyboardView.measuredHeight}", keyboardView.measuredHeight < 1200)

                // Type "how are " via motion touches -> verifies live smart next-word suggestions without relayout
                listOf("key_h", "key_o", "key_w", "key_space", "key_a", "key_r", "key_e", "key_space").forEach { id ->
                    tapTile(keyboardView.gridView, findTileById(keyboardView, id))
                }
                val nextWords = processor.state.value.composingState.smartSuggestions
                assertEquals(listOf("you", "we", "they"), nextWords.map { it.text })
                assertFalse("Suggestion updates must not force relayout", keyboardView.isLayoutRequested)

                // Tap top smart suggestion ("you") -> commits "you "
                keyboardView.toolbarView.onSuggestionClick?.invoke(nextWords.first())
                assertEquals("how are you ", editableBridge.buffer.toString())

                // Dismiss suggestion strip cleanly
                keyboardView.toolbarView.onDismissSuggestionsClick?.invoke()
                assertTrue(processor.state.value.composingState.smartSuggestions.isEmpty())
                assertFalse("Dismissing suggestions must not force relayout", keyboardView.isLayoutRequested)

                // Activate Sentence Assist & apply a local grammar fix over selected text
                editableBridge.selected = "i has teh book"
                processor.process(KeyboardEvent.SelectionChanged(0, 14, selectedText = "i has teh book"))
                keyboardView.renderState(processor.state.value)
                keyboardView.toolbarView.onSentenceAssistClick?.invoke(RewriteStyle.GRAMMAR_FIX)
                processor.process(
                    KeyboardEvent.SentenceAssistUpdated(
                        originalText = "i has teh book",
                        style = RewriteStyle.GRAMMAR_FIX,
                        suggestions = listOf(
                            AISuggestion(
                                text = "I have the book",
                                originalInput = "i has teh book",
                                suggestionType = SuggestionType.GRAMMAR_CORRECTION,
                                confidenceScore = 0.92f,
                                source = SuggestionSource.LOCAL_GRAMMAR_ENGINE,
                            ),
                        ),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                assertTrue(processor.state.value.composingState.sentenceAssistVisible)

                val fixSuggestion = processor.state.value.composingState.sentenceAssistSuggestions.first()
                keyboardView.toolbarView.onApplySentenceAssistClick?.invoke(fixSuggestion)
                assertFalse(processor.state.value.composingState.sentenceAssistVisible)
                assertTrue(editableBridge.buffer.toString().endsWith("I have the book"))

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewSpawnsFallingFlowersWhileTypingAndRespectsToggleAndSensitiveFields() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)

                // 1. Default fallingFlowersEnabled = true -> tapping a key spawns falling petals with zero relayout
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_k"))
                assertTrue(keyboardView.flowerOverlayView.activePetalCount > 0)
                assertEquals(View.VISIBLE, keyboardView.flowerOverlayView.visibility)
                assertFalse("Spawning flowers must not trigger relayout", keyboardView.isLayoutRequested)

                // 2. Toggling both effects OFF immediately clears particles and prevents new spawns
                processor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            fallingFlowersEnabled = false,
                            fallingHeartsEnabled = false,
                        ),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                assertEquals(0, keyboardView.flowerOverlayView.activePetalCount)
                assertEquals(View.INVISIBLE, keyboardView.flowerOverlayView.visibility)
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_a"))
                assertEquals(0, keyboardView.flowerOverlayView.activePetalCount)
                assertFalse("Disabled flower/heart toggles must not trigger relayout", keyboardView.isLayoutRequested)

                // 3. Re-enabled effects stay suppressed inside sensitive/password fields
                processor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            fallingFlowersEnabled = true,
                            fallingHeartsEnabled = true,
                        ),
                    ),
                )
                processor.process(
                    KeyboardEvent.SessionStarted(
                        EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_b"))
                assertEquals(0, keyboardView.flowerOverlayView.activePetalCount)

                keyboardView.releaseCachedResources()

                // 4. Full-screen sky mode spans 2400px height while keeping keyboardBodyView compact at the bottom
                val fullProcessor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val fullScreenKeyboard = CallistoKeyboardView(
                    context = context,
                    externalScope = scope,
                    fullScreenOverlaySupported = true,
                ).apply {
                    onKeyboardEvent = { event ->
                        fullProcessor.process(event)
                        renderState(fullProcessor.state.value)
                    }
                    renderState(fullProcessor.state.value)
                }
                fullScreenKeyboard.measure(widthSpec, heightSpec)
                fullScreenKeyboard.layout(0, 0, fullScreenKeyboard.measuredWidth, fullScreenKeyboard.measuredHeight)
                val compactBodyHeight = fullScreenKeyboard.keyboardBodyView.measuredHeight
                assertEquals(2400, fullScreenKeyboard.measuredHeight)
                assertTrue("Keyboard body must stay compact (<1200), was $compactBodyHeight", compactBodyHeight < 1200)
                assertEquals(2400 - compactBodyHeight, fullScreenKeyboard.keyboardBodyView.top)

                // Default: both flowers and hearts spawn from the top of the screen
                tapTile(fullScreenKeyboard.gridView, findTileById(fullScreenKeyboard, "key_h"))
                assertTrue(fullScreenKeyboard.flowerOverlayView.activeFlowerCount > 0)
                assertTrue(fullScreenKeyboard.flowerOverlayView.activeHeartCount > 0)
                assertFalse("Full-screen flower/heart spawn must not trigger relayout", fullScreenKeyboard.isLayoutRequested)

                // Flowers OFF + Hearts ON -> clears flowers, keeps full-screen 2400px sky, spawns only hearts
                fullProcessor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            fallingFlowersEnabled = false,
                            fallingHeartsEnabled = true,
                        ),
                    ),
                )
                fullScreenKeyboard.renderState(fullProcessor.state.value)
                assertEquals(0, fullScreenKeyboard.flowerOverlayView.activeFlowerCount)
                fullScreenKeyboard.measure(widthSpec, heightSpec)
                fullScreenKeyboard.layout(0, 0, fullScreenKeyboard.measuredWidth, fullScreenKeyboard.measuredHeight)
                assertEquals(2400, fullScreenKeyboard.measuredHeight)
                tapTile(fullScreenKeyboard.gridView, findTileById(fullScreenKeyboard, "key_j"))
                assertEquals(0, fullScreenKeyboard.flowerOverlayView.activeFlowerCount)
                assertTrue(fullScreenKeyboard.flowerOverlayView.activeHeartCount >= 3)

                // Both OFF -> collapses back to compact keyboardBodyView height with zero particles
                fullProcessor.process(
                    KeyboardEvent.ConfigurationUpdated(
                        KeyboardConfiguration(
                            fallingFlowersEnabled = false,
                            fallingHeartsEnabled = false,
                        ),
                    ),
                )
                fullScreenKeyboard.renderState(fullProcessor.state.value)
                fullScreenKeyboard.measure(widthSpec, heightSpec)
                fullScreenKeyboard.layout(0, 0, fullScreenKeyboard.measuredWidth, fullScreenKeyboard.measuredHeight)
                assertEquals(compactBodyHeight, fullScreenKeyboard.measuredHeight)
                assertEquals(0, fullScreenKeyboard.flowerOverlayView.activePetalCount)

                fullScreenKeyboard.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewRendersVoiceMicButtonAndVoiceSessionStatesWithoutRelayout() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                var micClicks = 0
                var confirmClicks = 0
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    onVoiceMicClick = { micClicks++ }
                    onVoiceConfirmClick = { confirmClicks++ }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)

                assertEquals(View.VISIBLE, keyboardView.toolbarView.micButtonView.visibility)
                keyboardView.toolbarView.micButtonView.performClick()
                assertEquals(1, micClicks)

                // Transition to LISTENING -> PARTIAL_RESULT -> FINAL_RESULT confirmation strip without relayout
                keyboardView.renderVoiceState(
                    snapshot = VoiceSessionSnapshot(
                        sessionId = 1L,
                        state = VoiceInputState.LISTENING,
                        activeLanguage = VoiceLanguagePreference.SINHALA,
                    ),
                    voiceTypingEnabled = true,
                    sensitive = false,
                )
                assertFalse("Voice listening render must not force relayout", keyboardView.isLayoutRequested)

                keyboardView.renderVoiceState(
                    snapshot = VoiceSessionSnapshot(
                        sessionId = 1L,
                        state = VoiceInputState.PARTIAL_RESULT,
                        activeLanguage = VoiceLanguagePreference.SINHALA,
                        partialTranscript = "මම ගෙදර",
                    ),
                    voiceTypingEnabled = true,
                    sensitive = false,
                )
                assertFalse("Voice partial render must not force relayout", keyboardView.isLayoutRequested)

                keyboardView.renderVoiceState(
                    snapshot = VoiceSessionSnapshot(
                        sessionId = 1L,
                        state = VoiceInputState.FINAL_RESULT,
                        activeLanguage = VoiceLanguagePreference.SINHALA,
                        finalTranscript = "මම ගෙදර යනවා",
                        awaitingConfirmation = true,
                    ),
                    voiceTypingEnabled = true,
                    sensitive = false,
                )
                keyboardView.onVoiceConfirmClick?.invoke()
                assertEquals(1, confirmClicks)

                // Password/sensitive field must hide microphone button cleanly without relayout
                keyboardView.renderVoiceState(
                    snapshot = VoiceSessionSnapshot(),
                    voiceTypingEnabled = true,
                    sensitive = true,
                )
                assertEquals(View.INVISIBLE, keyboardView.toolbarView.micButtonView.visibility)
                assertFalse("Sensitive mic hide must not force relayout", keyboardView.isLayoutRequested)

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewRendersClipboardPanelTabsSearchAndThemeWithoutHeightJumpOrRelayoutDuringTyping() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                var pastedItem: ClipboardItem? = null
                var pastedSnippet: TextSnippet? = null
                val sampleItem = ClipboardItem(
                    id = 1L,
                    content = "මම ගෙදර යනවා 👋",
                    category = ClipboardCategory.GENERAL,
                    createdAt = 1000L,
                    updatedAt = 2000L,
                    isPinned = true,
                    contentHash = "h1",
                    previewText = "මම ගෙදර යනවා 👋",
                    characterCount = 15,
                )
                val sampleSnippet = TextSnippet(
                    id = 2L,
                    title = "Colombo Office",
                    content = "No. 42, Galle Road\nColombo 03",
                    category = SnippetCategory.ADDRESS,
                    createdAt = 1000L,
                    updatedAt = 2000L,
                    isFavorite = true,
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    onClipboardPasteItemClick = { pastedItem = it }
                    onClipboardPasteSnippetClick = { pastedSnippet = it }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val baselineBodyHeight = keyboardView.keyboardBodyView.height

                // Clipboard toolbar button is visible and opening clipboard panel keeps body height constant
                assertEquals(View.VISIBLE, keyboardView.toolbarView.clipboardButtonView.visibility)
                val openState = ClipboardState(
                    isPanelOpen = true,
                    activeTab = ClipboardTab.RECENT,
                    recentItems = listOf(sampleItem),
                    pinnedItems = listOf(sampleItem),
                    snippets = listOf(sampleSnippet),
                )
                keyboardView.renderClipboardState(openState, sensitive = false)
                assertEquals(View.VISIBLE, keyboardView.clipboardPanelView.visibility)
                assertEquals(View.INVISIBLE, keyboardView.gridView.visibility)

                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)

                // Apply Minimal Light Phase 4 theme cleanly to clipboard panel
                keyboardView.applyKeyboardTheme(BuiltInThemes.MinimalLight)

                // Trigger paste callbacks on item and snippets tab
                keyboardView.onClipboardPasteItemClick?.invoke(sampleItem)
                assertEquals("මම ගෙදර යනවා 👋", pastedItem?.content)

                keyboardView.renderClipboardState(
                    openState.copy(activeTab = ClipboardTab.SNIPPETS),
                    sensitive = false,
                )
                keyboardView.onClipboardPasteSnippetClick?.invoke(sampleSnippet)
                assertEquals("No. 42, Galle Road\nColombo 03", pastedSnippet?.content)

                // Search mode keeps gridView visible for typing and shows search bar in toolbar without height jump
                keyboardView.renderClipboardState(
                    openState.copy(isSearchActive = true, searchQuery = "Colombo"),
                    sensitive = false,
                )
                assertEquals(View.VISIBLE, keyboardView.gridView.visibility)
                assertEquals(View.INVISIBLE, keyboardView.clipboardPanelView.visibility)

                // Sensitive field hides clipboard toolbar button & closes panel cleanly
                keyboardView.renderClipboardState(openState, sensitive = true)
                assertEquals(View.INVISIBLE, keyboardView.toolbarView.clipboardButtonView.visibility)
                assertEquals(View.INVISIBLE, keyboardView.clipboardPanelView.visibility)

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewRendersMediaPanelTabsSkinToneGifFallbackAndThemeWithoutHeightJump() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val cacheMgr = MediaCacheManager(context, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val gifRenderer = OriginalGifRenderer(cacheMgr, DefaultDispatcherProvider(), NoOpCallistoLogger)
        val generatedGif = kotlinx.coroutines.runBlocking { gifRenderer.ensureGifFile("gif_ayubowan") }
        assertTrue("Expected built-in GIF file to be generated", generatedGif != null && generatedGif.exists() && generatedGif.length() > 100L)
        val decodedBmp = BitmapFactory.decodeFile(generatedGif!!.absolutePath)
        assertTrue("Expected BitmapFactory to decode GIF89a at 160x120", decodedBmp != null && decodedBmp.width == 160 && decodedBmp.height == 120)
        decodedBmp?.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(generatedGif))
            assertTrue("Expected AnimatedImageDrawable on Android P+", drawable is AnimatedImageDrawable)
        }

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                var clickedEmoji: String? = null
                var insertedSticker: Sticker? = null
                var previewedSticker: Sticker? = null
                val keyboardView = CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event ->
                        processor.process(event)
                        renderState(processor.state.value)
                    }
                    onMediaEmojiClick = { clickedEmoji = it.unicode }
                    onMediaStickerInsertClick = { insertedSticker = it }
                    onMediaStickerSelectForPreview = { previewedSticker = it }
                    onMediaLoadGifThumbnail = { url ->
                        BuiltInGifCatalog.extractId(url)?.let { gifRenderer.loadPreviewBitmap(it) }
                    }
                    onMediaLoadGifPreviewFile = { gif ->
                        BuiltInGifCatalog.extractId(gif.mediaUrl)?.let { gifRenderer.ensureGifFile(it) }
                    }
                    renderState(processor.state.value)
                }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val baselineBodyHeight = keyboardView.keyboardBodyView.height

                assertEquals(View.VISIBLE, keyboardView.toolbarView.mediaButtonView.visibility)

                val sampleEmojis = UnicodeEmojiCatalog.allEmojis
                    .filter { it.category == EmojiCategory.SMILEYS_EMOTION }
                    .take(12)
                val openEmojiState = MediaPanelState(
                    isPanelOpen = true,
                    activeTab = MediaPanelTab.EMOJI,
                    selectedEmojiCategory = EmojiCategory.SMILEYS_EMOTION,
                    skinTone = EmojiSkinTonePreference.MEDIUM,
                    emojis = sampleEmojis,
                    stickerPacks = BuiltInStickerCatalog.builtInPacks,
                )
                keyboardView.renderMediaState(openEmojiState, sensitive = false)
                assertEquals(View.VISIBLE, keyboardView.mediaPanelView.visibility)
                assertEquals(View.INVISIBLE, keyboardView.gridView.visibility)

                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)

                keyboardView.onMediaEmojiClick?.invoke(sampleEmojis.first())
                assertEquals(sampleEmojis.first().unicode, clickedEmoji)

                // Switch to GIF tab & Stickers tab + apply Minimal Light theme without height jump
                val builtInGifPage = BuiltInGifCatalog.trending(cursor = null, limit = 4)
                val openGifState = openEmojiState.copy(
                    activeTab = MediaPanelTab.GIF,
                    gifLoadingState = MediaLoadingState.Loaded,
                    gifResults = builtInGifPage.items,
                )
                keyboardView.renderMediaState(openGifState, sensitive = false)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)

                val firstGif = builtInGifPage.items.first()
                val gifCard = findViewByContentDescription(keyboardView.mediaPanelView, firstGif.contentDescription)
                assertTrue("Expected built-in GIF card to be rendered", gifCard != null && gifCard.visibility == View.VISIBLE)

                keyboardView.renderMediaState(openGifState.copy(previewGif = firstGif), sensitive = false)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)
                val sendGifBtn = findViewByContentDescription(keyboardView.mediaPanelView, "Insert ${firstGif.title}")
                assertTrue(
                    "Expected Send GIF preview button inside fixed panel bounds",
                    sendGifBtn != null && sendGifBtn.visibility == View.VISIBLE && sendGifBtn.height > 0,
                )

                keyboardView.applyKeyboardTheme(BuiltInThemes.MinimalLight)

                val firstSticker = BuiltInStickerCatalog.builtInPacks.first().stickers.first()
                val openStickersState = openEmojiState.copy(
                    activeTab = MediaPanelTab.STICKERS,
                    selectedStickerPackId = BuiltInStickerCatalog.builtInPacks.first().id,
                )
                keyboardView.renderMediaState(openStickersState, sensitive = false)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)

                // Single-tap sends sticker directly; long-press opens compact preview
                val stickerCard = findViewByContentDescription(
                    keyboardView.mediaPanelView,
                    "Send sticker ${firstSticker.displayName}",
                )
                assertTrue("Expected sticker card to be rendered", stickerCard != null)
                stickerCard!!.performClick()
                assertEquals(firstSticker.id, insertedSticker?.id)
                stickerCard.performLongClick()
                assertEquals(firstSticker.id, previewedSticker?.id)

                // Compact preview keeps Send button visible inside fixed panel bounds
                keyboardView.renderMediaState(
                    openStickersState.copy(previewSticker = firstSticker),
                    sensitive = false,
                )
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                assertEquals(baselineBodyHeight, keyboardView.keyboardBodyView.height)
                val sendPreviewBtn = findViewByContentDescription(
                    keyboardView.mediaPanelView,
                    "Insert ${firstSticker.displayName}",
                )
                assertTrue(
                    "Preview Send button must be visible and fit inside media panel",
                    sendPreviewBtn != null && sendPreviewBtn.visibility == View.VISIBLE && sendPreviewBtn.height > 0,
                )

                // Sensitive field hides media toolbar button & closes panel cleanly
                keyboardView.renderMediaState(openStickersState, sensitive = true)
                assertEquals(View.INVISIBLE, keyboardView.toolbarView.mediaButtonView.visibility)
                assertEquals(View.INVISIBLE, keyboardView.mediaPanelView.visibility)

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun keyboardViewRecognizesRealSwipeGestureInsertsWordSupportsAlternativeSelectionAndCancelsSafely() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = RecordingBridge()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        val englishSeed = EnglishSeedDictionary()
        val sinhalaRepo = InMemorySinhalaDictionaryRepository()
        val norm = SinhalaNormalizationService()
        val swipeRepo = SwipeDictionaryRepositoryImpl(
            LocalDictionaryDataSource(englishSeed),
            InMemoryPersonalDictionaryRepository(),
            sinhalaRepo,
            norm,
            DictionaryIndexer(),
            WordFrequencyStore(),
        )
        kotlinx.coroutines.runBlocking { swipeRepo.ensureIndexed() }
        val hitTester = KeyHitTester()
        val normalizer = GestureNormalizer()
        val decoder = DefaultSwipeDecoder(
            CandidateGenerator(swipeRepo, hitTester),
            CandidateRanker(normalizer, swipeRepo, NextWordPredictor(AIPrivacyManager()), ContextBuilder()),
            RuleBasedSinhalaTransliterationEngine(sinhalaRepo, norm),
        )

        try {
            instrumentation.runOnMainSync {
                val processor = KeyEventProcessor(
                    dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
                    timeProvider = SystemTimeProvider(),
                )
                val keyboardView = CallistoKeyboardView(context, externalScope = scope)
                keyboardView.onKeyboardEvent = { event -> processor.process(event) }
                keyboardView.renderState(processor.state.value)

                var capturedPath: GesturePath? = null
                var capturedGeometry: KeyboardGeometry? = null
                var cancelledCount = 0
                keyboardView.onSwipeCompleted = { path, geometry ->
                    capturedPath = path
                    capturedGeometry = geometry
                }
                keyboardView.onSwipeCancelled = { cancelledCount++ }

                val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)

                // 1. Normal tap typing continues to work
                tapTile(keyboardView.gridView, findTileById(keyboardView, "key_a"))
                assertEquals(listOf("a"), bridge.committed)
                bridge.committed.clear()

                // 2. Real MotionEvent swipe across measured key_h -> key_e -> key_l -> key_o
                val swipeIds = listOf("key_h", "key_e", "key_l", "key_o")
                val tiles = swipeIds.map { findTileById(keyboardView, it) }
                val baseTime = SystemClock.uptimeMillis()
                var t = baseTime
                val startX = (tiles.first().left + tiles.first().right) * 0.5f
                val startY = (tiles.first().top + tiles.first().bottom) * 0.5f
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(baseTime, t, MotionEvent.ACTION_DOWN, startX, startY, 0))
                for (i in 0 until tiles.lastIndex) {
                    val a = tiles[i]
                    val b = tiles[i + 1]
                    val ax = (a.left + a.right) * 0.5f
                    val ay = (a.top + a.bottom) * 0.5f
                    val bx = (b.left + b.right) * 0.5f
                    val by = (b.top + b.bottom) * 0.5f
                    for (step in 1..4) {
                        t += 20L
                        val f = step / 4f
                        keyboardView.gridView.onTouchEvent(
                            MotionEvent.obtain(baseTime, t, MotionEvent.ACTION_MOVE, ax + (bx - ax) * f, ay + (by - ay) * f, 0),
                        )
                    }
                }
                val endX = (tiles.last().left + tiles.last().right) * 0.5f
                val endY = (tiles.last().top + tiles.last().bottom) * 0.5f
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(baseTime, t + 20L, MotionEvent.ACTION_UP, endX, endY, 0))

                assertTrue("Expected swipe gesture to complete without stray tap", capturedPath != null && capturedGeometry != null)
                assertTrue("Expected no stray KeyPress during swipe", bridge.committed.isEmpty())

                val decodeResult = decoder.decode(
                    path = capturedPath!!,
                    geometry = capturedGeometry!!,
                    config = SwipeConfiguration(candidateCount = 3),
                )
                assertTrue("Expected Recognized swipe result, got $decodeResult", decodeResult is GestureResult.Recognized)
                val recognized = decodeResult as GestureResult.Recognized
                assertEquals("hello", recognized.candidates.first().word.lowercase())
                assertTrue("Decode latency should remain responsive (< 250ms)", recognized.decodeTimeMs < 250L)

                val aiSuggestions = recognized.candidates.map {
                    AISuggestion(
                        text = it.word,
                        originalInput = it.rawKeySequence,
                        language = it.languageTag,
                        suggestionType = SuggestionType.SWIPE_CANDIDATE,
                        confidenceScore = it.confidence,
                        source = SuggestionSource.SWIPE_DECODER,
                    )
                }
                processor.process(
                    KeyboardEvent.SwipeWordCommitted(
                        word = aiSuggestions.first().text,
                        leadingSpace = false,
                        suggestions = aiSuggestions,
                        languageMode = LanguageMode.ENGLISH,
                    ),
                )
                keyboardView.renderState(processor.state.value)
                assertEquals(listOf("hello"), bridge.committed)

                // Selecting alternative replaces inserted word cleanly without duplication
                val alt = AISuggestion(
                    text = "help",
                    originalInput = "helo",
                    language = "en",
                    suggestionType = SuggestionType.SWIPE_CANDIDATE,
                    confidenceScore = 0.72f,
                    source = SuggestionSource.SWIPE_DECODER,
                )
                processor.process(KeyboardEvent.SuggestionSelected(alt))
                assertTrue("Expected delete+replace before cursor", bridge.deleteCount > 0)
                assertEquals("help", bridge.committed.last())

                // 3. ACTION_CANCEL during swipe does not emit swipe completion or key press
                capturedPath = null
                val preCancelCommits = bridge.committed.size
                val cancelBase = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(cancelBase, cancelBase, MotionEvent.ACTION_DOWN, startX, startY, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(cancelBase, cancelBase + 30L, MotionEvent.ACTION_MOVE, endX, endY, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(cancelBase, cancelBase + 50L, MotionEvent.ACTION_CANCEL, endX, endY, 0))
                assertTrue(capturedPath == null)
                assertEquals(preCancelCommits, bridge.committed.size)
                assertTrue(cancelledCount > 0)

                // 4. Sensitive password field disables swipe tracking completely
                processor.process(
                    KeyboardEvent.SessionStarted(
                        EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
                    ),
                )
                keyboardView.renderState(processor.state.value)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val pwBase = SystemClock.uptimeMillis()
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(pwBase, pwBase, MotionEvent.ACTION_DOWN, startX, startY, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(pwBase, pwBase + 40L, MotionEvent.ACTION_MOVE, endX, endY, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(pwBase, pwBase + 60L, MotionEvent.ACTION_UP, endX, endY, 0))
                assertTrue("Expected swipe disabled in password field", capturedPath == null)

                // 5. Number layout disables swipe tracking cleanly
                processor.process(
                    KeyboardEvent.SessionStarted(
                        EditorConfiguration(fieldType = EditorFieldType.TEXT, isSensitive = false),
                    ),
                )
                processor.process(KeyboardEvent.KeyPress(com.callisto.keys.keyboard.engine.event.KeyAction.SwitchMode(KeyboardMode.NUMBER)))
                keyboardView.renderState(processor.state.value)
                keyboardView.measure(widthSpec, heightSpec)
                keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)
                val numBase = SystemClock.uptimeMillis()
                val numTile = findTileById(keyboardView, "num_1")
                val numTile2 = findTileById(keyboardView, "num_5")
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(numBase, numBase, MotionEvent.ACTION_DOWN, (numTile.left + numTile.right) * 0.5f, (numTile.top + numTile.bottom) * 0.5f, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(numBase, numBase + 40L, MotionEvent.ACTION_MOVE, (numTile2.left + numTile2.right) * 0.5f, (numTile2.top + numTile2.bottom) * 0.5f, 0))
                keyboardView.gridView.onTouchEvent(MotionEvent.obtain(numBase, numBase + 60L, MotionEvent.ACTION_UP, (numTile2.left + numTile2.right) * 0.5f, (numTile2.top + numTile2.bottom) * 0.5f, 0))
                assertTrue("Expected swipe disabled in number mode", capturedPath == null)

                keyboardView.releaseCachedResources()
            }
        } finally {
            scope.cancel()
        }
    }

    private fun findTileById(keyboardView: CallistoKeyboardView, id: String): KeyTileView {
        for (i in 0 until keyboardView.gridView.childCount) {
            val child = keyboardView.gridView.getChildAt(i) as? KeyTileView ?: continue
            if (child.keyDefinition?.id == id) return child
        }
        error("Key tile not found: $id")
    }

    private fun findViewByContentDescription(root: View, description: String): View? {
        if (root.contentDescription?.toString() == description) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) {
                val match = findViewByContentDescription(root.getChildAt(i), description)
                if (match != null) return match
            }
        }
        return null
    }

    private fun tapTile(gridView: KeyboardGridView, tile: KeyTileView) {
        val cx = (tile.left + tile.right) * 0.5f
        val cy = (tile.top + tile.bottom) * 0.5f
        val now = SystemClock.uptimeMillis()
        gridView.onTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, cx, cy, 0))
        gridView.onTouchEvent(MotionEvent.obtain(now, now + 20L, MotionEvent.ACTION_UP, cx, cy, 0))
    }
}
