package com.callisto.keys.core.personalization.domain.usecase

import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.model.PersonalizationEvent
import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject

class RecordSuggestionFeedbackUseCase @Inject constructor(
    private val personalizationEngine: PersonalizationEngine,
) {
    suspend operator fun invoke(
        event: PersonalizationEvent,
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean = false,
    ): Boolean = personalizationEngine.processEvent(
        event = event,
        preferences = preferences,
        isSensitiveField = isSensitiveField,
        noPersonalizedLearning = noPersonalizedLearning,
    )
}
