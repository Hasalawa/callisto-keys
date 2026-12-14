package com.callisto.keys.core.ai.context

import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

enum class DetectedContextLanguage {
    ENGLISH,
    SINHALA_UNICODE,
    SINHALA_PHONETIC,
    MIXED,
}

/**
 * Minimal sliding-window typing context passed to suggestion and prediction engines.
 */
data class TypingContext(
    val textBeforeCursor: String = "",
    val currentWord: String = "",
    val previousWords: List<String> = emptyList(),
    val selectedText: String = "",
    val languageMode: LanguageMode = LanguageMode.ENGLISH,
    val detectedContextLanguage: DetectedContextLanguage = DetectedContextLanguage.ENGLISH,
    val isMixedLanguage: Boolean = false,
) {
    val isAtWordBoundary: Boolean
        get() = currentWord.isEmpty() && textBeforeCursor.lastOrNull()?.isWhitespace() == true

    val isSentenceStart: Boolean
        get() {
            val trimmed = textBeforeCursor.trimEnd()
            if (trimmed.isEmpty()) return true
            val last = trimmed.last()
            return last == '.' || last == '!' || last == '?'
        }
}

/**
 * Builds [TypingContext] over a bounded character window while preserving mixed Sinhala-English structure.
 */
@Singleton
class ContextBuilder @Inject constructor() {

    private val commonSinglishContextTokens = setOf(
        "mama", "api", "oya", "oyata", "kohomada", "kohomda", "amma", "thaththa", "gedara",
        "yanawa", "enawa", "ekak", "thiyenawa", "tiyenawa", "hari", "ithin", "ada", "heta",
        "neda", "mokada", "innawa", "hodai", "hondai", "kanna", "bonna", "karanna", "da",
        "meka", "dan", "na", "ne", "enne", "yanna", "enna", "balanna", "hadanna", "puluwan",
        "wada", "witharai", "nathnam", "ewagema", "krmuda", "karamuda", "krddi", "karaddi",
        "ekath", "passe", "kalin", "godak", "tikak", "machan", "hariyata", "mokakda",
        "koheda", "kawda", "danna", "dannawa", "ganna", "denna",
    )

    fun build(
        textBeforeCursor: String,
        currentWord: String,
        selectedText: String = "",
        languageMode: LanguageMode = LanguageMode.ENGLISH,
        maxContextChars: Int = 96,
    ): TypingContext {
        val window = if (textBeforeCursor.length > maxContextChars) {
            textBeforeCursor.takeLast(maxContextChars)
        } else {
            textBeforeCursor
        }
        val cleanCurrent = currentWord.trim()
        val bodyBeforeWord = if (
            cleanCurrent.isNotEmpty() &&
            window.endsWith(cleanCurrent)
        ) {
            window.dropLast(cleanCurrent.length)
        } else {
            window
        }

        val words = extractWords(bodyBeforeWord)
        val hasSinhalaUnicode = containsSinhalaUnicode(window) || containsSinhalaUnicode(cleanCurrent)
        val hasLatinLetters = (words + cleanCurrent).any { token ->
            token.any { it in 'A'..'Z' || it in 'a'..'z' }
        }
        val hasSinglishToken = (words + cleanCurrent).any {
            it.lowercase() in commonSinglishContextTokens
        }

        val isMixed = (hasSinhalaUnicode && hasLatinLetters) ||
            (languageMode == LanguageMode.SINHALA_PHONETIC && words.any { it.lowercase() !in commonSinglishContextTokens }) ||
            (hasSinglishToken && (words + cleanCurrent).any { token ->
                token.any { it in 'a'..'z' || it in 'A'..'Z' } && token.lowercase() !in commonSinglishContextTokens
            })

        val detected = when {
            isMixed -> DetectedContextLanguage.MIXED
            hasSinhalaUnicode -> DetectedContextLanguage.SINHALA_UNICODE
            languageMode == LanguageMode.SINHALA_PHONETIC || hasSinglishToken ->
                DetectedContextLanguage.SINHALA_PHONETIC
            else -> DetectedContextLanguage.ENGLISH
        }

        return TypingContext(
            textBeforeCursor = window,
            currentWord = cleanCurrent,
            previousWords = words.takeLast(4),
            selectedText = selectedText,
            languageMode = languageMode,
            detectedContextLanguage = detected,
            isMixedLanguage = isMixed,
        )
    }

    fun extractWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        val token = StringBuilder()
        for (ch in text) {
            if (isWordChar(ch)) {
                token.append(ch)
            } else if (token.isNotEmpty()) {
                result.add(token.toString())
                token.setLength(0)
            }
        }
        if (token.isNotEmpty()) {
            result.add(token.toString())
        }
        return result
    }

    fun containsSinhalaUnicode(text: String): Boolean =
        text.any { it.code in 0x0D80..0x0DFF }

    private fun isWordChar(ch: Char): Boolean {
        val code = ch.code
        return ch.isLetterOrDigit() ||
            ch == '\'' ||
            ch == '\u200D' ||
            ch == '\u200C' ||
            code in 0x0D80..0x0DFF
    }
}
