package com.callisto.keys.keyboard.engine.event

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.state.KeyboardLanguageServices
import com.callisto.keys.keyboard.engine.state.KeyboardState
import com.callisto.keys.keyboard.engine.state.KeyboardStateReducer
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central keyboard event processor orchestrating [KeyboardStateReducer] and [KeyActionDispatcher].
 */
class KeyEventProcessor @Inject constructor(
    private val dispatcher: KeyActionDispatcher,
    private val timeProvider: TimeProvider,
    private val layoutEngine: KeyboardLayoutEngine = KeyboardLayoutEngine,
    private val languageServices: KeyboardLanguageServices = KeyboardLanguageServices.Default,
) {
    private val _state = MutableStateFlow(KeyboardState())
    val state: StateFlow<KeyboardState> = _state.asStateFlow()

    fun process(event: KeyboardEvent) {
        val current = _state.value
        val result = KeyboardStateReducer.reduce(
            state = current,
            event = event,
            nowMillis = timeProvider.elapsedRealtimeMillis(),
            layoutEngine = layoutEngine,
            languageServices = languageServices,
        )
        if (result.state !== current) {
            _state.value = result.state
        }
        if (result.actions.isNotEmpty()) {
            dispatcher.dispatch(
                actions = result.actions,
                editorConfiguration = result.state.editorConfiguration,
                cursorState = result.state.cursorState,
            )
        }
    }
}
