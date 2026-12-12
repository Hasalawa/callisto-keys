package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.callisto.keys.core.common.SystemTimeProvider
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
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

            assertTrue("Expected measurable keyboard height", keyboardView.measuredHeight > 0)
            assertTrue("Expected fast warm layout latency, got $warmInflateMeasureMs ms", warmInflateMeasureMs < 250.0)
            android.util.Log.i("CallistoPerf", "cold_inflate_measure_ms=$coldInflateMeasureMs warm_inflate_measure_ms=$warmInflateMeasureMs")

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
                assertEquals(View.GONE, keyboardView.popupOverlayView.visibility)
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

    private fun findTileById(keyboardView: CallistoKeyboardView, id: String): KeyTileView {
        for (i in 0 until keyboardView.gridView.childCount) {
            val child = keyboardView.gridView.getChildAt(i) as? KeyTileView ?: continue
            if (child.keyDefinition?.id == id) return child
        }
        error("Key tile not found: $id")
    }

    private fun tapTile(gridView: KeyboardGridView, tile: KeyTileView) {
        val cx = (tile.left + tile.right) * 0.5f
        val cy = (tile.top + tile.bottom) * 0.5f
        val now = SystemClock.uptimeMillis()
        gridView.onTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, cx, cy, 0))
        gridView.onTouchEvent(MotionEvent.obtain(now, now + 20L, MotionEvent.ACTION_UP, cx, cy, 0))
    }
}
