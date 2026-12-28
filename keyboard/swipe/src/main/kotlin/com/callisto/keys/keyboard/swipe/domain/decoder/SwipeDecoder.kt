package com.callisto.keys.keyboard.swipe.domain.decoder

import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.model.TransliterationContext
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeCandidate
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.model.SwipeRejectionReason
import java.util.LinkedHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decodes a normalized [GesturePath] into ranked offline word candidates.
 */
interface SwipeDecoder {
    fun decode(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        textBeforeCursor: String = "",
        isSensitiveField: Boolean = false,
    ): GestureResult

    fun clearCache()
}

/**
 * Default offline swipe decoder supporting English (stable) plus opt-in experimental
 * Sinhala Phonetic and Sinhala Direct decoding with bounded LRU caching.
 */
@Singleton
class DefaultSwipeDecoder @Inject constructor(
    private val candidateGenerator: CandidateGenerator,
    private val candidateRanker: CandidateRanker,
    private val transliterationEngine: TransliterationEngine,
) : SwipeDecoder {

    private val cacheLock = Any()
    private val lruCache = object : LinkedHashMap<String, List<SwipeCandidate>>(CACHE_CAPACITY, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<SwipeCandidate>>?): Boolean =
            size > CACHE_CAPACITY
    }

    override fun decode(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        textBeforeCursor: String,
        isSensitiveField: Boolean,
    ): GestureResult {
        val startNs = System.nanoTime()

        if (isSensitiveField) {
            return GestureResult.Rejected(SwipeRejectionReason.SENSITIVE_FIELD)
        }
        if (!config.enabled) {
            return GestureResult.Rejected(SwipeRejectionReason.DISABLED)
        }
        if (geometry.mode != KeyboardMode.ALPHABET) {
            return GestureResult.Rejected(SwipeRejectionReason.UNSUPPORTED_MODE)
        }
        if (path.visitedChars.distinct().size < 2) {
            return GestureResult.Rejected(SwipeRejectionReason.TOO_FEW_KEYS)
        }

        val languageEnabled = when (geometry.languageMode) {
            LanguageMode.ENGLISH -> config.englishEnabled
            LanguageMode.SINHALA_PHONETIC,
            LanguageMode.SINHALA_DIRECT,
            -> config.sinhalaExperimentalEnabled
        }
        if (!languageEnabled) {
            return GestureResult.Rejected(SwipeRejectionReason.DISABLED)
        }

        val cacheKey = buildCacheKey(path, geometry, config, textBeforeCursor)
        synchronized(cacheLock) {
            lruCache[cacheKey]?.let { cached ->
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                return if (cached.isEmpty()) {
                    GestureResult.Rejected(SwipeRejectionReason.LOW_CONFIDENCE)
                } else {
                    GestureResult.Recognized(
                        candidates = cached,
                        isLowConfidence = cached.first().isLowConfidence,
                        fromCache = true,
                        decodeTimeMs = elapsedMs,
                    )
                }
            }
        }

        val ranked = when (geometry.languageMode) {
            LanguageMode.ENGLISH -> {
                val raw = candidateGenerator.generateEnglish(path, geometry, config)
                candidateRanker.rank(path, raw, config, textBeforeCursor, LanguageMode.ENGLISH)
            }

            LanguageMode.SINHALA_PHONETIC -> decodeSinhalaPhonetic(path, geometry, config, textBeforeCursor)

            LanguageMode.SINHALA_DIRECT -> {
                val raw = candidateGenerator.generateSinhalaDirect(path, geometry, config)
                candidateRanker.rank(path, raw, config, textBeforeCursor, LanguageMode.SINHALA_DIRECT)
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        if (ranked.isEmpty()) {
            return GestureResult.Rejected(SwipeRejectionReason.LOW_CONFIDENCE)
        }

        if (ranked.first().score < config.minRejectThreshold) {
            synchronized(cacheLock) {
                lruCache[cacheKey] = emptyList()
            }
            return GestureResult.Rejected(SwipeRejectionReason.LOW_CONFIDENCE)
        }

        synchronized(cacheLock) {
            lruCache[cacheKey] = ranked
        }
        return GestureResult.Recognized(
            candidates = ranked,
            isLowConfidence = ranked.first().isLowConfidence,
            fromCache = false,
            decodeTimeMs = elapsedMs,
        )
    }

    private fun decodeSinhalaPhonetic(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        textBeforeCursor: String,
    ): List<SwipeCandidate> {
        val rawSinhala = candidateGenerator.generateSinhalaPhonetic(path, geometry, config)
        val rankedSinhala = candidateRanker.rank(
            path = path,
            candidates = rawSinhala,
            config = config,
            textBeforeCursor = textBeforeCursor,
            languageMode = LanguageMode.SINHALA_PHONETIC,
        ).toMutableList()

        // If the top phonetic match has a Latin sequence, enrich with transliteration rule variant when distinct.
        val top = rankedSinhala.firstOrNull()
        if (top != null && rankedSinhala.size < config.candidateCount) {
            val translit = transliterationEngine.transliterate(
                latinInput = top.rawKeySequence,
                context = TransliterationContext(
                    languageMode = LanguageMode.SINHALA_PHONETIC,
                    suggestionsEnabled = true,
                    preferDictionaryMatch = true,
                ),
            )
            if (translit.ruleOutput.isNotEmpty() && rankedSinhala.none { it.word == translit.ruleOutput }) {
                rankedSinhala.add(
                    top.copy(
                        word = translit.ruleOutput,
                        score = (top.score - 0.04f).coerceAtLeast(0f),
                        confidence = (top.confidence - 0.04f).coerceAtLeast(0f),
                    ),
                )
            }
        }

        // Allow strong English matches as secondary alternatives for mixed Sinhala-English typing.
        if (config.englishEnabled && rankedSinhala.size < config.candidateCount) {
            val rawEnglish = candidateGenerator.generateEnglish(path, geometry, config, maxCandidates = 40)
            val topEnglish = candidateRanker.rank(
                path = path,
                candidates = rawEnglish,
                config = config,
                textBeforeCursor = textBeforeCursor,
                languageMode = LanguageMode.ENGLISH,
            ).firstOrNull()
            if (topEnglish != null && topEnglish.score >= 0.72f && rankedSinhala.none { it.word.equals(topEnglish.word, true) }) {
                rankedSinhala.add(topEnglish.copy(score = topEnglish.score * 0.92f))
            }
        }

        return rankedSinhala.take(config.candidateCount.coerceIn(1, 5))
    }

    private fun buildCacheKey(
        path: GesturePath,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        textBeforeCursor: String,
    ): String {
        val compactKeys = path.visitedChars.joinToString("")
        val distBucket = (path.totalDistancePx / geometry.keyUnitPx.coerceAtLeast(1f) * 2f).toInt()
        val tailCtx = if (textBeforeCursor.length > 16) textBeforeCursor.takeLast(16) else textBeforeCursor
        return "${geometry.geometrySignature}|${config.sensitivity.ordinal}|${config.candidateCount}|$compactKeys|$distBucket|$tailCtx"
    }

    override fun clearCache() {
        synchronized(cacheLock) {
            lruCache.clear()
        }
    }

    companion object {
        private const val CACHE_CAPACITY = 64
    }
}
