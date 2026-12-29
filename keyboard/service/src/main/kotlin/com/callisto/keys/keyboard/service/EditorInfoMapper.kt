package com.callisto.keys.keyboard.service

import android.view.inputmethod.EditorInfo
import androidx.core.view.inputmethod.EditorInfoCompat
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier

/**
 * Translates Android [EditorInfo] metadata into engine-level [EditorConfiguration].
 */
object EditorInfoMapper {
    fun map(attribute: EditorInfo?): EditorConfiguration {
        if (attribute == null) return EditorConfiguration.Default
        val mimeTypes = EditorInfoCompat.getContentMimeTypes(attribute)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        return InputTypeClassifier.classify(
            inputType = attribute.inputType,
            imeOptions = attribute.imeOptions,
            supportedContentMimeTypes = mimeTypes,
            hintText = attribute.hintText?.toString(),
            labelText = attribute.label?.toString(),
            privateImeOptions = attribute.privateImeOptions,
        )
    }
}
