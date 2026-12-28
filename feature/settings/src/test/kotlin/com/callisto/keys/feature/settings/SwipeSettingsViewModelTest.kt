package com.callisto.keys.feature.settings

import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetSwipeAutoInsertEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeCandidateCountUseCase
import com.callisto.keys.domain.usecase.SetSwipeEnglishEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeMinDistanceDpUseCase
import com.callisto.keys.domain.usecase.SetSwipeSensitivityUseCase
import com.callisto.keys.domain.usecase.SetSwipeSinhalaExperimentalEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeSmoothingLevelUseCase
import com.callisto.keys.domain.usecase.SetSwipeTrailEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeTypingEnabledUseCase
import com.callisto.keys.feature.settings.swipe.SwipeSettingsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SwipeSettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun updatesAndPersistsAllSwipePreferencesAndHandlesWriteError() = runTest {
        val repo = FakeKeyboardPreferencesRepository()
        val vm = SwipeSettingsViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(repo),
            setSwipeTypingEnabled = SetSwipeTypingEnabledUseCase(repo),
            setSwipeTrailEnabled = SetSwipeTrailEnabledUseCase(repo),
            setSwipeSensitivity = SetSwipeSensitivityUseCase(repo),
            setSwipeMinDistanceDp = SetSwipeMinDistanceDpUseCase(repo),
            setSwipeSmoothingLevel = SetSwipeSmoothingLevelUseCase(repo),
            setSwipeCandidateCount = SetSwipeCandidateCountUseCase(repo),
            setSwipeAutoInsertEnabled = SetSwipeAutoInsertEnabledUseCase(repo),
            setSwipeEnglishEnabled = SetSwipeEnglishEnabledUseCase(repo),
            setSwipeSinhalaExperimentalEnabled = SetSwipeSinhalaExperimentalEnabledUseCase(repo),
        )
        advanceUntilIdle()

        vm.onSwipeTypingToggled(false)
        vm.onSwipeTrailToggled(false)
        vm.onSensitivitySelected(SwipeSensitivity.HIGH)
        vm.onMinDistanceChanged(90) // clamped to 64
        vm.onSmoothingLevelSelected(SwipeSmoothingLevel.HIGH)
        vm.onCandidateCountChanged(5)
        vm.onAutoInsertToggled(false)
        vm.onEnglishSwipeToggled(false)
        vm.onSinhalaExperimentalToggled(true)
        advanceUntilIdle()

        val prefs = vm.uiState.value.preferences
        assertFalse(prefs.swipeTypingEnabled)
        assertFalse(prefs.swipeTrailEnabled)
        assertEquals(SwipeSensitivity.HIGH, prefs.swipeSensitivity)
        assertEquals(64, prefs.swipeMinDistanceDp)
        assertEquals(SwipeSmoothingLevel.HIGH, prefs.swipeSmoothingLevel)
        assertEquals(5, prefs.swipeCandidateCount)
        assertFalse(prefs.swipeAutoInsertEnabled)
        assertFalse(prefs.swipeEnglishEnabled)
        assertTrue(prefs.swipeSinhalaExperimentalEnabled)

        repo.failNextWrite = true
        vm.onSwipeTypingToggled(true)
        advanceUntilIdle()
        assertEquals("Simulated write failure", vm.uiState.value.errorMessage)
    }
}
