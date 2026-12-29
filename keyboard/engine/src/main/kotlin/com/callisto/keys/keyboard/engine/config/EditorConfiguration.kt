package com.callisto.keys.keyboard.engine.config

import com.callisto.keys.core.common.security.SensitiveFieldDetector
import com.callisto.keys.keyboard.engine.state.ShiftState

/**
 * Normalized editor action extracted from Android EditorInfo.imeOptions.
 */
enum class ImeActionType {
    NONE,
    GO,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    PREVIOUS,
    NEWLINE,
}

/**
 * Normalized target field classification extracted from Android EditorInfo.inputType.
 */
enum class EditorFieldType {
    TEXT,
    EMAIL,
    URI,
    NUMBER,
    PHONE,
    PASSWORD,
    VISIBLE_PASSWORD,
    MULTILINE_TEXT,
    RAW_KEY_INPUT,
}

/**
 * Auto-capitalization mode requested by the target editor.
 */
enum class AutoCapMode {
    NONE,
    SENTENCES,
    WORDS,
    CHARACTERS,
}

/**
 * Immutable editor session metadata derived from Android EditorInfo.
 */
data class EditorConfiguration(
    val fieldType: EditorFieldType = EditorFieldType.TEXT,
    val imeAction: ImeActionType = ImeActionType.NEWLINE,
    val autoCapMode: AutoCapMode = AutoCapMode.NONE,
    val isSensitive: Boolean = false,
    val isPaymentField: Boolean = false,
    val noPersonalizedLearning: Boolean = false,
    val noSuggestions: Boolean = false,
    val noMicrophone: Boolean = false,
    val isMultiLine: Boolean = false,
    val initialShiftState: ShiftState = ShiftState.OFF,
    val inputType: Int = AndroidInputTypeConstants.TYPE_CLASS_TEXT,
    val imeOptions: Int = AndroidInputTypeConstants.IME_ACTION_UNSPECIFIED,
    val supportedContentMimeTypes: Set<String> = emptySet(),
) {
    companion object {
        val Default = EditorConfiguration()
    }
}

/**
 * Standard Android InputType and EditorInfo bitmask constants mirrored here so `:keyboard:engine`
 * remains a pure Kotlin JVM module free of Android framework dependencies.
 */
object AndroidInputTypeConstants {
    const val TYPE_MASK_CLASS = 0x0000000F
    const val TYPE_MASK_VARIATION = 0x00000FF0
    const val TYPE_MASK_FLAGS = 0x00FFF000

    const val TYPE_NULL = 0x00000000
    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002
    const val TYPE_CLASS_PHONE = 0x00000003
    const val TYPE_CLASS_DATETIME = 0x00000004

    const val TYPE_TEXT_VARIATION_URI = 0x00000010
    const val TYPE_TEXT_VARIATION_EMAIL_ADDRESS = 0x00000020
    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS = 0x000000D0
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000E0

    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    const val TYPE_TEXT_FLAG_CAP_CHARACTERS = 0x00001000
    const val TYPE_TEXT_FLAG_CAP_WORDS = 0x00002000
    const val TYPE_TEXT_FLAG_CAP_SENTENCES = 0x00004000
    const val TYPE_TEXT_FLAG_MULTI_LINE = 0x00020000
    const val TYPE_TEXT_FLAG_IME_MULTI_LINE = 0x00040000
    const val TYPE_TEXT_FLAG_NO_SUGGESTIONS = 0x00080000

    const val IME_MASK_ACTION = 0x000000FF
    const val IME_ACTION_UNSPECIFIED = 0x00000000
    const val IME_ACTION_NONE = 0x00000001
    const val IME_ACTION_GO = 0x00000002
    const val IME_ACTION_SEARCH = 0x00000003
    const val IME_ACTION_SEND = 0x00000004
    const val IME_ACTION_NEXT = 0x00000005
    const val IME_ACTION_DONE = 0x00000006
    const val IME_ACTION_PREVIOUS = 0x00000007
    const val IME_FLAG_NO_ENTER_ACTION = 0x40000000
    const val IME_FLAG_NO_PERSONALIZED_LEARNING = 0x01000000
}

/**
 * Classifies Android EditorInfo `inputType` and `imeOptions` into a normalized [EditorConfiguration].
 */
object InputTypeClassifier {

