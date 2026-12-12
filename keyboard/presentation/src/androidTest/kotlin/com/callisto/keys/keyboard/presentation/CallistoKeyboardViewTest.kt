package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callisto.keys.keyboard.engine.EditorContext
import com.callisto.keys.keyboard.engine.EditorFieldType
import com.callisto.keys.keyboard.engine.KeyAction
import com.callisto.keys.keyboard.engine.KeyboardLayoutFactory
import com.callisto.keys.keyboard.engine.KeyboardMode
import com.callisto.keys.keyboard.engine.KeyboardState
import com.callisto.keys.keyboard.engine.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CallistoKeyboardViewTest {

    @Test
    fun keyboardViewInitializesRendersLayoutsAndDispatchesKeyClicks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyboardView = CallistoKeyboardView(context)
        val recordedActions = mutableListOf<KeyAction>()

        keyboardView.setCallbacks(
            onKeyAction = { recordedActions.add(it) },
            onKeyLongPress = { false },
            onKeyRepeat = { false },
        )

        val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        keyboardView.measure(widthSpec, heightSpec)
        keyboardView.layout(0, 0, keyboardView.measuredWidth, keyboardView.measuredHeight)

        assertTrue(keyboardView.measuredHeight > 0)
        assertTrue(keyboardView.gridView.childCount > 25)

        val firstTile = keyboardView.gridView.getChildAt(0) as KeyTileView
        assertEquals("q", firstTile.keyDefinition?.primaryLabel)
        assertTrue(firstTile.performClick())
        assertEquals(KeyAction.CommitText("q"), recordedActions.last())

        val numberState = KeyboardState(
            mode = KeyboardMode.NUMBER,
            layout = KeyboardLayoutFactory.buildLayout(
                mode = KeyboardMode.NUMBER,
                shiftState = ShiftState.UNSHIFTED,
                editorContext = EditorContext.Default,
            ),
        )
        keyboardView.renderState(numberState)
        val numFirstTile = keyboardView.gridView.getChildAt(0) as KeyTileView
        assertEquals("1", numFirstTile.keyDefinition?.primaryLabel)

        val sensitiveContext = EditorContext(
            fieldType = EditorFieldType.PASSWORD,
            isSensitive = true,
        )
        keyboardView.renderState(
            KeyboardState(
                mode = KeyboardMode.ALPHABET,
                editorContext = sensitiveContext,
                layout = KeyboardLayoutFactory.buildLayout(
                    mode = KeyboardMode.ALPHABET,
                    shiftState = ShiftState.UNSHIFTED,
                    editorContext = sensitiveContext,
                ),
            ),
        )
        assertNotNull(keyboardView.toolbarView.contentDescription)
        assertTrue(keyboardView.toolbarView.contentDescription.toString().contains("Secure"))
    }
}
