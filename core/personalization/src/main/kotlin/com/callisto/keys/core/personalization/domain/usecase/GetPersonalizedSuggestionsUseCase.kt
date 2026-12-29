package com.callisto.keys.core.personalization.domain.usecase

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject

class GetPersonalizedSuggestionsUseCase @Inject constructor(
    private val personalizationEngine: PersonalizationEngine,
) {
    operator fun invoke(
        candidates: List<AISuggestion>,
        preferences: KeyboardPreferences,
        languageMode: LanguageMode,
        isSensitiveField: Boolean,
    ): List<AISuggestion> = personalizationEngine.personalizeSuggestions(
        candidates = candidates,
        preferences = preferences,
        languageMode = languageMode,
        isSensitiveField = isSensitiveField,
    )
}
