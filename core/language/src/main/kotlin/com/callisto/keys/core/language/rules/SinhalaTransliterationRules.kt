package com.callisto.keys.core.language.rules

import com.callisto.keys.core.language.model.TransliterationRule

/**
 * Deterministic rule table for Singlish (Latin phonetic) -> Sinhala Unicode transliteration.
 *
 * New rules can be added directly to the vowel/consonant rule lists without modifying
 * UI components or input service code. Tokens are matched using longest-valid-match first.
 */
object SinhalaTransliterationRules {

    const val AL_LAKUNA = "\u0DCA"
    const val ZWJ = "\u200D"
    const val RA_LETTER = "\u0DBB"
    const val ANUSVARA = "\u0D82"
    const val RAKARANSAYA_SUFFIX = "\u0DCA\u200D\u0DBB"

    /**
     * Standalone vowel rules used at word start or immediately after another vowel.
     */
    val independentVowels: List<TransliterationRule> = listOf(
        TransliterationRule("aeae", "\u0D88"), // ඈ
        TransliterationRule("Aae", "\u0D88"),  // ඈ
        TransliterationRule("aae", "\u0D88"),  // ඈ
        TransliterationRule("aee", "\u0D88"),  // ඈ
        TransliterationRule("qaa", "\u0D88"),  // ඈ
        TransliterationRule("Ruu", "\u0D8E"),  // ඎ
        TransliterationRule("ae", "\u0D87"),   // ඇ
        TransliterationRule("AE", "\u0D88"),   // ඈ
        TransliterationRule("qa", "\u0D87"),   // ඇ
        TransliterationRule("aa", "\u0D86"),   // ආ
        TransliterationRule("ii", "\u0D8A"),   // ඊ
        TransliterationRule("ie", "\u0D8A"),   // ඊ
        TransliterationRule("ee", "\u0D92", listOf("\u0D8A")), // ඒ / ඊ
        TransliterationRule("uu", "\u0D8C"),   // ඌ
        TransliterationRule("oo", "\u0D95", listOf("\u0D8C")), // ඕ / ඌ
        TransliterationRule("ai", "\u0D93"),   // ඓ
        TransliterationRule("ei", "\u0D93"),   // ඓ
        TransliterationRule("au", "\u0D96"),   // ඖ
        TransliterationRule("ou", "\u0D96"),   // ඖ
        TransliterationRule("Ru", "\u0D8D"),   // ඍ
        TransliterationRule("A", "\u0D86"),    // ආ
        TransliterationRule("I", "\u0D8A"),    // ඊ
        TransliterationRule("E", "\u0D92"),    // ඒ
        TransliterationRule("U", "\u0D8C"),    // ඌ
        TransliterationRule("O", "\u0D95"),    // ඕ
        TransliterationRule("a", "\u0D85"),    // අ
        TransliterationRule("i", "\u0D89"),    // ඉ
        TransliterationRule("u", "\u0D8B"),    // උ
        TransliterationRule("e", "\u0D91"),    // එ
        TransliterationRule("o", "\u0D94"),    // ඔ
    ).sortedByDescending { it.latinPattern.length }

    /**
     * Dependent vowel signs (pillam) applied immediately after a consonant.
     * Empty string represents the inherent 'a' vowel on Sinhala consonants.
     */
    val dependentVowels: List<TransliterationRule> = listOf(
        TransliterationRule("aeae", "\u0DD1"), // ෑ
        TransliterationRule("Aae", "\u0DD1"),  // ෑ
        TransliterationRule("aae", "\u0DD1"),  // ෑ
        TransliterationRule("aee", "\u0DD1"),  // ෑ
        TransliterationRule("qaa", "\u0DD1"),  // ෑ
        TransliterationRule("Ruu", "\u0DF2"),  // ෲ
        TransliterationRule("ae", "\u0DD0"),   // ැ
        TransliterationRule("AE", "\u0DD1"),   // ෑ
        TransliterationRule("qa", "\u0DD0"),   // ැ
        TransliterationRule("aa", "\u0DCF"),   // ා
        TransliterationRule("ii", "\u0DD3"),   // ී
        TransliterationRule("ie", "\u0DD3"),   // ී
        TransliterationRule("ee", "\u0DDA", listOf("\u0DD3")), // ේ / ී
        TransliterationRule("uu", "\u0DD6"),   // ූ
        TransliterationRule("oo", "\u0DDD", listOf("\u0DD6")), // ෝ / ූ
        TransliterationRule("ai", "\u0DDB"),   // ෛ
        TransliterationRule("ei", "\u0DDB"),   // ෛ
        TransliterationRule("au", "\u0DDE"),   // ෞ
        TransliterationRule("ou", "\u0DDE"),   // ෞ
        TransliterationRule("Ru", "\u0DD8"),   // ෘ
        TransliterationRule("A", "\u0DCF"),    // ා
        TransliterationRule("I", "\u0DD3"),    // ී
        TransliterationRule("E", "\u0DDA"),    // ේ
        TransliterationRule("U", "\u0DD6"),    // ූ
        TransliterationRule("O", "\u0DDD"),    // ෝ
        TransliterationRule("a", "", listOf("\u0DCF")), // inherent 'a', alternate 'ා'
        TransliterationRule("i", "\u0DD2"),    // ි
        TransliterationRule("u", "\u0DD4"),    // ු
        TransliterationRule("e", "\u0DD9"),    // ෙ
        TransliterationRule("o", "\u0DDC"),    // ො
    ).sortedByDescending { it.latinPattern.length }

