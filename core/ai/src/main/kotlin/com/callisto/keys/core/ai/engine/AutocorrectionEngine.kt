package com.callisto.keys.core.ai.engine

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.context.TypingContext
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.AutocorrectDecision
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Context-aware autocorrection engine combining weighted Damerau-Levenshtein distance,
 * repeated-character collapsing, contraction repair, and personal dictionary protection.
 */
@Singleton
class AutocorrectionEngine @Inject constructor(
    private val englishDictionary: EnglishSeedDictionary,
    private val sinhalaDictionary: SinhalaDictionaryRepository,
    private val personalDictionary: PersonalDictionaryRepository,
    private val normalizationService: SinhalaNormalizationService,
    private val contextBuilder: ContextBuilder,
    private val privacyManager: AIPrivacyManager,
) {
    private val safeShortcuts = mapOf(
        "i" to "I",
        "im" to "I'm",
        "ive" to "I've",
        "ill" to "I'll",
        "dont" to "don't",
        "doesnt" to "doesn't",
        "didnt" to "didn't",
        "cant" to "can't",
        "wont" to "won't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "teh" to "the",
        "recieve" to "receive",
        "seperate" to "separate",
        "definately" to "definitely",
        "tommorow" to "tomorrow",
        "thnaks" to "thanks",
        "thnx" to "thanks",
    )

    private val qwertyCoords: Map<Char, Pair<Float, Float>> = buildMap {
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEachIndexed { rowIdx, row ->
            val offset = if (rowIdx == 1) 0.4f else if (rowIdx == 2) 0.9f else 0f
            row.forEachIndexed { colIdx, ch ->
                put(ch, (colIdx + offset) to rowIdx.toFloat())
            }
        }
    }

    fun suggestCorrections(
        word: String,
        context: TypingContext,
        level: AutocorrectionLevel,
        policy: AIPrivacyPolicy,
        limit: Int = 2,
    ): List<AISuggestion> {
        if (level == AutocorrectionLevel.OFF || !privacyManager.canAutoCorrect(policy)) {
            return emptyList()
        }
        val clean = word.trim()
        if (clean.isEmpty() || shouldPreserveToken(clean, context)) {
            return emptyList()
        }

        if (contextBuilder.containsSinhalaUnicode(clean)) {
            return suggestSinhalaUnicodeCorrections(clean, limit)
        }
        if (context.languageMode == LanguageMode.SINHALA_PHONETIC) {
            return emptyList()
        }

        // In Sinhala Phonetic mode, only correct obvious Latin words when they look genuinely mistyped English.
        val lower = clean.lowercase()
        val results = mutableListOf<AISuggestion>()

        safeShortcuts[lower]?.let { replacement ->
            val finalReplacement = matchOuterCase(replacement, clean)
            if (finalReplacement != clean) {
                results.add(
                    AISuggestion(
                        text = finalReplacement,
                        originalInput = clean,
                        language = "en",
                        suggestionType = SuggestionType.AUTOCORRECTION,
                        confidenceScore = 0.98f,
                        source = SuggestionSource.LOCAL_AUTOCORRECT,
                        replacementRange = ReplacementRange(beforeCursorChars = clean.length),
                        explanation = "Common typing fix",
                    ),
                )
            }
        }

        // Collapse runs of 3+ repeated consecutive characters (preserving existing doubles like "ll" in "hello")
        val collapsedEntry = listOf(1, 2)
            .asSequence()
            .map { targetRunLen -> collapseLongRuns(lower, targetRunLen) }
            .filter { it != lower }
            .mapNotNull { englishDictionary.lookupExact(it) }
            .firstOrNull()
        if (collapsedEntry != null) {
            val adjusted = matchOuterCase(collapsedEntry.word, clean)
            results.add(
                AISuggestion(
                    text = adjusted,
                    originalInput = clean,
                    language = "en",
                    suggestionType = SuggestionType.AUTOCORRECTION,
                    confidenceScore = 0.96f,
                    source = SuggestionSource.LOCAL_AUTOCORRECT,
                    replacementRange = ReplacementRange(beforeCursorChars = clean.length),
                    explanation = "Collapsed repeated letters",
                ),
            )
        }

        if (clean.length >= 3 && clean.all { it.isLetter() || it == '\'' }) {
            val candidates = englishDictionary.candidatesAroundLength(lower.length, maxDelta = 1)
            val scored = candidates.asSequence()
                .mapNotNull { entry ->
                    val targetLower = entry.word.lowercase()
                    if (abs(targetLower.length - lower.length) > 1) return@mapNotNull null
                    val dist = weightedDamerauLevenshtein(lower, targetLower)
                    if (dist <= 1.35f) {
                        val conf = (0.94f - dist * 0.22f + (entry.frequency / 5000f)).coerceIn(0.45f, 0.96f)
                        entry to conf
                    } else {
                        null
                    }
                }
                .sortedByDescending { it.second }
                .take(limit)

            scored.forEach { (entry, conf) ->
                val adjusted = matchOuterCase(entry.word, clean)
                if (adjusted != clean) {
                    results.add(
                        AISuggestion(
                            text = adjusted,
                            originalInput = clean,
                            language = "en",
                            suggestionType = SuggestionType.AUTOCORRECTION,
                            confidenceScore = conf,
                            source = SuggestionSource.LOCAL_AUTOCORRECT,
                            replacementRange = ReplacementRange(beforeCursorChars = clean.length),
                        ),
                    )
                }
            }
        }

        return results.distinctBy { it.text.lowercase() }.take(limit)
    }

    fun evaluateBoundaryAutocorrect(
        word: String,
        context: TypingContext,
        level: AutocorrectionLevel,
        policy: AIPrivacyPolicy,
    ): AutocorrectDecision {
        if (level != AutocorrectionLevel.BALANCED || !privacyManager.canAutoCorrect(policy)) {
            return AutocorrectDecision(shouldAutoApply = false, originalWord = word)
        }
        val clean = word.trim()
        if (clean.isEmpty() || shouldPreserveToken(clean, context)) {
            return AutocorrectDecision(shouldAutoApply = false, originalWord = clean)
        }
        // Never auto-rewrite Latin tokens while in Sinhala Phonetic mode because Singlish words aren't in English dict.
        if (context.languageMode == LanguageMode.SINHALA_PHONETIC && !contextBuilder.containsSinhalaUnicode(clean)) {
            return AutocorrectDecision(shouldAutoApply = false, originalWord = clean)
        }

        val candidates = suggestCorrections(clean, context, level, policy, limit = 2)
        val top = candidates.firstOrNull()
        if (top == null) {
            return AutocorrectDecision(shouldAutoApply = false, originalWord = clean)
        }
        val second = candidates.getOrNull(1)
        val unambiguous = top.confidenceScore >= 0.84f &&
            (second == null || top.confidenceScore - second.confidenceScore >= 0.08f)

        return if (unambiguous) {
            AutocorrectDecision(
                shouldAutoApply = true,
                replacement = top,
                originalWord = clean,
            )
        } else {
            AutocorrectDecision(shouldAutoApply = false, originalWord = clean)
        }
    }

    private fun suggestSinhalaUnicodeCorrections(word: String, limit: Int): List<AISuggestion> {
        val normalized = normalizationService.normalize(word)
        val prefixMatches = sinhalaDictionary.lookupSinhalaPrefix(normalized, limit * 2)
        if (prefixMatches.any { normalizationService.normalize(it.sinhalaWord) == normalized }) {
            return emptyList()
        }
        if (normalized.length < 3) return emptyList()
        val shorterPrefix = normalized.dropLast(1)
        return sinhalaDictionary.lookupSinhalaPrefix(shorterPrefix, 10)
            .asSequence()
            .filter { entry ->
                val target = normalizationService.normalize(entry.sinhalaWord)
                entry.frequency >= 70 && weightedDamerauLevenshtein(normalized, target) <= 1.2f
            }
            .take(limit)
            .map { entry ->
                AISuggestion(
                    text = normalizationService.normalize(entry.sinhalaWord),
                    originalInput = word,
                    language = "si",
                    suggestionType = SuggestionType.AUTOCORRECTION,
                    confidenceScore = 0.78f,
                    source = SuggestionSource.LOCAL_SINHALA_DICTIONARY,
                    replacementRange = ReplacementRange(beforeCursorChars = word.length),
                )
            }
            .toList()
    }

    private fun shouldPreserveToken(word: String, context: TypingContext): Boolean {
        if (personalDictionary.containsWord(word)) return true
        if (word.any { it.isDigit() } || word.contains("@") || word.contains("/") || word.contains(".")) {
            return true
        }
        // Protect exact known English words (except lowercase standalone 'i' / missing apostrophes if desired).
        val lower = word.lowercase()
        if (lower != "i" && englishDictionary.contains(lower)) return true
        // Preserve mid-sentence capitalized proper nouns / acronyms (e.g. "Kehan", "API").
        if (!context.isSentenceStart && word.firstOrNull()?.isUpperCase() == true) return true
        if (word.length >= 2 && word.all { it.isUpperCase() }) return true
        // Protect Sinhala phonetic words known in dictionary across modes.
        if (sinhalaDictionary.lookupExactPhonetic(lower).isNotEmpty()) {
            return true
        }
        return false
    }

    private fun collapseLongRuns(input: String, replacementForTriplePlus: Int): String {
        if (input.length < 3) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            var j = i + 1
            while (j < input.length && input[j] == ch) j++
            val runLen = j - i
            val keepLen = if (runLen >= 3) replacementForTriplePlus else runLen
            repeat(keepLen) { sb.append(ch) }
            i = j
        }
        return sb.toString()
    }

    private fun matchOuterCase(target: String, original: String): String {
        if (original.length > 1 && original.all { it.isUpperCase() }) {
            return target.uppercase()
        }
        if (original.firstOrNull()?.isUpperCase() == true && target.firstOrNull()?.isLowerCase() == true) {
            return target.replaceFirstChar { it.uppercaseChar() }
        }
        return target
    }

    private fun weightedDamerauLevenshtein(a: String, b: String): Float {
        val m = a.length
        val n = b.length
        val dp = Array(m + 1) { FloatArray(n + 1) }
        for (i in 0..m) dp[i][0] = i.toFloat()
        for (j in 0..n) dp[0][j] = j.toFloat()

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = substitutionCost(a[i - 1], b[j - 1])
                var best = minOf(
                    dp[i - 1][j] + 1.0f,
                    dp[i][j - 1] + 1.0f,
                    dp[i - 1][j - 1] + cost,
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, dp[i - 2][j - 2] + 0.65f)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

    private fun substitutionCost(c1: Char, c2: Char): Float {
        if (c1 == c2) return 0f
        val p1 = qwertyCoords[c1]
        val p2 = qwertyCoords[c2]
        if (p1 != null && p2 != null) {
            val dx = p1.first - p2.first
            val dy = p1.second - p2.second
            val distSq = dx * dx + dy * dy
            if (distSq <= 1.8f) return 0.55f
        }
        return 1.0f
    }
}
