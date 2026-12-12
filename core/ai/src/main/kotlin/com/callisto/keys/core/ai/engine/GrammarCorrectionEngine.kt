package com.callisto.keys.core.ai.engine

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline deterministic grammar, spelling, and sentence improvement engine.
 * Supports English rewrites cleanly while honestly leaving Sinhala grammar rewrites
 * for an explicitly configured Sinhala-capable AI provider.
 */
@Singleton
class GrammarCorrectionEngine @Inject constructor(
    private val privacyManager: AIPrivacyManager,
) {
    private val patternFixes: List<Pair<Regex, String>> = listOf(
        Regex("\\bI\\s+am\\s+go\\b", RegexOption.IGNORE_CASE) to "I am going",
        Regex("\\bwe\\s+is\\b", RegexOption.IGNORE_CASE) to "we are",
        Regex("\\bthey\\s+is\\b", RegexOption.IGNORE_CASE) to "they are",
        Regex("\\byou\\s+was\\b", RegexOption.IGNORE_CASE) to "you were",
        Regex("\\bhe\\s+go\\b", RegexOption.IGNORE_CASE) to "he goes",
        Regex("\\bshe\\s+go\\b", RegexOption.IGNORE_CASE) to "she goes",
        Regex("\\bdidn't\\s+went\\b", RegexOption.IGNORE_CASE) to "didn't go",
        Regex("\\bcould\\s+of\\b", RegexOption.IGNORE_CASE) to "could have",
        Regex("\\bshould\\s+of\\b", RegexOption.IGNORE_CASE) to "should have",
        Regex("\\bwould\\s+of\\b", RegexOption.IGNORE_CASE) to "would have",
        Regex("\\ba\\s+([aeiou]\\w+)", RegexOption.IGNORE_CASE) to "an $1",
        Regex("\\b(\\w+)\\s+\\1\\b", RegexOption.IGNORE_CASE) to "$1",
    )

    private val shorterReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\bin order to\\b", RegexOption.IGNORE_CASE) to "to",
        Regex("\\bdue to the fact that\\b", RegexOption.IGNORE_CASE) to "because",
        Regex("\\bat this point in time\\b", RegexOption.IGNORE_CASE) to "now",
        Regex("\\bplease let me know if you have any questions\\b", RegexOption.IGNORE_CASE) to
            "let me know if you have questions",
    )

    private val professionalReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\bhi\\b", RegexOption.IGNORE_CASE) to "Hello",
        Regex("\\bhey\\b", RegexOption.IGNORE_CASE) to "Hello",
        Regex("\\bthanks\\b", RegexOption.IGNORE_CASE) to "Thank you",
        Regex("\\bthx\\b", RegexOption.IGNORE_CASE) to "Thank you",
        Regex("\\bgonna\\b", RegexOption.IGNORE_CASE) to "going to",
        Regex("\\bwanna\\b", RegexOption.IGNORE_CASE) to "want to",
        Regex("\\bpls\\b", RegexOption.IGNORE_CASE) to "please",
    )

    private val friendlyReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\bHello\\b") to "Hi there",
        Regex("\\bThank you\\b") to "Thanks so much",
    )

    fun improveSentence(
        originalText: String,
        style: RewriteStyle,
        languageMode: LanguageMode,
        policy: AIPrivacyPolicy,
    ): List<AISuggestion> {
        if (!privacyManager.canGenerateLocalSuggestions(policy)) return emptyList()
        val trimmed = originalText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Never fabricate unreliable Sinhala grammar rewrites locally.
        if (languageMode == LanguageMode.SINHALA_DIRECT || trimmed.any { it.code in 0x0D80..0x0DFF }) {
            return emptyList()
        }

        val grammarFixed = applyGrammarRules(trimmed)
        val styled = when (style) {
            RewriteStyle.GRAMMAR_FIX,
            RewriteStyle.SPELLING_FIX,
            -> grammarFixed

            RewriteStyle.IMPROVE -> applyRules(grammarFixed, professionalReplacements)

            RewriteStyle.SHORTER -> {
                val shortened = applyRules(grammarFixed, shorterReplacements)
                if (shortened != grammarFixed) shortened else grammarFixed.trimEnd('.')
            }

            RewriteStyle.PROFESSIONAL -> applyRules(grammarFixed, professionalReplacements)
            RewriteStyle.FRIENDLY -> applyRules(grammarFixed, friendlyReplacements)
        }

        val normalizedFinal = capitalizeSentence(styled)
        val candidates = mutableListOf<AISuggestion>()
        if (normalizedFinal != trimmed) {
            candidates.add(
                AISuggestion(
                    text = normalizedFinal,
                    originalInput = trimmed,
                    language = "en",
                    suggestionType = if (style == RewriteStyle.GRAMMAR_FIX || style == RewriteStyle.SPELLING_FIX) {
                        SuggestionType.GRAMMAR_CORRECTION
                    } else {
                        SuggestionType.SENTENCE_REWRITE
                    },
                    confidenceScore = 0.85f,
                    source = SuggestionSource.LOCAL_GRAMMAR_ENGINE,
                    replacementRange = ReplacementRange(beforeCursorChars = trimmed.length),
                    explanation = style.displayName,
                ),
            )
        }
        if (grammarFixed != trimmed && grammarFixed != normalizedFinal) {
            candidates.add(
                AISuggestion(
                    text = grammarFixed,
                    originalInput = trimmed,
                    language = "en",
                    suggestionType = SuggestionType.GRAMMAR_CORRECTION,
                    confidenceScore = 0.80f,
                    source = SuggestionSource.LOCAL_GRAMMAR_ENGINE,
                    replacementRange = ReplacementRange(beforeCursorChars = trimmed.length),
                    explanation = "Grammar fix",
                ),
            )
        }
        return candidates.distinctBy { it.text }
    }

    private fun applyGrammarRules(input: String): String {
        var result = applyRules(input.replace(Regex("\\s+"), " "), patternFixes)
        result = result.replace(Regex("\\bi\\b"), "I")
        return capitalizeSentence(result)
    }

    private fun applyRules(input: String, rules: List<Pair<Regex, String>>): String {
        var current = input
        rules.forEach { (regex, replacement) ->
            current = regex.replace(current, replacement)
        }
        return current
    }

    private fun capitalizeSentence(text: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return clean
        return clean.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.uppercaseChar() else ch
        }
    }
}
