package com.callisto.keys.core.language.dictionary

import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.model.CandidateSource
import com.callisto.keys.core.language.model.TransliterationContext
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides offline word candidates for the active keyboard language mode.
 *
 * Designed as a clean extension point where future Phase 5 contextual/AI ranking can plug in
 * without modifying the IME input connection pipeline.
 */
interface WordCandidateProvider {
    fun getCandidates(
        composingText: String,
        languageMode: LanguageMode,
        suggestionsEnabled: Boolean,
        limit: Int = 5,
    ): List<WordCandidate>
}

@Singleton
class OfflineWordCandidateProvider @Inject constructor(
    private val transliterationEngine: TransliterationEngine,
    private val dictionaryRepository: SinhalaDictionaryRepository,
    private val normalizationService: SinhalaNormalizationService,
) : WordCandidateProvider {

    override fun getCandidates(
        composingText: String,
        languageMode: LanguageMode,
        suggestionsEnabled: Boolean,
        limit: Int,
    ): List<WordCandidate> {
        if (!suggestionsEnabled || composingText.isBlank() || limit <= 0) {
            return emptyList()
        }

        return when (languageMode) {
            LanguageMode.SINHALA_PHONETIC -> {
                transliterationEngine.transliterate(
                    latinInput = composingText,
                    context = TransliterationContext(
                        languageMode = languageMode,
                        suggestionsEnabled = true,
                    ),
                ).candidates.take(limit)
            }

            LanguageMode.SINHALA_DIRECT -> {
                val normalizedPrefix = normalizationService.normalize(composingText)
                val matches = dictionaryRepository.lookupSinhalaPrefix(normalizedPrefix, limit)
                val seen = LinkedHashSet<String>()
                buildList {
                    matches.forEach { entry ->
                        val word = normalizationService.normalize(entry.sinhalaWord)
                        if (seen.add(word)) {
                            add(
                                WordCandidate(
                                    text = word,
                                    latinMatch = entry.latinInput,
                                    score = entry.frequency,
                                    source = CandidateSource.SINHALA_PREFIX,
                                ),
                            )
                        }
                    }
                }.take(limit)
            }

            // English autocomplete/autocorrect is intentionally deferred beyond Phase 3.
            LanguageMode.ENGLISH -> emptyList()
        }
    }
}
