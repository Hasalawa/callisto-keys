package com.callisto.keys.core.voice

import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.voice.engine.VoiceTextProcessor
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceTextProcessorTest {

    private val processor = VoiceTextProcessor(SinhalaNormalizationService())

    @Test
    fun `preserves Sinhala Unicode sequences and mixed script without translation`() {
        val sinhala = processor.processTranscript(
            rawText = "  මම   ගෙදර   යනවා  ",
            autoCapitalization = true,
            autoPunctuation = true,
            isSentenceStart = true,
            isSinhalaContext = true,
        )
        assertEquals("මම ගෙදර යනවා", sinhala)

        val mixed = processor.processTranscript(
            rawText = "මම   today  office   යනවා",
            autoCapitalization = true,
            autoPunctuation = true,
            isSentenceStart = true,
            isSinhalaContext = false,
        )
        assertEquals("මම today office යනවා", mixed)

        val mixedEnglishStart = processor.processTranscript(
            rawText = "please මට message එකක් එවන්න",
            autoCapitalization = true,
            autoPunctuation = true,
            isSentenceStart = true,
            isSinhalaContext = false,
        )
        assertEquals("Please මට message එකක් එවන්න", mixedEnglishStart)
    }

    @Test
    fun `formats English transcripts capitalization punctuation and insertion spacing`() {
        assertEquals(
            "",
            processor.processTranscript("   \n\t  ", autoCapitalization = true, autoPunctuation = true),
        )
        assertEquals(
            "Hello, how are you?",
            processor.processTranscript(
                rawText = "hello comma how are you question mark",
                autoCapitalization = true,
                autoPunctuation = true,
                isSentenceStart = true,
            ),
        )
        assertEquals(
            " Line one\nLine two",
            processor.formatForInsertion(
                rawText = "line one\nline two",
                textBeforeCursor = "Prev.",
                hasSelection = false,
                autoCapitalization = true,
                autoPunctuation = true,
            ),
        )
        // Does not prepend extra space when cursor follows space or when text replaces selection
        assertEquals(
            "world",
            processor.formatForInsertion(
                rawText = "world",
                textBeforeCursor = "Hello ",
                hasSelection = false,
                autoCapitalization = true,
                autoPunctuation = true,
            ),
        )
        assertEquals(
            "Replaced text",
            processor.formatForInsertion(
                rawText = "replaced text",
                textBeforeCursor = "Hello",
                hasSelection = true,
                autoCapitalization = true,
                autoPunctuation = true,
            ),
        )
    }
}
