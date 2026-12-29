package com.callisto.keys.feature.personalization.presentation

import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.model.ResettablePreference

sealed interface PersonalizationEvent {
    data class TogglePersonalization(val enabled: Boolean) : PersonalizationEvent
    data class TogglePersonalizedSuggestions(val enabled: Boolean) : PersonalizationEvent
    data class ToggleLearnAccepted(val enabled: Boolean) : PersonalizationEvent
    data class ToggleLearnCorrections(val enabled: Boolean) : PersonalizationEvent
    data class ToggleLanguageAssistance(val enabled: Boolean) : PersonalizationEvent
    data class ToggleAdaptiveRecommendations(val enabled: Boolean) : PersonalizationEvent
    data class TogglePersonalizedEmojiOrdering(val enabled: Boolean) : PersonalizationEvent
    data class ApproveRecommendation(val recommendation: AdaptiveRecommendation) : PersonalizationEvent
    data class DismissRecommendation(val recommendation: AdaptiveRecommendation) : PersonalizationEvent
    data class RevertRecommendation(val recommendation: AdaptiveRecommendation) : PersonalizationEvent
    data class ResetIndividualPreference(val preference: ResettablePreference) : PersonalizationEvent
    data class RequestResetScope(val scope: PersonalizationResetScope) : PersonalizationEvent
    data object ConfirmResetScope : PersonalizationEvent
    data object DismissResetDialog : PersonalizationEvent
    data object ClearMessages : PersonalizationEvent
}
