package com.callisto.keys.keyboard.swipe.domain.usecase

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateRanker
import com.callisto.keys.keyboard.swipe.domain.decoder.RawSwipeCandidate
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.SwipeCandidate
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import javax.inject.Inject

/**
 * Use case exposing candidate scoring and ranking directly for testing and extensibility.
 */
class RankSwipeCandidatesUseCase @Inject constructor(
    private val candidateRanker: CandidateRanker,
) {
    operator fun invoke(
        path: GesturePath,
        candidates: List<RawSwipeCandidate>,
        config: SwipeConfiguration,
        textBeforeCursor: String = "",
        languageMode: LanguageMode = LanguageMode.ENGLISH,
    ): List<SwipeCandidate> = candidateRanker.rank(
        path = path,
        candidates = candidates,
        config = config,
        textBeforeCursor = textBeforeCursor,
        languageMode = languageMode,
    )
}