    /**
     * Consonants and word-internal nasal-plus-consonant ligatures.
     * Note: `nh` internally emits Anusvara + හ (e.g. sinhala -> සිංහල),
     * and `ng` internally emits Anusvara + ග as primary (e.g. nangi -> නංගි) with න්ග / ඟ alternatives.
     */
    val consonants: List<TransliterationRule> = listOf(
        TransliterationRule("nh", "\u0D82\u0DC4", listOf("\u0DB1\u0DCA\u0DC4"), requiresWordInternalPosition = true), // ංහ
        TransliterationRule("ng", "\u0D82\u0D9C", listOf("\u0D9F", "\u0DB1\u0DCA\u0D9C"), requiresWordInternalPosition = true), // ංග / ඟ / න්ග
        TransliterationRule("nG", "\u0D9F"),   // ඟ
        TransliterationRule("nD", "\u0DAC"),   // ඬ
        TransliterationRule("nJ", "\u0DA6"),   // ඦ
        TransliterationRule("sh", "\u0DC1", listOf("\u0DC2")), // ශ / ෂ
        TransliterationRule("Sh", "\u0DC2"),   // ෂ
        TransliterationRule("ch", "\u0DA0"),   // ච
        TransliterationRule("Ch", "\u0DA1"),   // ඡ
        TransliterationRule("th", "\u0DAD", listOf("\u0DAE")), // ත / ථ
        TransliterationRule("Th", "\u0DAE"),   // ථ
        TransliterationRule("dh", "\u0DAF", listOf("\u0DB0")), // ද / ධ
        TransliterationRule("Dh", "\u0DB0"),   // ධ
        TransliterationRule("kh", "\u0D9B"),   // ඛ
        TransliterationRule("gh", "\u0D9D"),   // ඝ
        TransliterationRule("jh", "\u0DA3"),   // ඣ
        TransliterationRule("ph", "\u0DB5", listOf("\u0DC6")), // ඵ / ෆ
        TransliterationRule("bh", "\u0DB7"),   // භ
        TransliterationRule("gn", "\u0DA4"),   // ඤ
        TransliterationRule("Gn", "\u0DA5"),   // ඥ
        TransliterationRule("k", "\u0D9A", listOf("\u0D9B")), // ක / ඛ
        TransliterationRule("K", "\u0D9B"),    // ඛ
        TransliterationRule("g", "\u0D9C", listOf("\u0D9D")), // ග / ඝ
        TransliterationRule("G", "\u0D9D"),    // ඝ
        TransliterationRule("c", "\u0DA0"),    // ච
        TransliterationRule("C", "\u0DA1"),    // ඡ
        TransliterationRule("j", "\u0DA2"),    // ජ
        TransliterationRule("J", "\u0DA3"),    // ඣ
        TransliterationRule("t", "\u0DA7", listOf("\u0DAD")), // ට / ත
        TransliterationRule("T", "\u0DA8"),    // ඨ
        TransliterationRule("d", "\u0DAF", listOf("\u0DA9")), // ද / ඩ
        TransliterationRule("D", "\u0DA9", listOf("\u0DAA")), // ඩ / ඪ
        TransliterationRule("N", "\u0DAB"),    // ණ
        TransliterationRule("n", "\u0DB1", listOf("\u0DAB")), // න / ණ
        TransliterationRule("p", "\u0DB4"),    // ප
        TransliterationRule("P", "\u0DB5"),    // ඵ
        TransliterationRule("b", "\u0DB6"),    // බ
        TransliterationRule("B", "\u0DB7"),    // භ
        TransliterationRule("m", "\u0DB8"),    // ම
        TransliterationRule("M", "\u0DB9"),    // ඹ
        TransliterationRule("y", "\u0DBA"),    // ය
        TransliterationRule("r", "\u0DBB"),    // ර
        TransliterationRule("l", "\u0DBD", listOf("\u0DC5")), // ල / ළ
        TransliterationRule("L", "\u0DC5"),    // ළ
        TransliterationRule("w", "\u0DC0"),    // ව
        TransliterationRule("v", "\u0DC0"),    // ව
        TransliterationRule("S", "\u0DC2"),    // ෂ
        TransliterationRule("s", "\u0DC3", listOf("\u0DC1")), // ස / ශ
        TransliterationRule("h", "\u0DC4"),    // හ
        TransliterationRule("f", "\u0DC6"),    // ෆ
        TransliterationRule("z", "\u0DB3"),    // ඳ (sanyaka da)
    ).sortedByDescending { it.latinPattern.length }

    /**
     * Standalone modifier letters such as Anusvara (x -> ං) and Visarga (H -> ඃ).
     */
    val standaloneModifiers: Map<Char, String> = mapOf(
        'x' to "\u0D82", // ං
        'X' to "\u0D9E", // ඞ
        'H' to "\u0D83", // ඃ
    )

    /**
     * Consonant bases that form Rakaransaya (C + ් + ZWJ + ර) when followed directly by `r` + vowel.
     */
    val rakaransayaEligibleBases: Set<String> = setOf(
        "\u0D9A", // ක
        "\u0D9C", // ග
        "\u0DA7", // ට
        "\u0DA9", // ඩ
        "\u0DAD", // ත
        "\u0DAF", // ද
        "\u0DB4", // ප
        "\u0DB6", // බ
        "\u0DC1", // ශ
        "\u0DC3", // ස
    )

    /**
     * Latin patterns recognized as pure vowels for checking Rakaransaya applicability.
     */
    fun startsWithVowelToken(input: String, index: Int): Boolean {
        if (index >= input.length) return false
        return independentVowels.any { rule ->
            input.regionMatches(index, rule.latinPattern, 0, rule.latinPattern.length)
        }
    }
}
