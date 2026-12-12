package com.callisto.keys.core.ai

import com.callisto.keys.core.ai.engine.GrammarCorrectionEngine
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.domain.model.LanguageMode
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarAndRewriteEngineTest {

    private val engine = GrammarCorrectionEngine(AIPrivacyManager())
    private val policy = AIPrivacyPolicy()

    @Test
    fun fixesEnglishGrammarAndToneStyles() {
        val grammar = engine.improveSentence("I am go", RewriteStyle.GRAMMAR_FIX, LanguageMode.ENGLISH, policy)
        assertTrue(grammar.any { it.text == "I am going" })

        val pro = engine.improveSentence("hi, thanks for the help", RewriteStyle.PROFESSIONAL, LanguageMode.ENGLISH, policy)
        assertTrue(pro.any { it.text.contains("Hello") && it.text.contains("Thank you") })

        val short = engine.improveSentence(
            "In order to finish on time",
            RewriteStyle.SHORTER,
            LanguageMode.ENGLISH,
            policy,
        )
        assertTrue(short.any { it.text == "To finish on time" })
    }

    @Test
    fun doesNotFabricateOfflineSinhalaGrammarRewrites() {
        val sinhala = engine.improveSentence(
            "මම ගෙදර යනවා",
            RewriteStyle.GRAMMAR_FIX,
            LanguageMode.SINHALA_DIRECT,
            policy,
        )
        assertTrue(sinhala.isEmpty())
    }
}
