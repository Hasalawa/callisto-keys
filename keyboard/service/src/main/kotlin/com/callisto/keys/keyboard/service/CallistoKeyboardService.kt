package com.callisto.keys.keyboard.service

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.keyboard.engine.EditorFieldType
import com.callisto.keys.keyboard.engine.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.KeyboardEventProcessor
import com.callisto.keys.keyboard.presentation.CallistoKeyboardView
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val TAG = "CallistoKeyboardService"

/**
 * Genuine Android Input Method Editor service for Callisto Keys.
 * Manages IME lifecycle, editor classification, preference synchronization,
 * and low-latency custom View rendering.
 */
@AndroidEntryPoint
class CallistoKeyboardService : InputMethodService() {

    @Inject
    lateinit var observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var logger: CallistoLogger

    private lateinit var serviceScope: CoroutineScope
    private lateinit var inputConnectionHandler: AndroidInputConnectionHandler
    private lateinit var eventProcessor: KeyboardEventProcessor

    private var keyboardView: CallistoKeyboardView? = null
    private var latestPreferences: KeyboardPreferences = KeyboardPreferences()

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + dispatcherProvider.main)
        inputConnectionHandler = AndroidInputConnectionHandler(
            inputConnectionProvider = { currentInputConnection },
            isRawKeyModeProvider = {
                eventProcessor.state.value.editorContext.fieldType == EditorFieldType.RAW_KEY_INPUT
            },
            logger = logger,
        )
        eventProcessor = KeyboardEventProcessor(
            inputConnectionHandler = inputConnectionHandler,
            timeProvider = timeProvider,
        )

        serviceScope.launch {
            observeKeyboardPreferences().collectLatest { prefs ->
                latestPreferences = prefs
                val config = KeyboardConfiguration(
                    heightPreset = prefs.heightPreset,
                    defaultLayout = prefs.defaultLayout,
                    soundEnabled = prefs.soundEnabled,
                    hapticEnabled = prefs.hapticEnabled,
                )
                eventProcessor.updateConfiguration(config)
                keyboardView?.applyTheme(prefs.themeMode)
                keyboardView?.updateConfiguration(config)
            }
        }

        serviceScope.launch {
            eventProcessor.state.collectLatest { state ->
                keyboardView?.renderState(state)
            }
        }

        logger.debug(TAG, "IME service created")
    }

    override fun onCreateInputView(): View {
        val view = CallistoKeyboardView(this).apply {
            setCallbacks(
                onKeyAction = { action -> eventProcessor.onKeyPress(action) },
                onKeyLongPress = { key -> eventProcessor.onKeyLongPress(key) },
                onKeyRepeat = { key -> eventProcessor.onKeyRepeat(key) },
            )
            applyTheme(latestPreferences.themeMode)
            renderState(eventProcessor.state.value)
        }
        keyboardView = view
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        val context = EditorInfoMapper.map(attribute)
        eventProcessor.onStartInput(editorContext = context, restarting = restarting)
        logger.debug(
            TAG,
            "onStartInput field=${context.fieldType} action=${context.imeAction} sensitive=${context.isSensitive} restarting=$restarting",
        )
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val context = EditorInfoMapper.map(info)
        eventProcessor.onStartInput(editorContext = context, restarting = restarting)
        keyboardView?.applyTheme(latestPreferences.themeMode)
        keyboardView?.renderState(eventProcessor.state.value)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboardView?.cancelActiveTouches()
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd,
        )
        // Phase 1 keeps zero text extraction/learning; selection indices are observed only for
        // safe session lifecycle compliance.
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboardView?.cancelActiveTouches()
        keyboardView?.requestLayout()
    }

    override fun onDestroy() {
        keyboardView?.cancelActiveTouches()
        keyboardView = null
        if (::serviceScope.isInitialized) {
            serviceScope.cancel()
        }
        logger.debug(TAG, "IME service destroyed")
        super.onDestroy()
    }
}
