package com.callisto.keys.keyboard.service

import android.view.inputmethod.EditorInfo
import com.callisto.keys.keyboard.engine.EditorContext
import com.callisto.keys.keyboard.engine.InputTypeClassifier

/**
 * Translates Android [EditorInfo] metadata into engine-level [EditorContext].
 */
object EditorInfoMapper {
    fun map(attribute: EditorInfo?): EditorContext {
        if (attribute == null) return EditorContext.Default
        return InputTypeClassifier.classify(
            inputType = attribute.inputType,
            imeOptions = attribute.imeOptions,
        )
    }
}
