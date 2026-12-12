package com.callisto.keys.domain.repository

import com.callisto.keys.domain.model.ImeActivationState
import kotlinx.coroutines.flow.Flow

/**
 * Queries Android Input Method Manager state to determine whether Callisto Keys is enabled
 * and currently selected as the active system keyboard.
 */
interface ImeStatusRepository {
    fun getActivationState(): ImeActivationState
    fun observeActivationState(): Flow<ImeActivationState>
}
