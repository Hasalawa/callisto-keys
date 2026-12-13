package com.callisto.keys.core.voice.engine

import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Formats speech-to-text transcripts for insertion without altering spoken meaning
 * or corrupting Sinhala / mixed-script Unicode sequences.
 */
@Singleton
class VoiceTextProcessor @Inject constructor(
    private val normalizationService: SinhalaNormalizationService,
) {

    fun processTranscript(
        rawText: String,
        autoCapitalization: Boolean,
        autoPunctuation: Boolean,
        isSentenceStart: Boolean = true,
        isSinhalaContext: Boolean = false,
    ): String {
        if (rawText.isBlank()) return ""

        val nfc = normalizationService.normalize(rawText)
        val hasSinhala = isSinhalaContext || normalizationService.containsSinhala(nfc)

        val cleanedLines = nfc
            .replace("\r\n", "\n")
            .split('\n')
            .map { line ->
                line.trim()
                    .replace(MULTI_SPACE_REGEX, " ")
            }
        var processed = cleanedLines.joinToString("\n").trim()
        if (processed.isEmpty()) return ""

        if (autoPunctuation && !hasSinhala) {
            processed = applyBasicEnglishPunctuationCleanup(processed)
        }

        if (autoCapitalization && isSentenceStart) {
            processed = capitalizeSentenceStartLatin(processed)
        }

        return normalizationService.normalize(processed)
    }

    fun formatForInsertion(
        rawText: String,
        textBeforeCursor: CharSequence?,
        hasSelection: Boolean,
        autoCapitalization: Boolean,
        autoPunctuation: Boolean,
        isSinhalaContext: Boolean = false,
    ): String {
        val before = textBeforeCursor?.toString().orEmpty()
        val sentenceStart = hasSelection || isAtSentenceBoundary(before)
        val formatted = processTranscript(
            rawText = rawText,
            autoCapitalization = autoCapitalization,
            autoPunctuation = autoPunctuation,
            isSentenceStart = sentenceStart,
            isSinhalaContext = isSinhalaContext,
        )
        if (formatted.isEmpty()) return ""
        if (hasSelection || before.isEmpty()) return formatted

        val lastChar = before.last()
        val needsLeadingSpace = !lastChar.isWhitespace() &&
            lastChar !in NO_SPACE_AFTER_CHARS &&
            formatted.first() !in PUNCTUATION_NO_LEADING_SPACE

        return if (needsLeadingSpace) " $formatted" else formatted
    }

    private fun isAtSentenceBoundary(before: String): Boolean {
        val trimmed = before.trimEnd { it == ' ' || it == '\t' }
        if (trimmed.isEmpty()) return true
        val last = trimmed.last()
        return last == '.' || last == '!' || last == '?' || last == '\n'
    }

    private fun applyBasicEnglishPunctuationCleanup(text: String): String {
        var result = text
        result = result.replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
        result = result.replace(SPOKEN_NEW_LINE_REGEX, "\n")
        result = result.replace(SPOKEN_QUESTION_REGEX, "?")
        result = result.replace(SPOKEN_EXCLAMATION_REGEX, "!")
        result = result.replace(SPOKEN_PERIOD_REGEX, ".")
        result = result.replace(SPOKEN_COMMA_REGEX, ",")
        result = result.replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
        return result.trim()
    }

    private fun capitalizeSentenceStartLatin(text: String): String {
        val sb = StringBuilder(text.length)
        var capitalizeNext = true
        for (ch in text) {
            if (capitalizeNext && !ch.isWhitespace()) {
                sb.append(if (ch in 'a'..'z') ch.uppercaseChar() else ch)
                capitalizeNext = false
            } else {
                sb.append(ch)
                if (ch == '\n' || ch == '.' || ch == '!' || ch == '?') {
                    capitalizeNext = true
                }
            }
        }
        return sb.toString()
    }

    private companion object {
        val MULTI_SPACE_REGEX = Regex("[ \\t]+")
        val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([,.!?;:])")
        val SPOKEN_NEW_LINE_REGEX = Regex("\\bnew line\\b", RegexOption.IGNORE_CASE)
        val SPOKEN_QUESTION_REGEX = Regex("\\s+question mark$", RegexOption.IGNORE_CASE)
        val SPOKEN_EXCLAMATION_REGEX = Regex("\\s+exclamation mark$", RegexOption.IGNORE_CASE)
        val SPOKEN_PERIOD_REGEX = Regex("\\s+period$", RegexOption.IGNORE_CASE)
        val SPOKEN_COMMA_REGEX = Regex("\\s+comma\\b", RegexOption.IGNORE_CASE)

        val NO_SPACE_AFTER_CHARS = setOf('(', '[', '{', '"', '\'', '“', '‘', '/', '-')
        val PUNCTUATION_NO_LEADING_SPACE = setOf(',', '.', '!', '?', ';', ':', ')', ']', '}')
    }
}
