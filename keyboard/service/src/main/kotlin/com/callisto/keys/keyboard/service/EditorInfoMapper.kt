package com.callisto.keys.keyboard.service

import android.view.inputmethod.EditorInfo
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier

/**
 * Translates Android [EditorInfo] metadata into engine-level [EditorConfiguration].
 */
object EditorInfoMapper {
    fun map(attribute: EditorInfo?): EditorConfiguration {
        if (attribute == null) return EditorConfiguration.Default
        return InputTypeClassifier.classify(
            inputType = attribute.inputType,
            imeOptions = attribute.imeOptions,
        )
    }
}
