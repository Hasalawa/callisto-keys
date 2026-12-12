package com.callisto.keys.core.ai

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.AutocorrectionEngine
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.LanguageMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AutocorrectionEngineTest {

    private lateinit var personalDict: InMemoryPersonalDictionaryRepository
    private lateinit var engine: AutocorrectionEngine
    private val contextBuilder = ContextBuilder()
    private val policy = AIPrivacyPolicy()

    @Before
    fun setup() {
        personalDict = InMemoryPersonalDictionaryRepository()
        engine = AutocorrectionEngine(
            englishDictionary = EnglishSeedDictionary(),
            sinhalaDictionary = InMemorySinhalaDictionaryRepository(),
            personalDictionary = personalDict,
            normalizationService = SinhalaNormalizationService(),
            contextBuilder = contextBuilder,
            privacyManager = AIPrivacyManager(),
        )
    }

    @Test
    fun detectsCommonSpellingMistakeHellpToHelloAndRepeatedLetters() {
        val ctx = contextBuilder.build("hellp", "hellp", languageMode = LanguageMode.ENGLISH)
        val suggestions = engine.suggestCorrections("hellp", ctx, AutocorrectionLevel.CONSERVATIVE, policy)
        assertTrue("Expected hello for hellp", suggestions.any { it.text == "hello" })

        val repeatCtx = contextBuilder.build("hellooo", "hellooo", languageMode = LanguageMode.ENGLISH)
        val repeatFixes = engine.suggestCorrections("hellooo", repeatCtx, AutocorrectionLevel.BALANCED, policy)
        assertTrue(repeatFixes.any { it.text == "hello" })
    }

    @Test
    fun conservativeModeSuggestsWithoutAutoApplyingWhileBalancedAutoApplies() {
        val ctx = contextBuilder.build("teh", "teh", languageMode = LanguageMode.ENGLISH)

        val offDecision = engine.evaluateBoundaryAutocorrect("teh", ctx, AutocorrectionLevel.OFF, policy)
        assertFalse(offDecision.shouldAutoApply)

        val conservativeDecision = engine.evaluateBoundaryAutocorrect("teh", ctx, AutocorrectionLevel.CONSERVATIVE, policy)
        assertFalse(conservativeDecision.shouldAutoApply)

        val balancedDecision = engine.evaluateBoundaryAutocorrect("teh", ctx, AutocorrectionLevel.BALANCED, policy)
        assertTrue(balancedDecision.shouldAutoApply)
        assertEquals("the", balancedDecision.replacement?.text)
    }

    @Test
    fun preservesValidDictionaryWordsProperNounsAndPersonalVocabulary() = runTest {
        val validCtx = contextBuilder.build("hello", "hello", languageMode = LanguageMode.ENGLISH)
        assertTrue(engine.suggestCorrections("hello", validCtx, AutocorrectionLevel.BALANCED, policy).isEmpty())

        val nounCtx = contextBuilder.build("Meet Saman", "Saman", languageMode = LanguageMode.ENGLISH)
        assertFalse(engine.evaluateBoundaryAutocorrect("Saman", nounCtx, AutocorrectionLevel.BALANCED, policy).shouldAutoApply)

        personalDict.addWord("Callistox", "en")
        val personalCtx = contextBuilder.build("callistox", "callistox", languageMode = LanguageMode.ENGLISH)
        assertTrue(engine.suggestCorrections("callistox", personalCtx, AutocorrectionLevel.BALANCED, policy).isEmpty())
    }
}
