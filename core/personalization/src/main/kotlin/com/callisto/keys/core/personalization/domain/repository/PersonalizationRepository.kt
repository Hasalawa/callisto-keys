package com.callisto.keys.core.personalization.domain.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.model.ResettablePreference
import com.callisto.keys.domain.model.KeyboardPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Facade contract exposing explicit preference restoration and scoped personalization resets.
 */
interface PersonalizationRepository {
    fun observePreferences(): Flow<KeyboardPreferences>
    suspend fun resetPreference(preference: ResettablePreference): AppResult<Unit>
    suspend fun reset(scope: PersonalizationResetScope): AppResult<Unit>
}
