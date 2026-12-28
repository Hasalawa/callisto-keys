package com.callisto.keys.keyboard.swipe.domain.decoder

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.NormalizedPoint
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.keyboard.swipe.domain.repository.SwipeDictionaryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unranked swipe candidate paired with its idealized geometric polyline on the active keyboard.
 */
data class RawSwipeCandidate(
    val word: String,
    val rawKeySequence: String,
    val keyTokens: List<String>,
    val dedupedTokens: List<String>,
    val keyCentersInKeyUnits: List<NormalizedPoint>,
    val languageTag: String,
    val languageMode: LanguageMode,
    val normalizedFrequency: Float,
    val isPersonal: Boolean = false,
    val isExperimental: Boolean = false,
)

/**
 * Generates plausible dictionary candidates near the gesture's start and end keys without
 * scanning the entire vocabulary linearly.
 */
@Singleton
class CandidateGenerator @Inject constructor(
    private val repository: SwipeDictionaryRepository,
    private val hitTester: KeyHitTester,
) {
    fun generateEnglish(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        maxCandidates: Int = 140,
    ): List<RawSwipeCandidate> {
        val radius = config.proximityRadiusKeyUnits()
        val startKeys = hitTester.nearbySwipeableKeys(path.startPoint.x, path.startPoint.y, geometry, radius, maxCount = 4)
        val endKeys = hitTester.nearbySwipeableKeys(path.endPoint.x, path.endPoint.y, geometry, radius, maxCount = 4)
        val startChars = startKeys.mapNotNull { it.normalizedChar.singleOrNull() }.toSet()
        val endChars = endKeys.mapNotNull { it.normalizedChar.singleOrNull() }.toSet()
        if (startChars.isEmpty() || endChars.isEmpty()) return emptyList()

        val bounds = geometry.boundsByNormalizedChar
        val rawEntries = repository.queryEnglishCandidates(startChars, endChars)
        val visitedCount = path.visitedChars.size
        val result = ArrayList<RawSwipeCandidate>(minOf(rawEntries.size, maxCandidates))

        for (entry in rawEntries) {
            if (result.size >= maxCandidates) break
            val tokens = entry.keySequence.map { it.toString() }
            val deduped = entry.dedupedKeySequence.map { it.toString() }
            // Fast length sanity filter to drop wild mismatches before DTW scoring.
            if (deduped.size > visitedCount * 2 + 4) continue
            val centers = resolveCenters(deduped, bounds, geometry) ?: continue
            result.add(
                RawSwipeCandidate(
                    word = entry.word,
                    rawKeySequence = entry.keySequence,
                    keyTokens = tokens,
                    dedupedTokens = deduped,
                    keyCentersInKeyUnits = centers,
                    languageTag = "en",
                    languageMode = LanguageMode.ENGLISH,
                    normalizedFrequency = entry.normalizedFreq,
                    isPersonal = entry.isPersonal,
                    isExperimental = false,
                ),
            )
        }
        return result
    }

    fun generateSinhalaPhonetic(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        maxCandidates: Int = 100,
    ): List<RawSwipeCandidate> {
        val radius = config.proximityRadiusKeyUnits()
        val startKeys = hitTester.nearbySwipeableKeys(path.startPoint.x, path.startPoint.y, geometry, radius, maxCount = 4)
        val endKeys = hitTester.nearbySwipeableKeys(path.endPoint.x, path.endPoint.y, geometry, radius, maxCount = 4)
        val startChars = startKeys.mapNotNull { it.normalizedChar.singleOrNull() }.toSet()
        val endChars = endKeys.mapNotNull { it.normalizedChar.singleOrNull() }.toSet()
        if (startChars.isEmpty() || endChars.isEmpty()) return emptyList()

        val bounds = geometry.boundsByNormalizedChar
        val rawEntries = repository.querySinhalaPhoneticCandidates(startChars, endChars)
        val visitedCount = path.visitedChars.size
        val result = ArrayList<RawSwipeCandidate>(minOf(rawEntries.size, maxCandidates))

        for (entry in rawEntries) {
            if (result.size >= maxCandidates) break
            val tokens = entry.keySequence.map { it.toString() }
            val deduped = entry.dedupedKeySequence.map { it.toString() }
            if (deduped.size > visitedCount * 2 + 4) continue
            val centers = resolveCenters(deduped, bounds, geometry) ?: continue
            result.add(
                RawSwipeCandidate(
                    word = entry.sinhalaWord,
                    rawKeySequence = entry.latinInput,
                    keyTokens = tokens,
                    dedupedTokens = deduped,
                    keyCentersInKeyUnits = centers,
                    languageTag = "si",
                    languageMode = LanguageMode.SINHALA_PHONETIC,
                    normalizedFrequency = entry.normalizedFreq,
                    isExperimental = true,
                ),
            )
        }
        return result
    }

    fun generateSinhalaDirect(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        maxCandidates: Int = 100,
    ): List<RawSwipeCandidate> {
        val radius = config.proximityRadiusKeyUnits()
        val startKeys = hitTester.nearbySwipeableKeys(path.startPoint.x, path.startPoint.y, geometry, radius, maxCount = 4)
        val endKeys = hitTester.nearbySwipeableKeys(path.endPoint.x, path.endPoint.y, geometry, radius, maxCount = 4)
        val startTokens = startKeys.map { it.normalizedChar }.toSet()
        val endTokens = endKeys.map { it.normalizedChar }.toSet()
        if (startTokens.isEmpty() || endTokens.isEmpty()) return emptyList()

        val bounds = geometry.boundsByNormalizedChar
        val rawEntries = repository.querySinhalaDirectCandidates(startTokens, endTokens)
        val visitedCount = path.visitedChars.size
        val result = ArrayList<RawSwipeCandidate>(minOf(rawEntries.size, maxCandidates))

        for (entry in rawEntries) {
            if (result.size >= maxCandidates) break
            if (entry.dedupedKeyTokenSequence.size > visitedCount * 2 + 4) continue
            val centers = resolveCenters(entry.dedupedKeyTokenSequence, bounds, geometry) ?: continue
            result.add(
                RawSwipeCandidate(
                    word = entry.sinhalaWord,
                    rawKeySequence = entry.keyTokenSequence.joinToString(""),
                    keyTokens = entry.keyTokenSequence,
                    dedupedTokens = entry.dedupedKeyTokenSequence,
                    keyCentersInKeyUnits = centers,
                    languageTag = "si",
                    languageMode = LanguageMode.SINHALA_DIRECT,
                    normalizedFrequency = entry.normalizedFreq,
                    isExperimental = true,
                ),
            )
        }
        return result
    }

    private fun resolveCenters(
        tokens: List<String>,
        bounds: Map<String, com.callisto.keys.keyboard.swipe.domain.model.KeyBounds>,
        geometry: KeyboardGeometry,
    ): List<NormalizedPoint>? {
        val centers = ArrayList<NormalizedPoint>(tokens.size)
        for (token in tokens) {
            val key = bounds[token] ?: return null
            centers.add(geometry.toKeyUnit(key.centerX, key.centerY))
        }
        return if (centers.size >= 2) centers else null
    }
}
