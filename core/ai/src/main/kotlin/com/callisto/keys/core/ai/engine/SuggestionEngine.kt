package com.callisto.keys.core.ai.engine

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.context.DetectedContextLanguage
import com.callisto.keys.core.ai.context.TypingContext
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AIResponse
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.AutocorrectDecision
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.ranking.SuggestionPersonalizationHook
import com.callisto.keys.core.ai.ranking.SuggestionRanker
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.ai.repository.SuggestionRepository
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.model.CandidateSource
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * Trigger payload emitted on keystroke updates for asynchronous optional AI enrichment.
 */
data class SuggestionTrigger(
    val requestId: String,
    val context: TypingContext,
    val preferences: KeyboardPreferences,
    val policy: AIPrivacyPolicy,
    val localBaseline: List<AISuggestion> = emptyList(),
)

/**
 * Progressive UI emission containing synchronous local candidates immediately followed by
 * any asynchronous AI enhancements when permitted and available.
 */
data class EnhancedSuggestionsState(
    val requestId: String,
    val suggestions: List<AISuggestion>,
    val isAiLoading: Boolean = false,
)

/**
 * Unified multilingual suggestion engine merging English vocabulary, Sinhala Direct/Phonetic
 * engines, personal vocabulary, n-gram next-word prediction, autocorrection, grammar assist,
 * and optional debounced/cancellable remote AI calls.
 */