    fun classify(
        inputType: Int,
        imeOptions: Int,
        supportedContentMimeTypes: Set<String> = emptySet(),
        hintText: String? = null,
        labelText: String? = null,
        privateImeOptions: String? = null,
    ): EditorConfiguration {
        if (inputType == AndroidInputTypeConstants.TYPE_NULL) {
            return EditorConfiguration(
                fieldType = EditorFieldType.RAW_KEY_INPUT,
                imeAction = InputActionMapper.mapImeAction(imeOptions, isMultiLine = false),
                autoCapMode = AutoCapMode.NONE,
                isSensitive = false,
                isMultiLine = false,
                initialShiftState = ShiftState.OFF,
                inputType = inputType,
                imeOptions = imeOptions,
                supportedContentMimeTypes = supportedContentMimeTypes,
            )
        }

        val inputClass = inputType and AndroidInputTypeConstants.TYPE_MASK_CLASS
        val variation = inputType and AndroidInputTypeConstants.TYPE_MASK_VARIATION
        val flags = inputType and AndroidInputTypeConstants.TYPE_MASK_FLAGS

        val isMultiLine = inputClass == AndroidInputTypeConstants.TYPE_CLASS_TEXT &&
            (flags and (AndroidInputTypeConstants.TYPE_TEXT_FLAG_MULTI_LINE or AndroidInputTypeConstants.TYPE_TEXT_FLAG_IME_MULTI_LINE)) != 0

        val fieldType = when (inputClass) {
            AndroidInputTypeConstants.TYPE_CLASS_NUMBER,
            AndroidInputTypeConstants.TYPE_CLASS_DATETIME,
            -> EditorFieldType.NUMBER

            AndroidInputTypeConstants.TYPE_CLASS_PHONE -> EditorFieldType.PHONE

            AndroidInputTypeConstants.TYPE_CLASS_TEXT -> when (variation) {
                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_PASSWORD,
                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                -> EditorFieldType.PASSWORD

                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ->
                    EditorFieldType.VISIBLE_PASSWORD

                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                -> EditorFieldType.EMAIL

                AndroidInputTypeConstants.TYPE_TEXT_VARIATION_URI -> EditorFieldType.URI
                else -> if (isMultiLine) EditorFieldType.MULTILINE_TEXT else EditorFieldType.TEXT
            }

            else -> EditorFieldType.TEXT
        }

        val isNumericPassword = inputClass == AndroidInputTypeConstants.TYPE_CLASS_NUMBER &&
            variation == AndroidInputTypeConstants.TYPE_NUMBER_VARIATION_PASSWORD

        val isPasswordVariation = fieldType == EditorFieldType.PASSWORD ||
            fieldType == EditorFieldType.VISIBLE_PASSWORD

        val flagNoPersonalizedLearning =
            (imeOptions and AndroidInputTypeConstants.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val assessment = SensitiveFieldDetector.evaluate(
            isPasswordVariation = isPasswordVariation,
            isNumericPassword = isNumericPassword,
            noPersonalizedLearning = flagNoPersonalizedLearning,
            hintText = hintText,
            labelText = labelText,
            privateImeOptions = privateImeOptions,
        )

        val isSensitive = assessment.isSensitive
        val noPersonalizedLearning = assessment.isNoPersonalizedLearning

        val noSuggestions = isSensitive ||
            (inputClass == AndroidInputTypeConstants.TYPE_CLASS_TEXT &&
                (flags and AndroidInputTypeConstants.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0)

        val autoCapMode = when {
            isSensitive -> AutoCapMode.NONE
            inputClass != AndroidInputTypeConstants.TYPE_CLASS_TEXT -> AutoCapMode.NONE
            fieldType == EditorFieldType.EMAIL || fieldType == EditorFieldType.URI -> AutoCapMode.NONE
            (flags and AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0 -> AutoCapMode.CHARACTERS
            (flags and AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_WORDS) != 0 -> AutoCapMode.WORDS
            (flags and AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0 -> AutoCapMode.SENTENCES
            else -> AutoCapMode.NONE
        }

        val initialShiftState = when (autoCapMode) {
            AutoCapMode.CHARACTERS -> ShiftState.CAPS_LOCK
            AutoCapMode.WORDS,
            AutoCapMode.SENTENCES,
            -> ShiftState.ONESHOT
            AutoCapMode.NONE -> ShiftState.OFF
        }

        val imeAction = InputActionMapper.mapImeAction(imeOptions = imeOptions, isMultiLine = isMultiLine)

        return EditorConfiguration(
            fieldType = fieldType,
            imeAction = imeAction,
            autoCapMode = autoCapMode,
            isSensitive = isSensitive,
            isPaymentField = assessment.isPaymentField,
            noPersonalizedLearning = noPersonalizedLearning,
            noSuggestions = noSuggestions,
            noMicrophone = assessment.isNoMicrophone,
            isMultiLine = isMultiLine,
            initialShiftState = initialShiftState,
            inputType = inputType,
            imeOptions = imeOptions,
            supportedContentMimeTypes = supportedContentMimeTypes,
        )
    }
}

/**
 * Maps Android EditorInfo `imeOptions` into [ImeActionType] without forcing unwanted form submissions
 * on multi-line editors.
 */
object InputActionMapper {

    fun mapImeAction(imeOptions: Int, isMultiLine: Boolean): ImeActionType {
        val noEnterAction = (imeOptions and AndroidInputTypeConstants.IME_FLAG_NO_ENTER_ACTION) != 0
        if (isMultiLine && noEnterAction) {
            return ImeActionType.NEWLINE
        }

        return when (imeOptions and AndroidInputTypeConstants.IME_MASK_ACTION) {
            AndroidInputTypeConstants.IME_ACTION_GO -> ImeActionType.GO
            AndroidInputTypeConstants.IME_ACTION_SEARCH -> ImeActionType.SEARCH
            AndroidInputTypeConstants.IME_ACTION_SEND -> ImeActionType.SEND
            AndroidInputTypeConstants.IME_ACTION_NEXT -> ImeActionType.NEXT
            AndroidInputTypeConstants.IME_ACTION_DONE -> ImeActionType.DONE
            AndroidInputTypeConstants.IME_ACTION_PREVIOUS -> ImeActionType.PREVIOUS
            AndroidInputTypeConstants.IME_ACTION_NONE ->
                if (isMultiLine) ImeActionType.NEWLINE else ImeActionType.NONE
            AndroidInputTypeConstants.IME_ACTION_UNSPECIFIED -> ImeActionType.NEWLINE
            else -> ImeActionType.NEWLINE
        }
    }
}
