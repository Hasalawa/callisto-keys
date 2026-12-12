package com.callisto.keys.core.ai.engine

import com.callisto.keys.core.ai.context.DetectedContextLanguage
import com.callisto.keys.core.ai.context.TypingContext
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline trigram/bigram next-word predictor supporting English, Sinhala Unicode,
 * and natural mixed Sinhala-English phrases without network latency.
 */
@Singleton
class NextWordPredictor @Inject constructor(
    private val privacyManager: AIPrivacyManager,
) {
    private val englishTrigrams: Map<String, List<String>> = mapOf(
        "how are" to listOf("you", "we", "they"),
        "i am" to listOf("going", "here", "ready"),
        "what are" to listOf("you", "they", "we"),
        "where are" to listOf("you", "we", "they"),
        "thank you" to listOf("very", "so", "for"),
        "see you" to listOf("soon", "tomorrow", "later"),
        "let me" to listOf("know", "check", "see"),
        "on my" to listOf("way", "phone", "laptop"),
        "i will" to listOf("be", "send", "check"),
        "i have" to listOf("a", "to", "already"),
        "do you" to listOf("want", "have", "know"),
        "can you" to listOf("please", "send", "help"),
        "please let" to listOf("me", "us", "them"),
        "good morning" to listOf("everyone", "team", "all"),
        "talk to" to listOf("you", "me", "them"),
    )

    private val englishBigrams: Map<String, List<String>> = mapOf(
        "how" to listOf("are", "is", "much"),
        "good" to listOf("morning", "night", "luck"),
        "thank" to listOf("you", "god", "everyone"),
        "thanks" to listOf("for", "a", "so"),
        "see" to listOf("you", "the", "it"),
        "hello" to listOf("everyone", "there", "friend"),
        "please" to listOf("check", "send", "let"),
        "i" to listOf("am", "will", "have"),
        "you" to listOf("can", "are", "have"),
        "we" to listOf("are", "can", "will"),
        "meeting" to listOf("today", "tomorrow", "at"),
        "office" to listOf("today", "now", "tomorrow"),
        "call" to listOf("me", "you", "later"),
        "send" to listOf("me", "the", "it"),
    )

    private val sinhalaBigrams: Map<String, List<String>> = mapOf(
        "මම" to listOf("ගෙදර", "යනවා", "හොඳින්"),
        "අපි" to listOf("යමු", "හමුවෙමු", "කතා"),
        "ඔයාට" to listOf("කොහොමද", "සුබ", "පුළුවන්ද"),
        "කොහොමද" to listOf("ඔයාට", "ඉතින්", "වැඩ"),
        "සුබ" to listOf("උදෑසනක්", "රාත්‍රියක්", "දවසක්"),
        "ගෙදර" to listOf("යනවා", "ඉන්නවා", "එනවා"),
        "බොහොම" to listOf("ස්තූතියි", "හොඳයි"),
        "අද" to listOf("මම", "අපි", "වැඩ"),
    )

    private val mixedTrigrams: Map<String, List<String>> = mapOf(
        "mama office" to listOf("yanawa", "යනවා", "today"),
        "ada meeting" to listOf("ekak", "එකක්", "thiyenawa"),
        "meeting ekak" to listOf("thiyenawa", "තියෙනවා", "today"),
        "ithin api" to listOf("yamu", "යමු", "katha"),
        "oya today" to listOf("free", "busy", "enawada"),
        "today free" to listOf("da", "ද", "neda"),
        "mama today" to listOf("office", "gedara", "busy"),
    )

    private val mixedBigrams: Map<String, List<String>> = mapOf(
        "mama" to listOf("office", "gedara", "yanawa"),
        "ada" to listOf("meeting", "office", "free"),
        "ithin" to listOf("api", "kohomada", "mama"),
        "oya" to listOf("today", "free", "kohomada"),
        "api" to listOf("yamu", "today", "meeting"),
        "office" to listOf("yanawa", "ekata", "today"),
        "meeting" to listOf("ekak", "eka", "today"),
        "ekak" to listOf("thiyenawa", "තියෙනවා"),
        "free" to listOf("da", "නේද", "time"),
    )

    fun predict(
        context: TypingContext,
        policy: AIPrivacyPolicy,
        nextWordEnabled: Boolean,
        limit: Int = 3,
    ): List<AISuggestion> {
        if (!nextWordEnabled || !privacyManager.canGenerateLocalSuggestions(policy)) {
            return emptyList()
        }
        val prev = context.previousWords
        if (prev.isEmpty()) return emptyList()

        val last = prev.last()
        val lastLower = last.lowercase()
        val twoWordKey = if (prev.size >= 2) {
            "${prev[prev.size - 2].lowercase()} $lastLower"
        } else {
            null
        }

        val candidates = mutableListOf<AISuggestion>()

        if (twoWordKey != null) {
            mixedTrigrams[twoWordKey]?.forEachIndexed { idx, word ->
                if (!word.equals(last, ignoreCase = true)) {
                    candidates.add(buildSuggestion(word, context.languageMode, 0.90f - idx * 0.04f))
                }
            }
            englishTrigrams[twoWordKey]?.forEachIndexed { idx, word ->
                if (!word.equals(last, ignoreCase = true)) {
                    candidates.add(buildSuggestion(word, LanguageMode.ENGLISH, 0.89f - idx * 0.04f))
                }
            }
        }

        val preferMixed = context.isMixedLanguage ||
            context.detectedContextLanguage == DetectedContextLanguage.MIXED ||
            context.languageMode == LanguageMode.SINHALA_PHONETIC

        if (preferMixed || mixedBigrams.containsKey(lastLower)) {
            mixedBigrams[lastLower]?.forEachIndexed { idx, word ->
                if (!word.equals(last, ignoreCase = true)) {
                    candidates.add(buildSuggestion(word, context.languageMode, 0.84f - idx * 0.04f))
                }
            }
        }

        sinhalaBigrams[last]?.forEachIndexed { idx, word ->
            if (word != last) {
                candidates.add(buildSuggestion(word, LanguageMode.SINHALA_DIRECT, 0.86f - idx * 0.04f))
            }
        }

        if (context.languageMode != LanguageMode.SINHALA_DIRECT) {
            englishBigrams[lastLower]?.forEachIndexed { idx, word ->
                if (!word.equals(last, ignoreCase = true)) {
                    candidates.add(buildSuggestion(word, LanguageMode.ENGLISH, 0.82f - idx * 0.04f))
                }
            }
        }

        return candidates.distinctBy { it.text.lowercase() }.take(limit)
    }

    private fun buildSuggestion(
        word: String,
        mode: LanguageMode,
        confidence: Float,
    ): AISuggestion {
        val lang = if (word.any { it.code in 0x0D80..0x0DFF }) "si" else mode.languageTag.substringBefore("-")
        return AISuggestion(
            text = word,
            originalInput = "",
            language = lang,
            suggestionType = SuggestionType.NEXT_WORD,
            confidenceScore = confidence,
            source = SuggestionSource.LOCAL_NGRAM_PREDICTOR,
            replacementRange = ReplacementRange(beforeCursorChars = 0, replacesComposing = false),
        )
    }
}