@Singleton
class SuggestionEngine @Inject constructor(
    private val englishDictionary: EnglishSeedDictionary,
    private val sinhalaDictionary: SinhalaDictionaryRepository,
    private val personalDictionary: PersonalDictionaryRepository,
    private val wordCandidateProvider: WordCandidateProvider,
    private val normalizationService: SinhalaNormalizationService,
    private val autocorrectionEngine: AutocorrectionEngine,
    private val nextWordPredictor: NextWordPredictor,
    private val grammarCorrectionEngine: GrammarCorrectionEngine,
    private val suggestionRanker: SuggestionRanker,
    private val contextBuilder: ContextBuilder,
    private val privacyManager: AIPrivacyManager,
    private val suggestionRepository: SuggestionRepository?,
    private val personalizationHook: SuggestionPersonalizationHook = SuggestionPersonalizationHook.NoOp,
) {
    fun buildContext(
        textBeforeCursor: String,
        currentWord: String,
        selectedText: String = "",
        languageMode: LanguageMode = LanguageMode.ENGLISH,
    ): TypingContext = contextBuilder.build(
        textBeforeCursor = textBeforeCursor,
        currentWord = currentWord,
        selectedText = selectedText,
        languageMode = languageMode,
    )

    fun getLocalSuggestions(
        context: TypingContext,
        preferences: KeyboardPreferences,
        policy: AIPrivacyPolicy,
    ): List<AISuggestion> {
        if (!preferences.suggestionsEnabled || policy.isPasswordOrPin || policy.isSensitiveField) {
            return emptyList()
        }

        val limit = preferences.suggestionCount.coerceIn(1, 5)
        val current = context.currentWord

        if (current.isEmpty()) {
            if (!privacyManager.canGenerateLocalSuggestions(policy)) {
                return emptyList()
            }
            val nextWords = nextWordPredictor.predict(
                context = context,
                policy = policy,
                nextWordEnabled = preferences.nextWordPredictionEnabled,
                limit = limit,
            )
            val rankedNext = suggestionRanker.rank(
                candidates = nextWords,
                currentInput = "",
                limit = limit,
                languageMode = context.languageMode,
            )
            return personalizationHook.personalize(
                candidates = rankedNext,
                preferences = preferences,
                languageMode = context.languageMode,
                isSensitiveField = policy.isSensitiveField || policy.isPasswordOrPin,
            )
        }

        val collected = mutableListOf<AISuggestion>()
        val targetLangTag = if (context.languageMode == LanguageMode.ENGLISH) "en" else "si"

        // 1. Personal dictionary exact/prefix matches (protected user vocabulary)
        val personalMatches = personalDictionary.searchPrefix(current, language = null, limit = limit)
        personalMatches.forEach { entry ->
            collected.add(
                AISuggestion(
                    text = entry.word,
                    originalInput = current,
                    language = entry.language,
                    suggestionType = SuggestionType.PERSONAL_DICTIONARY,
                    confidenceScore = 0.96f,
                    source = SuggestionSource.PERSONAL_DICTIONARY,
                    replacementRange = ReplacementRange(beforeCursorChars = current.length),
                ),
            )
        }

        // 2. Active language mode prefix / transliteration candidates
        when (context.languageMode) {
            LanguageMode.ENGLISH -> {
                if (policy.noSuggestions) {
                    return emptyList()
                }
                val englishExact = englishDictionary.lookupExact(current)
                englishExact?.let { exact ->
                    collected.add(
                        AISuggestion(
                            text = matchFirstCharCase(exact.word, current),
                            originalInput = current,
                            language = "en",
                            suggestionType = SuggestionType.EXACT_INPUT,
                            confidenceScore = 0.98f,
                            source = SuggestionSource.USER_INPUT,
                            replacementRange = ReplacementRange(beforeCursorChars = current.length),
                        ),
                    )
                }

                val englishPrefixes = englishDictionary.searchPrefix(current, limit = limit + 2)
                englishPrefixes.forEach { entry ->
                    collected.add(
                        AISuggestion(
                            text = matchFirstCharCase(entry.word, current),
                            originalInput = current,
                            language = "en",
                            suggestionType = SuggestionType.WORD_COMPLETION,
                            confidenceScore = (0.72f + entry.frequency / 5000f).coerceIn(0.72f, 0.93f),
                            source = SuggestionSource.LOCAL_ENGLISH_DICTIONARY,
                            replacementRange = ReplacementRange(beforeCursorChars = current.length),
                        ),
                    )
                }

                val isAsciiLetters = current.length >= 2 && current.all { it in 'a'..'z' || it in 'A'..'Z' }
                if (preferences.sinhalaPhoneticEnabled && isAsciiLetters) {
                    val lower = current.lowercase()
                    if (englishExact == null && englishPrefixes.size < limit) {
                        val sinhalaMatches = (
                            sinhalaDictionary.lookupExactPhonetic(lower) +
                                sinhalaDictionary.lookupPhoneticPrefix(lower, limit)
                            )
                            .distinctBy { "${it.latinInput.lowercase()}|${it.sinhalaWord}" }
                            .take(limit)
                        sinhalaMatches.forEachIndexed { idx, entry ->
                            collected.add(
                                AISuggestion(
                                    text = matchFirstCharCase(entry.latinInput, current),
                                    originalInput = current,
                                    language = "si",
                                    suggestionType = SuggestionType.WORD_COMPLETION,
                                    confidenceScore = (0.88f - idx * 0.04f).coerceAtLeast(0.60f),
                                    source = SuggestionSource.LOCAL_SINHALA_DICTIONARY,
                                    replacementRange = ReplacementRange(beforeCursorChars = current.length),
                                ),
                            )
                            collected.add(
                                AISuggestion(
                                    text = normalizationService.normalize(entry.sinhalaWord),
                                    originalInput = current,
                                    language = "si",
                                    suggestionType = SuggestionType.TRANSLITERATION,
                                    confidenceScore = (0.86f - idx * 0.04f).coerceAtLeast(0.58f),
                                    source = SuggestionSource.LOCAL_SINHALA_DICTIONARY,
                                    replacementRange = ReplacementRange(beforeCursorChars = current.length),
                                ),
                            )
                        }
                    } else if (
                        context.isMixedLanguage ||
                        context.detectedContextLanguage == DetectedContextLanguage.MIXED ||
                        context.detectedContextLanguage == DetectedContextLanguage.SINHALA_PHONETIC
                    ) {
                        // If context looks mixed Sinhala-English, also surface matching Sinhala phonetic words without overriding English.
                        sinhalaDictionary.lookupPhoneticPrefix(lower, 2).forEach { entry ->
                            collected.add(
                                AISuggestion(
                                    text = normalizationService.normalize(entry.sinhalaWord),
                                    originalInput = current,
                                    language = "si",
                                    suggestionType = SuggestionType.TRANSLITERATION,
                                    confidenceScore = 0.70f,
                                    source = SuggestionSource.LOCAL_SINHALA_DICTIONARY,
                                    replacementRange = ReplacementRange(beforeCursorChars = current.length),
                                ),
                            )
                        }
                    }
                }
            }

            LanguageMode.SINHALA_PHONETIC,
            LanguageMode.SINHALA_DIRECT,
            -> {
                wordCandidateProvider.getCandidates(
                    composingText = current,
                    languageMode = context.languageMode,
                    suggestionsEnabled = true,
                    limit = limit + 2,
                ).forEachIndexed { idx, candidate ->
                    val source = when (candidate.source) {
                        CandidateSource.DICTIONARY_EXACT,
                        CandidateSource.DICTIONARY_PREFIX,
                        CandidateSource.SINHALA_PREFIX,
                        -> SuggestionSource.LOCAL_SINHALA_DICTIONARY
                        CandidateSource.TRANSLITERATION_RULE,
                        CandidateSource.TRANSLITERATION_VARIANT,
                        -> SuggestionSource.SINHALA_TRANSLITERATION
                    }
                    collected.add(
                        AISuggestion(
                            text = candidate.text,
                            originalInput = current,
                            language = "si",
                            suggestionType = SuggestionType.TRANSLITERATION,
                            confidenceScore = (0.94f - idx * 0.05f).coerceAtLeast(0.55f),
                            source = source,
                            replacementRange = ReplacementRange(beforeCursorChars = current.length),
                        ),
                    )
                }

                // Keep English completion visible in Sinhala Phonetic mixed-language sentences.
                if (context.languageMode == LanguageMode.SINHALA_PHONETIC && current.all { it in 'a'..'z' || it in 'A'..'Z' }) {
                    englishDictionary.lookupExact(current)?.let { exactEng ->
                        collected.add(
                            AISuggestion(
                                text = matchFirstCharCase(exactEng.word, current),
                                originalInput = current,
                                language = "en",
                                suggestionType = SuggestionType.WORD_COMPLETION,
                                confidenceScore = 0.76f,
                                source = SuggestionSource.LOCAL_ENGLISH_DICTIONARY,
                                replacementRange = ReplacementRange(beforeCursorChars = current.length),
                            ),
                        )
                    }
                }
            }
        }

        // 3. Autocorrection candidates for unclear / misspelled words (never overwriting exact input).
        val corrections = autocorrectionEngine.suggestCorrections(
            word = current,
            context = context,
            level = preferences.autocorrectionLevel,
            policy = policy,
            limit = 2,
        )
        collected.addAll(corrections)

        if (
            context.languageMode != LanguageMode.SINHALA_PHONETIC &&
            corrections.isNotEmpty() &&
            personalMatches.isEmpty() &&
            collected.none { it.text == current }
        ) {
            // Preserve the user's exact typed text as top option when showing corrections.
            collected.add(
                AISuggestion(
                    text = current,
                    originalInput = current,
                    language = targetLangTag,
                    suggestionType = SuggestionType.EXACT_INPUT,
                    confidenceScore = 0.99f,
                    source = SuggestionSource.USER_INPUT,
                    replacementRange = ReplacementRange(beforeCursorChars = current.length),
                ),
            )
        }

        val ranked = suggestionRanker.rank(
            candidates = collected,
            currentInput = current,
            limit = limit,
            languageMode = context.languageMode,
        )
        return personalizationHook.personalize(
            candidates = ranked,
            preferences = preferences,
            languageMode = context.languageMode,
            isSensitiveField = policy.isSensitiveField || policy.isPasswordOrPin,
        )
    }

    fun evaluateAutocorrectOnSpace(
        word: String,
        context: TypingContext,
        preferences: KeyboardPreferences,
        policy: AIPrivacyPolicy,
    ): AutocorrectDecision = autocorrectionEngine.evaluateBoundaryAutocorrect(
        word = word,
        context = context,
        level = preferences.autocorrectionLevel,
        policy = policy,
    )

    fun getLocalGrammarAssist(
        originalText: String,
        style: RewriteStyle,
        languageMode: LanguageMode,
        policy: AIPrivacyPolicy,
    ): List<AISuggestion> = grammarCorrectionEngine.improveSentence(
        originalText = originalText,
        style = style,
        languageMode = languageMode,
        policy = policy,
    )

    suspend fun requestSentenceAssist(
        originalText: String,
        style: RewriteStyle,
        languageMode: LanguageMode,
        policy: AIPrivacyPolicy,
    ): List<AISuggestion> {
        val local = grammarCorrectionEngine.improveSentence(
            originalText = originalText,
            style = style,
            languageMode = languageMode,
            policy = policy,
        )
        val repo = suggestionRepository
        if (repo == null || !privacyManager.canSendToRemote(policy, isExplicitUserAction = true)) {
            return local
        }

        val remote = try {
            repo.fetchRewrite(
                request = AIRequest.RewriteRequest(
                    requestId = "rewrite_${originalText.hashCode()}_${style.name}",
                    languageMode = languageMode,
                    contextText = originalText,
                    style = style,
                    maxSuggestions = 2,
                ),
                policy = policy,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            AIResponse()
        }

        if (remote.suggestions.isEmpty()) return local
        return suggestionRanker.rank(local + remote.suggestions, currentInput = "", limit = 3)
    }

    /**
     * Switches immediately on every new [SuggestionTrigger] BEFORE debouncing remote AI calls,
     * ensuring obsolete in-flight requests cancel at once when the user continues typing.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeEnhancedSuggestions(
        triggers: Flow<SuggestionTrigger>,
        debounceMs: Long = 180L,
    ): Flow<EnhancedSuggestionsState> = triggers
        .distinctUntilChanged { old, new ->
            old.context == new.context &&
                old.preferences.suggestionCount == new.preferences.suggestionCount &&
                old.preferences.allowRemoteAiProcessing == new.preferences.allowRemoteAiProcessing
        }
        .flatMapLatest { trigger ->
            val local = trigger.localBaseline.ifEmpty {
                getLocalSuggestions(trigger.context, trigger.preferences, trigger.policy)
            }
            val repo = suggestionRepository
            if (
                repo == null ||
                !trigger.preferences.suggestionsEnabled ||
                !trigger.preferences.aiSuggestionsEnabled ||
                !privacyManager.canSendToRemote(trigger.policy, isExplicitUserAction = false)
            ) {
                return@flatMapLatest flowOf(
                    EnhancedSuggestionsState(
                        requestId = trigger.requestId,
                        suggestions = local,
                        isAiLoading = false,
                    ),
                )
            }

            flow {
                emit(
                    EnhancedSuggestionsState(
                        requestId = trigger.requestId,
                        suggestions = local,
                        isAiLoading = true,
                    ),
                )
                delay(debounceMs.coerceIn(50L, 600L))

                val response = try {
                    if (trigger.context.currentWord.isEmpty()) {
                        repo.fetchNextWords(
                            request = AIRequest.NextWordRequest(
                                requestId = trigger.requestId,
                                languageMode = trigger.context.languageMode,
                                contextText = trigger.context.textBeforeCursor,
                                maxSuggestions = trigger.preferences.suggestionCount,
                            ),
                            policy = trigger.policy,
                        )
                    } else {
                        repo.fetchSuggestions(
                            request = AIRequest.SuggestionRequest(
                                requestId = trigger.requestId,
                                languageMode = trigger.context.languageMode,
                                contextText = trigger.context.textBeforeCursor,
                                currentWord = trigger.context.currentWord,
                                maxSuggestions = trigger.preferences.suggestionCount,
                            ),
                            policy = trigger.policy,
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    AIResponse()
                }

                val merged = if (response.suggestions.isNotEmpty()) {
                    suggestionRanker.rank(
                        candidates = local + response.suggestions,
                        currentInput = trigger.context.currentWord,
                        limit = trigger.preferences.suggestionCount.coerceIn(1, 5),
                        languageMode = trigger.context.languageMode,
                    )
                } else {
                    local
                }

                emit(
                    EnhancedSuggestionsState(
                        requestId = trigger.requestId,
                        suggestions = merged,
                        isAiLoading = false,
                    ),
                )
            }
        }

    fun isAutocorrectActive(preferences: KeyboardPreferences): Boolean =
        preferences.autocorrectionLevel != AutocorrectionLevel.OFF

    private fun matchFirstCharCase(candidate: String, input: String): String {
        if (input.firstOrNull()?.isUpperCase() == true && candidate.firstOrNull()?.isLowerCase() == true) {
            return candidate.replaceFirstChar { it.uppercaseChar() }
        }
        return candidate
    }

    companion object {
        fun createOfflineDefault(
            sinhalaDictionary: SinhalaDictionaryRepository = InMemorySinhalaDictionaryRepository(),
            personalDictionary: PersonalDictionaryRepository = InMemoryPersonalDictionaryRepository(),
            wordCandidateProvider: WordCandidateProvider,
            normalizationService: SinhalaNormalizationService = SinhalaNormalizationService(),
            personalizationHook: SuggestionPersonalizationHook = SuggestionPersonalizationHook.NoOp,
        ): SuggestionEngine {
            val privacyManager = AIPrivacyManager()
            val englishDict = EnglishSeedDictionary()
            val contextBuilder = ContextBuilder()
            return SuggestionEngine(
                englishDictionary = englishDict,
                sinhalaDictionary = sinhalaDictionary,
                personalDictionary = personalDictionary,
                wordCandidateProvider = wordCandidateProvider,
                normalizationService = normalizationService,
                autocorrectionEngine = AutocorrectionEngine(
                    englishDictionary = englishDict,
                    sinhalaDictionary = sinhalaDictionary,
                    personalDictionary = personalDictionary,
                    normalizationService = normalizationService,
                    contextBuilder = contextBuilder,
                    privacyManager = privacyManager,
                ),
                nextWordPredictor = NextWordPredictor(privacyManager),
                grammarCorrectionEngine = GrammarCorrectionEngine(privacyManager),
                suggestionRanker = SuggestionRanker(),
                contextBuilder = contextBuilder,
                privacyManager = privacyManager,
                suggestionRepository = null,
                personalizationHook = personalizationHook,
            )
        }
    }
}
