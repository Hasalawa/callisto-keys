package com.callisto.keys.core.language.dictionary

import com.callisto.keys.core.language.model.SinhalaDictionaryEntry

/**
 * Verified initial offline Sinhala seed dataset.
 *
 * Keep this list curated and accurate; do not bloat with synthetic entries.
 */
object SinhalaSeedDictionary {

    const val DICTIONARY_VERSION: Int = 1

    val entries: List<SinhalaDictionaryEntry> = listOf(
        // Required core phrases & greetings
        SinhalaDictionaryEntry(latinInput = "amma", sinhalaWord = "\u0D85\u0DB8\u0DCA\u0DB8\u0DCF", frequency = 1000), // අම්මා
        SinhalaDictionaryEntry(latinInput = "ammaa", sinhalaWord = "\u0D85\u0DB8\u0DCA\u0DB8\u0DCF", frequency = 950),
        SinhalaDictionaryEntry(latinInput = "thaththa", sinhalaWord = "\u0DAD\u0DCF\u0DAD\u0DCA\u0DAD\u0DCF", frequency = 920), // තාත්තා
        SinhalaDictionaryEntry(latinInput = "api", sinhalaWord = "\u0D85\u0DB4\u0DD2", frequency = 980), // අපි
        SinhalaDictionaryEntry(latinInput = "mama", sinhalaWord = "\u0DB8\u0DB8", frequency = 995), // මම
        SinhalaDictionaryEntry(latinInput = "oya", sinhalaWord = "\u0D94\u0DBA\u0DCF", frequency = 960), // ඔයා
        SinhalaDictionaryEntry(latinInput = "oyata", sinhalaWord = "\u0D94\u0DBA\u0DCF\u0DA7", frequency = 940), // ඔයාට
        SinhalaDictionaryEntry(latinInput = "oyage", sinhalaWord = "\u0D94\u0DBA\u0DCF\u0D9C\u0DD9", frequency = 850), // ඔයාගෙ
        SinhalaDictionaryEntry(latinInput = "kohomada", sinhalaWord = "\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF", frequency = 990), // කොහොමද
        SinhalaDictionaryEntry(latinInput = "sinhala", sinhalaWord = "\u0DC3\u0DD2\u0D82\u0DC4\u0DBD", frequency = 970), // සිංහල
        SinhalaDictionaryEntry(latinInput = "gedara", sinhalaWord = "\u0D9C\u0DD9\u0DAF\u0DBB", frequency = 950), // ගෙදර
        SinhalaDictionaryEntry(latinInput = "hari", sinhalaWord = "\u0DC4\u0DBB\u0DD2", frequency = 975), // හරි
        SinhalaDictionaryEntry(latinInput = "yanawa", sinhalaWord = "\u0DBA\u0DB1\u0DC0\u0DCF", frequency = 940), // යනවා

        // Everyday conversational Sinhala vocabulary
        SinhalaDictionaryEntry(latinInput = "ayubowan", sinhalaWord = "\u0D86\u0DBA\u0DD4\u0DB6\u0DDD\u0DC0\u0DB1\u0DCA", frequency = 930), // ආයුබෝවන්
        SinhalaDictionaryEntry(latinInput = "sthuthi", sinhalaWord = "\u0DC3\u0DCA\u0DAD\u0DD4\u0DAD\u0DD2\u0DBA\u0DD2", frequency = 910), // ස්තුතියි
        SinhalaDictionaryEntry(latinInput = "suba", sinhalaWord = "\u0DC3\u0DD4\u0DB6", frequency = 880), // සුබ
        SinhalaDictionaryEntry(latinInput = "udasanak", sinhalaWord = "\u0D8B\u0DAF\u0DD1\u0DC3\u0DB1\u0D9A\u0DCA", frequency = 840), // උදෑසනක්
        SinhalaDictionaryEntry(latinInput = "rathriyak", sinhalaWord = "\u0DBB\u0DCF\u0DAD\u0DCA\u200D\u0DBB\u0DD2\u0DBA\u0D9A\u0DCA", frequency = 820), // රාත්‍රියක්
        SinhalaDictionaryEntry(latinInput = "dawasa", sinhalaWord = "\u0DAF\u0DC0\u0DC3", frequency = 860), // දවස
        SinhalaDictionaryEntry(latinInput = "ada", sinhalaWord = "\u0D85\u0DAF", frequency = 900), // අද
        SinhalaDictionaryEntry(latinInput = "heta", sinhalaWord = "\u0DC4\u0DD9\u0DA7", frequency = 870), // හෙට
        SinhalaDictionaryEntry(latinInput = "iye", sinhalaWord = "\u0D8A\u0DBA\u0DD9", frequency = 810), // ඊයෙ
        SinhalaDictionaryEntry(latinInput = "ennam", sinhalaWord = "\u0D91\u0DB1\u0DCA\u0DB1\u0DB8\u0DCA", frequency = 850), // එන්නම්
        SinhalaDictionaryEntry(latinInput = "enawa", sinhalaWord = "\u0D91\u0DB1\u0DC0\u0DCF", frequency = 890), // එනවා
        SinhalaDictionaryEntry(latinInput = "inna", sinhalaWord = "\u0D89\u0DB1\u0DCA\u0DB1", frequency = 880), // ඉන්න
        SinhalaDictionaryEntry(latinInput = "innawa", sinhalaWord = "\u0D89\u0DB1\u0DCA\u0DB1\u0DC0\u0DCF", frequency = 915), // ඉන්නවා
        SinhalaDictionaryEntry(latinInput = "karanna", sinhalaWord = "\u0D9A\u0DBB\u0DB1\u0DCA\u0DB1", frequency = 905), // කරන්න
        SinhalaDictionaryEntry(latinInput = "karanawa", sinhalaWord = "\u0D9A\u0DBB\u0DB1\u0DC0\u0DCF", frequency = 895), // කරනවා
        SinhalaDictionaryEntry(latinInput = "kiyanna", sinhalaWord = "\u0D9A\u0DD2\u0DBA\u0DB1\u0DCA\u0DB1", frequency = 885), // කියන්න
        SinhalaDictionaryEntry(latinInput = "balamu", sinhalaWord = "\u0DB6\u0DBD\u0DB8\u0DD4", frequency = 840), // බලමු
        SinhalaDictionaryEntry(latinInput = "honda", sinhalaWord = "\u0DC4\u0DDC\u0DB3", frequency = 910), // හොඳ
        SinhalaDictionaryEntry(latinInput = "hondai", sinhalaWord = "\u0DC4\u0DDC\u0DB3\u0DBA\u0DD2", frequency = 925), // හොඳයි
        SinhalaDictionaryEntry(latinInput = "ow", sinhalaWord = "\u0D94\u0DC0\u0DCA", frequency = 960), // ඔව්
        SinhalaDictionaryEntry(latinInput = "naha", sinhalaWord = "\u0DB1\u0DD0\u0DC4\u0DD0", frequency = 945), // නැහැ
        SinhalaDictionaryEntry(latinInput = "nae", sinhalaWord = "\u0DB1\u0DD1", frequency = 935), // නෑ
        SinhalaDictionaryEntry(latinInput = "mokada", sinhalaWord = "\u0DB8\u0DDC\u0D9A\u0DAF", frequency = 920), // මොකද
        SinhalaDictionaryEntry(latinInput = "koheda", sinhalaWord = "\u0D9A\u0DDC\u0DC4\u0DD9\u0DAF", frequency = 910), // කොහෙද
        SinhalaDictionaryEntry(latinInput = "kawda", sinhalaWord = "\u0D9A\u0DC0\u0DD4\u0DAF", frequency = 860), // කවුද
        SinhalaDictionaryEntry(latinInput = "mehe", sinhalaWord = "\u0DB8\u0DD9\u0DC4\u0DD9", frequency = 830), // මෙහෙ
        SinhalaDictionaryEntry(latinInput = "eka", sinhalaWord = "\u0D91\u0D9A", frequency = 940), // එක
        SinhalaDictionaryEntry(latinInput = "eka", sinhalaWord = "\u0D92\u0D9A", frequency = 890), // ඒක
        SinhalaDictionaryEntry(latinInput = "mata", sinhalaWord = "\u0DB8\u0DA7", frequency = 965), // මට
        SinhalaDictionaryEntry(latinInput = "mage", sinhalaWord = "\u0DB8\u0D9C\u0DD9", frequency = 940), // මගෙ
        SinhalaDictionaryEntry(latinInput = "apita", sinhalaWord = "\u0D85\u0DB4\u0DD2\u0DA7", frequency = 875), // අපිට
        SinhalaDictionaryEntry(latinInput = "apey", sinhalaWord = "\u0D85\u0DB4\u0DDA", frequency = 870), // අපේ
        SinhalaDictionaryEntry(latinInput = "yaluwa", sinhalaWord = "\u0DBA\u0DCF\u0DC5\u0DD4\u0DC0\u0DCF", frequency = 845), // යාළුවා
        SinhalaDictionaryEntry(latinInput = "nangi", sinhalaWord = "\u0DB1\u0D82\u0D9C\u0DD2", frequency = 860), // නංගි
        SinhalaDictionaryEntry(latinInput = "malli", sinhalaWord = "\u0DB8\u0DBD\u0DCA\u0DBD\u0DD2", frequency = 865), // මල්ලි
        SinhalaDictionaryEntry(latinInput = "akka", sinhalaWord = "\u0D85\u0D9A\u0DCA\u0D9A\u0DCF", frequency = 870), // අක්කා
        SinhalaDictionaryEntry(latinInput = "aiya", sinhalaWord = "\u0D85\u0DBA\u0DD2\u0DBA\u0DCF", frequency = 875), // අයියා
        SinhalaDictionaryEntry(latinInput = "lanka", sinhalaWord = "\u0DBD\u0D82\u0D9A\u0DCF", frequency = 900), // ලංකා
        SinhalaDictionaryEntry(latinInput = "sri", sinhalaWord = "\u0DC1\u0DCA\u200D\u0DBB\u0DD3", frequency = 910), // ශ්‍රී
        SinhalaDictionaryEntry(latinInput = "lankawa", sinhalaWord = "\u0DBD\u0D82\u0D9A\u0DCF\u0DC0", frequency = 885), // ලංකාව
        SinhalaDictionaryEntry(latinInput = "wada", sinhalaWord = "\u0DC0\u0DD0\u0DA9", frequency = 890), // වැඩ
        SinhalaDictionaryEntry(latinInput = "wathura", sinhalaWord = "\u0DC0\u0DAD\u0DD4\u0DBB", frequency = 830), // වතුර
        SinhalaDictionaryEntry(latinInput = "kanna", sinhalaWord = "\u0D9A\u0DB1\u0DCA\u0DB1", frequency = 870), // කන්න
        SinhalaDictionaryEntry(latinInput = "bonna", sinhalaWord = "\u0DB6\u0DDC\u0DB1\u0DCA\u0DB1", frequency = 815), // බොන්න
        SinhalaDictionaryEntry(latinInput = "ganna", sinhalaWord = "\u0D9C\u0DB1\u0DCA\u0DB1", frequency = 880), // ගන්න
        SinhalaDictionaryEntry(latinInput = "denna", sinhalaWord = "\u0DAF\u0DD9\u0DB1\u0DCA\u0DB1", frequency = 890), // දෙන්න
        SinhalaDictionaryEntry(latinInput = "puluwan", sinhalaWord = "\u0DB4\u0DD4\u0DC5\u0DD4\u0DC0\u0DB1\u0DCA", frequency = 905), // පුළුවන්
        SinhalaDictionaryEntry(latinInput = "baeha", sinhalaWord = "\u0DB6\u0DD0\u0DC4\u0DD0", frequency = 830), // බැහැ
        SinhalaDictionaryEntry(latinInput = "bae", sinhalaWord = "\u0DB6\u0DD1", frequency = 880), // බෑ
        SinhalaDictionaryEntry(latinInput = "danna", sinhalaWord = "\u0DAF\u0DB1\u0DCA\u0DB1", frequency = 860), // දන්න
        SinhalaDictionaryEntry(latinInput = "dannawa", sinhalaWord = "\u0DAF\u0DB1\u0DCA\u0DB1\u0DC0\u0DCF", frequency = 890), // දන්නවා
        SinhalaDictionaryEntry(latinInput = "tharaha", sinhalaWord = "\u0DAD\u0DBB\u0DC4", frequency = 800), // තරහ
        SinhalaDictionaryEntry(latinInput = "aadare", sinhalaWord = "\u0D86\u0DAF\u0DBB\u0DDA", frequency = 870), // ආදරේ
        SinhalaDictionaryEntry(latinInput = "adarei", sinhalaWord = "\u0D86\u0DAF\u0DBB\u0DD9\u0DBA\u0DD2", frequency = 885), // ආදරෙයි
        SinhalaDictionaryEntry(latinInput = " lassana", sinhalaWord = "\u0DBD\u0DC3\u0DCA\u0DC3\u0DB1", frequency = 850).let {
            it.copy(latinInput = it.latinInput.trim())
        }, // ලස්සන
        SinhalaDictionaryEntry(latinInput = "potha", sinhalaWord = "\u0DB4\u0DDC\u0DAD", frequency = 820), // පොත
        SinhalaDictionaryEntry(latinInput = "pasala", sinhalaWord = "\u0DB4\u0DCF\u0DC3\u0DBD", frequency = 810), // පාසල
        SinhalaDictionaryEntry(latinInput = "rathriya", sinhalaWord = "\u0DBB\u0DCF\u0DAD\u0DCA\u200D\u0DBB\u0DD2\u0DBA", frequency = 805), // රාත්‍රිය
        SinhalaDictionaryEntry(latinInput = "krama", sinhalaWord = "\u0D9A\u0DCA\u200D\u0DBB\u0DB8", frequency = 795), // ක්‍රම
        SinhalaDictionaryEntry(latinInput = "prashna", sinhalaWord = "\u0DB4\u0DCA\u200D\u0DBB\u0DC1\u0DCA\u0DB1", frequency = 840), // ප්‍රශ්න
        SinhalaDictionaryEntry(latinInput = "widya", sinhalaWord = "\u0DC0\u0DD2\u0DAF\u0DCA\u200D\u0DBA\u0DCF", frequency = 790), // විද්‍යා
        SinhalaDictionaryEntry(latinInput = "satya", sinhalaWord = "\u0DC3\u0DAD\u0DCA\u200D\u0DBA", frequency = 785), // සත්‍ය
    )
}
