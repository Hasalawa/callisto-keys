package com.callisto.keys.core.ai.ranking

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode

/**
 * Pure-Kotlin acyclic hook allowing `:core:personalization` to re-rank local suggestions
 * strictly from volatile in-memory snapshots without introducing circular module dependencies.
 */
fun interface SuggestionPersonalizationHook {
    fun personalize(
        candidates: List<AISuggestion>,
        preferences: KeyboardPreferences,
        languageMode: LanguageMode,
        isSensitiveField: Boolean,
    ): List<AISuggestion>

    companion object {
        val NoOp = SuggestionPersonalizationHook { candidates, _, _, _ -> candidates }
    }
}
