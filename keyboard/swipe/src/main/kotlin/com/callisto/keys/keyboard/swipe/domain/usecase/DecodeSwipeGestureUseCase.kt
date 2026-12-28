package com.callisto.keys.keyboard.swipe.domain.usecase

import com.callisto.keys.keyboard.swipe.domain.decoder.SwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import javax.inject.Inject

/**
 * Use case invoking the offline [SwipeDecoder] off the main thread.
 */
class DecodeSwipeGestureUseCase @Inject constructor(
    private val swipeDecoder: SwipeDecoder,
) {
    operator fun invoke(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        textBeforeCursor: String = "",
        isSensitiveField: Boolean = false,
    ): GestureResult = swipeDecoder.decode(
        path = path,
        geometry = geometry,
        config = config,
        textBeforeCursor = textBeforeCursor,
        isSensitiveField = isSensitiveField,
    )
}
