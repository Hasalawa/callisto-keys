package com.callisto.keys.core.personalization.domain.usecase

import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.model.MediaPersonalizationSummary
import com.callisto.keys.core.personalization.domain.model.PersonalizationProfile
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetPersonalizationProfileUseCase @Inject constructor(
    private val personalizationEngine: PersonalizationEngine,
) {
    operator fun invoke(
        mediaSummaryFlow: Flow<MediaPersonalizationSummary>,
    ): Flow<PersonalizationProfile> = personalizationEngine.observeProfile(mediaSummaryFlow)
}
