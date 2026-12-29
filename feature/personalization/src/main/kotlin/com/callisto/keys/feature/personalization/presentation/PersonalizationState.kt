package com.callisto.keys.feature.personalization.presentation

import com.callisto.keys.core.personalization.domain.model.PersonalizationProfile
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.domain.model.KeyboardPreferences

data class PersonalizationState(
    val profile: PersonalizationProfile = PersonalizationProfile(),
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val activeThemeName: String = "Callisto Midnight",
    val pendingResetScope: PersonalizationResetScope? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
