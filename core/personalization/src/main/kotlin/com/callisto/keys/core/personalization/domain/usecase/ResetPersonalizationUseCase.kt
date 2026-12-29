package com.callisto.keys.core.personalization.domain.usecase

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import javax.inject.Inject

class ResetPersonalizationUseCase @Inject constructor(
    private val personalizationEngine: PersonalizationEngine,
) {
    suspend operator fun invoke(scope: PersonalizationResetScope): AppResult<Unit> =
        personalizationEngine.reset(scope)
}
