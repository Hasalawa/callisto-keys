package com.callisto.keys.core.personalization.domain.usecase

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.ResettablePreference
import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject

class UpdateKeyboardPreferenceUseCase @Inject constructor(
    private val personalizationEngine: PersonalizationEngine,
) {
    suspend fun approveRecommendation(
        recommendation: AdaptiveRecommendation,
        currentPreferences: KeyboardPreferences,
    ): AppResult<Unit> = personalizationEngine.approveRecommendation(recommendation, currentPreferences)

    suspend fun dismissRecommendation(
        recommendation: AdaptiveRecommendation,
    ): AppResult<Unit> = personalizationEngine.dismissRecommendation(recommendation)

    suspend fun revertRecommendation(
        recommendation: AdaptiveRecommendation,
    ): AppResult<Unit> = personalizationEngine.revertRecommendation(recommendation)

    suspend fun resetPreference(
        preference: ResettablePreference,
    ): AppResult<Unit> = personalizationEngine.resetPreference(preference)
}
