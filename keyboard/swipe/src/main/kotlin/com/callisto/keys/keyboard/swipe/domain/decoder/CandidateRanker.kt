package com.callisto.keys.keyboard.swipe.domain.decoder

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.NormalizedPoint
import com.callisto.keys.keyboard.swipe.domain.model.SwipeCandidate
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.repository.SwipeDictionaryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

/**
 * Weighted multi-factor ranker evaluating gesture-to-word similarity using:
 * - Banded DTW location distance in key-unit coordinates + endpoint accuracy
 * - Translation/scale-invariant shape similarity
 * - Fuzzy ordered key-sequence & inflection coverage
 * - Dictionary frequency + personal dictionary & accepted swipe boosts
 * - Local offline next-word context prediction
 */
@Singleton
class CandidateRanker @Inject constructor(
    private val normalizer: GestureNormalizer,
    private val repository: SwipeDictionaryRepository,
    private val nextWordPredictor: NextWordPredictor,
    private val contextBuilder: ContextBuilder,
) {
    fun rank(
        path: GesturePath,
        candidates: List<RawSwipeCandidate>,
        config: SwipeConfiguration,
        textBeforeCursor: String = "",
        languageMode: LanguageMode = LanguageMode.ENGLISH,
    ): List<SwipeCandidate> {
        if (candidates.isEmpty()) return emptyList()
        val resampleCount = path.resampledPoints.size
        if (resampleCount < 2) return emptyList()

        val weights = config.weights
        val contextPredictions: Set<String> = if (textBeforeCursor.isNotBlank()) {
            val ctx = contextBuilder.build(
                textBeforeCursor = textBeforeCursor,
                currentWord = "",
                languageMode = languageMode,
            )
            nextWordPredictor.predict(
                context = ctx,
                policy = AIPrivacyPolicy(),
                nextWordEnabled = true,
                limit = 5,
            ).map { it.text.lowercase() }.toSet()
        } else {
            emptySet()
        }

        val scored = ArrayList<SwipeCandidate>(candidates.size)
        for (cand in candidates) {
            val templateResampled = normalizer.resample(cand.keyCentersInKeyUnits, resampleCount)
            val templateShape = normalizer.normalizeShape(templateResampled)

            // 1. Location score: banded DTW distance + start/end anchor penalty.
            val meanLocDist = bandedDtwMeanDistance(path.resampledPoints, templateResampled, band = 4)
            val startDist = pointDist(path.resampledPoints.first(), templateResampled.first())
            val endDist = pointDist(path.resampledPoints.last(), templateResampled.last())
            val effectiveLocDist = meanLocDist * 0.72f + (startDist + endDist) * 0.14f
            val locationScore = exp(-(effectiveLocDist * effectiveLocDist) / (2f * 1.15f * 1.15f)).coerceIn(0f, 1f)

            // 2. Shape score: translation/scale-invariant curve distance.
            val meanShapeDist = meanPairwiseDistance(path.shapeSignature, templateShape)
            val shapeScore = exp(-(meanShapeDist * meanShapeDist) / (2f * 0.28f * 0.28f)).coerceIn(0f, 1f)

            // 3. Sequence & inflection coverage score + missed-key guard.
            val sequenceScore = computeSequenceAndProximityScore(
                visitedChars = path.visitedChars,
                inflectionChars = path.inflectionChars,
                gesturePoints = path.resampledPoints,
                candidate = cand,
            )

            // 4. Frequency + personal dictionary + accepted swipe boost.
            val acceptBoost = repository.getAcceptanceBoost(cand.word, cand.languageTag)
            val personalBoost = if (cand.isPersonal) 0.08f else 0f
            val freqScore = (cand.normalizedFrequency + acceptBoost + personalBoost).coerceIn(0f, 1f)

            // 5. Local next-word context bonus.
            val contextScore = if (cand.word.lowercase() in contextPredictions) 1f else 0f

            val weighted = (
                weights.location * locationScore +
                    weights.shape * shapeScore +
                    weights.sequence * sequenceScore +
                    weights.frequency * freqScore +
                    weights.context * contextScore
                ).coerceIn(0f, 1f)

            scored.add(
                SwipeCandidate(
                    word = cand.word,
                    rawKeySequence = cand.rawKeySequence,
                    languageTag = cand.languageTag,
                    languageMode = cand.languageMode,
                    score = weighted,
                    confidence = weighted,
                    locationScore = locationScore,
                    shapeScore = shapeScore,
                    sequenceScore = sequenceScore,
                    frequencyScore = freqScore,
                    isLowConfidence = weighted < config.minConfidenceThreshold,
                    isExperimental = cand.isExperimental,
                ),
            )
        }

        // Deduplicate by lowercase (English) or exact normalized word (Sinhala), keeping highest score.
        val deduped = LinkedHashMap<String, SwipeCandidate>(scored.size)
        scored.sortByDescending { it.score }
        for (item in scored) {
            val key = if (item.languageTag == "en") item.word.lowercase() else item.word
            if (!deduped.containsKey(key)) {
                deduped[key] = item
            }
        }

        val limited = deduped.values.take(config.candidateCount.coerceIn(1, 5))
        if (limited.isEmpty()) return emptyList()

        // Adjust top candidate confidence slightly using margin over #2 for clearer UI signaling.
        val margin = if (limited.size >= 2) (limited[0].score - limited[1].score).coerceAtLeast(0f) else 0.15f
        return limited.mapIndexed { idx, candidate ->
            val adjustedConfidence = if (idx == 0) {
                (candidate.score + margin * 0.35f).coerceIn(0f, 1f)
            } else {
                candidate.score.coerceIn(0f, 1f)
            }
            candidate.copy(
                confidence = adjustedConfidence,
                isLowConfidence = candidate.score < config.minConfidenceThreshold,
            )
        }
    }

    private fun bandedDtwMeanDistance(
        a: List<NormalizedPoint>,
        b: List<NormalizedPoint>,
        band: Int,
    ): Float {
        val n = a.size
        val m = b.size
        val inf = 1e9f
        var prev = FloatArray(m + 1) { inf }
        var curr = FloatArray(m + 1) { inf }
        prev[0] = 0f

        for (i in 1..n) {
            curr.fill(inf)
            val jStart = maxOf(1, i - band)
            val jEnd = minOf(m, i + band)
            val ai = a[i - 1]
            for (j in jStart..jEnd) {
                val cost = pointDist(ai, b[j - 1])
                val minPrev = minOf(prev[j], minOf(curr[j - 1], prev[j - 1]))
                curr[j] = cost + minPrev
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[m] / maxOf(n, m).toFloat()
    }

    private fun meanPairwiseDistance(
        a: List<NormalizedPoint>,
        b: List<NormalizedPoint>,
    ): Float {
        val count = minOf(a.size, b.size)
        if (count == 0) return 1f
        var sum = 0f
        for (i in 0 until count) {
            sum += pointDist(a[i], b[i])
        }
        return sum / count
    }

    private fun computeSequenceAndProximityScore(
        visitedChars: List<String>,
        inflectionChars: List<String>,
        gesturePoints: List<NormalizedPoint>,
        candidate: RawSwipeCandidate,
    ): Float {
        val target = candidate.dedupedTokens
        if (target.isEmpty() || visitedChars.isEmpty()) return 0f

        // 1. Ordered subsequence match ratio against visited keys.
        var vIdx = 0
        var matched = 0
        for (token in target) {
            var foundAt = -1
            for (k in vIdx until visitedChars.size) {
                if (visitedChars[k] == token) {
                    foundAt = k
                    break
                }
            }
            if (foundAt >= 0) {
                matched++
                vIdx = foundAt + 1
            }
        }
        val orderedRatio = matched.toFloat() / target.size.toFloat()

        // 2. Inflection coverage: did the word contain keys where user clearly turned/paused?
        val inflectionHits = if (inflectionChars.isEmpty()) {
            0.5f
        } else {
            val targetSet = candidate.keyTokens.toSet()
            var hits = 0
            for (inf in inflectionChars) {
                if (inf in targetSet) hits++
            }
            hits.toFloat() / inflectionChars.size.toFloat()
        }

        // 3. Geometric coverage penalty if any required key center is far from the whole trail.
        var maxMissDist = 0f
        var missedCount = 0
        for (center in candidate.keyCentersInKeyUnits) {
            var minDist = Float.POSITIVE_INFINITY
            for (pt in gesturePoints) {
                val d = pointDist(pt, center)
                if (d < minDist) minDist = d
            }
            if (minDist > maxMissDist) maxMissDist = minDist
            if (minDist > 1.75f) missedCount++
        }
        val missPenalty = (missedCount * 0.14f + (maxMissDist - 1.5f).coerceAtLeast(0f) * 0.10f)
            .coerceIn(0f, 0.55f)

        // 4. Mild bonus when visited start/end exactly match target start/end.
        val endBonus = (if (visitedChars.first() == target.first()) 0.06f else 0f) +
            (if (visitedChars.last() == target.last()) 0.06f else 0f)

        // 5. Length sanity penalty for extreme over/under-length mismatch.
        val lenDiff = abs(target.size - visitedChars.size)
        val lenPenalty = if (lenDiff > 3) ((lenDiff - 3) * 0.05f).coerceAtMost(0.20f) else 0f

        return (orderedRatio * 0.60f + inflectionHits * 0.40f + endBonus - missPenalty - lenPenalty)
            .coerceIn(0f, 1f)
    }

    private fun pointDist(a: NormalizedPoint, b: NormalizedPoint): Float =
        hypot(a.x - b.x, a.y - b.y)
}
