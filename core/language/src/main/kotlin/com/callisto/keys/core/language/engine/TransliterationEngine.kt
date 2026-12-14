package com.callisto.keys.core.language.engine

import com.callisto.keys.core.language.model.CandidateSource
import com.callisto.keys.core.language.model.TransliterationContext
import com.callisto.keys.core.language.model.TransliterationResult
import com.callisto.keys.core.language.model.TransliterationRule
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.core.language.rules.SinhalaTransliterationRules
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contract for converting Latin phonetic input into Sinhala Unicode text and ranked candidates.
 */
interface TransliterationEngine {
    fun transliterate(
        latinInput: String,
        context: TransliterationContext = TransliterationContext(),
    ): TransliterationResult
}

/**
 * Deterministic longest-valid-match Sinhala phonetic transliteration engine with optional
 * offline dictionary disambiguation.
 */
@Singleton
class RuleBasedSinhalaTransliterationEngine @Inject constructor(
    private val dictionaryRepository: SinhalaDictionaryRepository,
    private val normalizationService: SinhalaNormalizationService,
) : TransliterationEngine {

    private data class ConsonantToken(
        val prefix: String,
        val baseConsonant: String,
        val alternatives: List<String>,
        val endIndex: Int,
    )

    private data class VowelToken(
        val output: String,
        val alternatives: List<String>,
        val endIndex: Int,
    )

    override fun transliterate(
        latinInput: String,
        context: TransliterationContext,
    ): TransliterationResult {
        if (latinInput.isEmpty()) {
            return TransliterationResult(
                latinInput = "",
                ruleOutput = "",
                primaryOutput = "",
                candidates = emptyList(),
            )
        }

        val ruleResult = convertByRules(latinInput)
        val normalizedRule = normalizationService.normalize(ruleResult.primary)
        val normalizedVariants = ruleResult.variants
            .map(normalizationService::normalize)
            .filter { it.isNotEmpty() && it != normalizedRule }
            .distinct()

        val exactDictMatches = dictionaryRepository.lookupExactPhonetic(latinInput)
        val prefixDictMatches = if (context.suggestionsEnabled) {
            dictionaryRepository.lookupPhoneticPrefix(latinInput, limit = 6)
        } else {
            emptyList()
        }

        val candidates = buildList {
            val seen = LinkedHashSet<String>()

            if (context.preferDictionaryMatch) {
                exactDictMatches.forEach { entry ->
                    val word = normalizationService.normalize(entry.sinhalaWord)
                    if (seen.add(word)) {
                        add(
                            WordCandidate(
                                text = word,
                                latinMatch = entry.latinInput,
                                score = 10_000 + entry.frequency,
                                source = CandidateSource.DICTIONARY_EXACT,
                            ),
                        )
                    }
                }
            }

            if (normalizedRule.isNotEmpty() && seen.add(normalizedRule)) {
                add(
                    WordCandidate(
                        text = normalizedRule,
                        latinMatch = latinInput,
                        score = 8_000,
                        source = CandidateSource.TRANSLITERATION_RULE,
                    ),
                )
            }

            if (!context.preferDictionaryMatch) {
                exactDictMatches.forEach { entry ->
                    val word = normalizationService.normalize(entry.sinhalaWord)
                    if (seen.add(word)) {
                        add(
                            WordCandidate(
                                text = word,
                                latinMatch = entry.latinInput,
                                score = 7_500 + entry.frequency,
                                source = CandidateSource.DICTIONARY_EXACT,
                            ),
                        )
                    }
                }
            }

            normalizedVariants.forEachIndexed { index, variant ->
                if (seen.add(variant)) {
                    add(
                        WordCandidate(
                            text = variant,
                            latinMatch = latinInput,
                            score = 6_000 - index * 50,
                            source = CandidateSource.TRANSLITERATION_VARIANT,
                        ),
                    )
                }
            }

            prefixDictMatches.forEach { entry ->
                val word = normalizationService.normalize(entry.sinhalaWord)
                if (seen.add(word)) {
                    add(
                        WordCandidate(
                            text = word,
                            latinMatch = entry.latinInput,
                            score = 4_000 + entry.frequency,
                            source = CandidateSource.DICTIONARY_PREFIX,
                        ),
                    )
                }
            }
        }

        val primaryOutput = if (context.preferDictionaryMatch && exactDictMatches.isNotEmpty()) {
            normalizationService.normalize(exactDictMatches.first().sinhalaWord)
        } else {
            normalizedRule
        }

        return TransliterationResult(
            latinInput = latinInput,
            ruleOutput = normalizedRule,
            primaryOutput = primaryOutput,
            candidates = candidates,
        )
    }

    private data class RuleConversion(
        val primary: String,
        val variants: List<String>,
    )

    private data class AltReplacement(
        val startIndex: Int,
        val length: Int,
        val replacement: String,
    )

    private fun convertByRules(input: String): RuleConversion {
        val primaryBuilder = StringBuilder()
        val firstAltReplacements = mutableListOf<AltReplacement>()
        var index = 0

        while (index < input.length) {
            val ch = input[index]

            // Standalone Sinhala marks like x -> ං, H -> ඃ
            val modifier = SinhalaTransliterationRules.standaloneModifiers[ch]
            if (modifier != null) {
                primaryBuilder.append(modifier)
                index += 1
                continue
            }

            // Consonant cluster + optional Rakaransaya + optional dependent vowel sign
            val consonant = matchConsonant(input, index)
            if (consonant != null) {
                index = consonant.endIndex
                val tokenStart = primaryBuilder.length
                primaryBuilder.append(consonant.prefix)

                // Check for Rakaransaya (e.g., pr -> ප්‍ර, kr -> ක්‍ර, shr -> ශ්‍ර)
                if (
                    consonant.baseConsonant in SinhalaTransliterationRules.rakaransayaEligibleBases &&
                    index < input.length &&
                    input[index] == 'r' &&
                    SinhalaTransliterationRules.startsWithVowelToken(input, index + 1)
                ) {
                    primaryBuilder.append(consonant.baseConsonant)
                    primaryBuilder.append(SinhalaTransliterationRules.RAKARANSAYA_SUFFIX)
                    index += 1 // consumed 'r', now let vowel loop attach pillama to ර
                } else {
                    val altStart = primaryBuilder.length
                    primaryBuilder.append(consonant.baseConsonant)
                    if (consonant.alternatives.isNotEmpty() && firstAltReplacements.size < 3) {
                        val alt = consonant.alternatives.first()
                        val useFullTokenSpan = consonant.prefix.isNotEmpty()
                        firstAltReplacements += AltReplacement(
                            startIndex = if (useFullTokenSpan) tokenStart else altStart,
                            length = if (useFullTokenSpan) {
                                consonant.prefix.length + consonant.baseConsonant.length
                            } else {
                                consonant.baseConsonant.length
                            },
                            replacement = alt,
                        )
                    }
                }

                val vowel = matchRule(input, index, SinhalaTransliterationRules.dependentVowels)
                if (vowel != null) {
                    primaryBuilder.append(vowel.output)
                    index = vowel.endIndex
                } else {
                    primaryBuilder.append(SinhalaTransliterationRules.AL_LAKUNA)
                }
                continue
            }

            // Standalone vowel
            val indepVowel = matchRule(input, index, SinhalaTransliterationRules.independentVowels)
            if (indepVowel != null) {
                primaryBuilder.append(indepVowel.output)
                index = indepVowel.endIndex
                continue
            }

            // Passthrough for digits or punctuation inside the buffer
            primaryBuilder.append(ch)
            index += 1
        }

        val primary = primaryBuilder.toString()
        val variants = buildList {
            for (altSpec in firstAltReplacements) {
                if (altSpec.startIndex >= 0 && altSpec.startIndex + altSpec.length <= primary.length) {
                    val alt = buildString {
                        append(primary.substring(0, altSpec.startIndex))
                        append(altSpec.replacement)
                        append(primary.substring(altSpec.startIndex + altSpec.length))
                    }
                    if (alt != primary) add(alt)
                }
            }
        }
        return RuleConversion(primary = primary, variants = variants)
    }

    private fun matchConsonant(input: String, startIndex: Int): ConsonantToken? {
        for (rule in SinhalaTransliterationRules.consonants) {
            if (rule.requiresWordInternalPosition && startIndex == 0) continue
            val pat = rule.latinPattern
            if (input.regionMatches(startIndex, pat, 0, pat.length)) {
                val (prefix, base) = splitPrefixAndBase(rule.baseOutput)
                return ConsonantToken(
                    prefix = prefix,
                    baseConsonant = base,
                    alternatives = rule.alternativeOutputs,
                    endIndex = startIndex + pat.length,
                )
            }
        }
        val ch = input[startIndex]
        if (ch in 'A'..'Z' &&
            ch !in SinhalaTransliterationRules.standaloneModifiers &&
            ch !in UPPERCASE_INDEPENDENT_VOWELS
        ) {
            val lowerChar = ch.lowercaseChar()
            for (rule in SinhalaTransliterationRules.consonants) {
                if (rule.requiresWordInternalPosition && startIndex == 0) continue
                val pat = rule.latinPattern
                if (pat.length == 1 && pat[0] == lowerChar) {
                    val (prefix, base) = splitPrefixAndBase(rule.baseOutput)
                    return ConsonantToken(
                        prefix = prefix,
                        baseConsonant = base,
                        alternatives = rule.alternativeOutputs,
                        endIndex = startIndex + 1,
                    )
                }
            }
        }
        return null
    }

    private fun matchRule(
        input: String,
        startIndex: Int,
        rules: List<TransliterationRule>,
    ): VowelToken? {
        for (rule in rules) {
            val pat = rule.latinPattern
            if (input.regionMatches(startIndex, pat, 0, pat.length)) {
                return VowelToken(
                    output = rule.baseOutput,
                    alternatives = rule.alternativeOutputs,
                    endIndex = startIndex + pat.length,
                )
            }
        }
        return null
    }

    private fun splitPrefixAndBase(output: String): Pair<String, String> {
        if (output.length <= 1) return "" to output
        // e.g. "\u0D82\u0DC4" -> prefix "\u0D82", base "\u0DC4"
        return output.dropLast(1) to output.takeLast(1)
    }

    private companion object {
        val UPPERCASE_INDEPENDENT_VOWELS = setOf('A', 'I', 'E', 'U', 'O')
    }
}
