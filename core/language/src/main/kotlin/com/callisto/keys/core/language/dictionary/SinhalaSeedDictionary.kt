package com.callisto.keys.core.language.dictionary

import com.callisto.keys.core.language.model.SinhalaDictionaryEntry

/**
 * Verified initial offline Sinhala seed dataset.
 *
 * Keep this list curated and accurate; do not bloat with synthetic entries.
 */
object SinhalaSeedDictionary {

    const val DICTIONARY_VERSION: Int = 2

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

        // High-frequency conversational Singlish & messaging vocabulary
        SinhalaDictionaryEntry(latinInput = "kohomda", sinhalaWord = "\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF", frequency = 945), // කොහොමද
        SinhalaDictionaryEntry(latinInput = "dan", sinhalaWord = "\u0DAF\u0DD0\u0DB1\u0DCA", frequency = 960), // දැන්
        SinhalaDictionaryEntry(latinInput = "meka", sinhalaWord = "\u0DB8\u0DDA\u0D9A", frequency = 950), // මේක
        SinhalaDictionaryEntry(latinInput = "ekak", sinhalaWord = "\u0D91\u0D9A\u0D9A\u0DCA", frequency = 930), // එකක්
        SinhalaDictionaryEntry(latinInput = "ekath", sinhalaWord = "\u0D92\u0D9A\u0DAD\u0DCA", frequency = 895), // ඒකත්
        SinhalaDictionaryEntry(latinInput = "thiyenawa", sinhalaWord = "\u0DAD\u0DD2\u0DBA\u0DD9\u0DB1\u0DC0\u0DCF", frequency = 945), // තියෙනවා
        SinhalaDictionaryEntry(latinInput = "tiyenawa", sinhalaWord = "\u0DAD\u0DD2\u0DBA\u0DD9\u0DB1\u0DC0\u0DCF", frequency = 920), // තියෙනවා
        SinhalaDictionaryEntry(latinInput = "enne", sinhalaWord = "\u0D91\u0DB1\u0DCA\u0DB1\u0DDA", frequency = 915), // එන්නේ
        SinhalaDictionaryEntry(latinInput = "na", sinhalaWord = "\u0DB1\u0DD1", frequency = 950), // නෑ
        SinhalaDictionaryEntry(latinInput = "ne", sinhalaWord = "\u0DB1\u0DDA", frequency = 915), // නේ
        SinhalaDictionaryEntry(latinInput = "nane", sinhalaWord = "\u0DB1\u0DD1\u0DB1\u0DDA", frequency = 880), // නෑනේ
        SinhalaDictionaryEntry(latinInput = "yanna", sinhalaWord = "\u0DBA\u0DB1\u0DCA\u0DB1", frequency = 925), // යන්න
        SinhalaDictionaryEntry(latinInput = "enna", sinhalaWord = "\u0D91\u0DB1\u0DCA\u0DB1", frequency = 920), // එන්න
        SinhalaDictionaryEntry(latinInput = "balanna", sinhalaWord = "\u0DB6\u0DBD\u0DB1\u0DCA\u0DB1", frequency = 895), // බලන්න
        SinhalaDictionaryEntry(latinInput = "hadanna", sinhalaWord = "\u0DC4\u0DAF\u0DB1\u0DCA\u0DB1", frequency = 885), // හදන්න
        SinhalaDictionaryEntry(latinInput = "hadamu", sinhalaWord = "\u0DC4\u0DAF\u0DB8\u0DD4", frequency = 860), // හදමු
        SinhalaDictionaryEntry(latinInput = "karamuda", sinhalaWord = "\u0D9A\u0DBB\u0DB8\u0DD4\u0DAF", frequency = 875), // කරමුද
        SinhalaDictionaryEntry(latinInput = "krmuda", sinhalaWord = "\u0D9A\u0DBB\u0DB8\u0DD4\u0DAF", frequency = 855), // කරමුද
        SinhalaDictionaryEntry(latinInput = "karaddi", sinhalaWord = "\u0D9A\u0DBB\u0DAF\u0DCA\u0DAF\u0DD2", frequency = 850), // කරද්දි
        SinhalaDictionaryEntry(latinInput = "krddi", sinhalaWord = "\u0D9A\u0DBB\u0DAF\u0DCA\u0DAF\u0DD2", frequency = 835), // කරද්දි
        SinhalaDictionaryEntry(latinInput = "wadak", sinhalaWord = "\u0DC0\u0DD0\u0DA9\u0D9A\u0DCA", frequency = 880), // වැඩක්
        SinhalaDictionaryEntry(latinInput = "hariyata", sinhalaWord = "\u0DC4\u0DBB\u0DD2\u0DBA\u0DA7", frequency = 910), // හරියට
        SinhalaDictionaryEntry(latinInput = "puluvan", sinhalaWord = "\u0DB4\u0DD4\u0DC5\u0DD4\u0DC0\u0DB1\u0DCA", frequency = 875), // පුළුවන්
        SinhalaDictionaryEntry(latinInput = "puluwanda", sinhalaWord = "\u0DB4\u0DD4\u0DC5\u0DD4\u0DC0\u0DB1\u0DCA\u0DAF", frequency = 895), // පුළුවන්ද
        SinhalaDictionaryEntry(latinInput = "nathnam", sinhalaWord = "\u0DB1\u0DD0\u0DAD\u0DCA\u0DB1\u0DB8\u0DCA", frequency = 890), // නැත්නම්
        SinhalaDictionaryEntry(latinInput = "witharai", sinhalaWord = "\u0DC0\u0DD2\u0DAD\u0DBB\u0DBA\u0DD2", frequency = 895), // විතරයි
        SinhalaDictionaryEntry(latinInput = "ewagema", sinhalaWord = "\u0D92\u0DC0\u0D9C\u0DDA\u0DB8", frequency = 855), // ඒවගේම
        SinhalaDictionaryEntry(latinInput = "watenawa", sinhalaWord = "\u0DC0\u0DD0\u0DA7\u0DD9\u0DB1\u0DC0\u0DCF", frequency = 845), // වැටෙනවා
        SinhalaDictionaryEntry(latinInput = "wage", sinhalaWord = "\u0DC0\u0D9C\u0DDA", frequency = 925), // වගේ
        SinhalaDictionaryEntry(latinInput = "wge", sinhalaWord = "\u0DC0\u0D9C\u0DDA", frequency = 880), // වගේ
        SinhalaDictionaryEntry(latinInput = "thamai", sinhalaWord = "\u0DAD\u0DB8\u0DBA\u0DD2", frequency = 930), // තමයි
        SinhalaDictionaryEntry(latinInput = "thama", sinhalaWord = "\u0DAD\u0DCF\u0DB8", frequency = 895), // තාම
        SinhalaDictionaryEntry(latinInput = "godak", sinhalaWord = "\u0D9C\u0DDC\u0DA9\u0D9A\u0DCA", frequency = 935), // ගොඩක්
        SinhalaDictionaryEntry(latinInput = "tikak", sinhalaWord = "\u0DA7\u0DD2\u0D9A\u0D9A\u0DCA", frequency = 910), // ටිකක්
        SinhalaDictionaryEntry(latinInput = "passe", sinhalaWord = "\u0DB4\u0DC3\u0DCA\u0DC3\u0DDA", frequency = 905), // පස්සේ
        SinhalaDictionaryEntry(latinInput = "kalin", sinhalaWord = "\u0D9A\u0DBD\u0DD2\u0DB1\u0DCA", frequency = 890), // කලින්
        SinhalaDictionaryEntry(latinInput = "thawa", sinhalaWord = "\u0DAD\u0DC0", frequency = 920), // තව
        SinhalaDictionaryEntry(latinInput = "okkoma", sinhalaWord = "\u0D94\u0D9A\u0DCA\u0D9A\u0DDC\u0DB8", frequency = 900), // ඔක්කොම
        SinhalaDictionaryEntry(latinInput = "ithin", sinhalaWord = "\u0D89\u0DAD\u0DD2\u0DB1\u0DCA", frequency = 940), // ඉතින්
        SinhalaDictionaryEntry(latinInput = "neda", sinhalaWord = "\u0DB1\u0DDA\u0DAF", frequency = 935), // නේද
        SinhalaDictionaryEntry(latinInput = "mokakda", sinhalaWord = "\u0DB8\u0DDC\u0D9A\u0D9A\u0DCA\u0DAF", frequency = 925), // මොකක්ද
        SinhalaDictionaryEntry(latinInput = "kiyada", sinhalaWord = "\u0D9A\u0DD3\u0DBA\u0DAF", frequency = 855), // කීයද
        SinhalaDictionaryEntry(latinInput = "kawada", sinhalaWord = "\u0D9A\u0DC0\u0DAF\u0DCF", frequency = 840), // කවදා
        SinhalaDictionaryEntry(latinInput = "machan", sinhalaWord = "\u0DB8\u0DA0\u0DB1\u0DCA", frequency = 915), // මචන්
        SinhalaDictionaryEntry(latinInput = "patta", sinhalaWord = "\u0DB4\u0DA7\u0DCA\u0DA7", frequency = 870), // පට්ට
        SinhalaDictionaryEntry(latinInput = "supiri", sinhalaWord = "\u0DC3\u0DD4\u0DB4\u0DD2\u0DBB\u0DD2", frequency = 880), // සුපිරි
        SinhalaDictionaryEntry(latinInput = "hoda", sinhalaWord = "\u0DC4\u0DDC\u0DB3", frequency = 890), // හොඳ
        SinhalaDictionaryEntry(latinInput = "hodai", sinhalaWord = "\u0DC4\u0DDC\u0DB3\u0DBA\u0DD2", frequency = 905), // හොඳයි
        SinhalaDictionaryEntry(latinInput = "lassanai", sinhalaWord = "\u0DBD\u0DC3\u0DCA\u0DC3\u0DB1\u0DBA\u0DD2", frequency = 875), // ලස්සනයි
        SinhalaDictionaryEntry(latinInput = "amarui", sinhalaWord = "\u0D85\u0DB8\u0DCF\u0DBB\u0DD4\u0DBA\u0DD2", frequency = 845), // අමාරුයි
        SinhalaDictionaryEntry(latinInput = "lesi", sinhalaWord = "\u0DBD\u0DDA\u0DC3\u0DD2", frequency = 855), // ලේසි
        SinhalaDictionaryEntry(latinInput = "harima", sinhalaWord = "\u0DC4\u0DBB\u0DD2\u0DB8", frequency = 880), // හරිම
        SinhalaDictionaryEntry(latinInput = "podi", sinhalaWord = "\u0DB4\u0DDC\u0DA9\u0DD2", frequency = 885), // පොඩි
        SinhalaDictionaryEntry(latinInput = "loku", sinhalaWord = "\u0DBD\u0DDC\u0D9A\u0DD4", frequency = 885), // ලොකු
        SinhalaDictionaryEntry(latinInput = "aluth", sinhalaWord = "\u0D85\u0DBD\u0DD4\u0DAD\u0DCA", frequency = 865), // අලුත්
        SinhalaDictionaryEntry(latinInput = "parana", sinhalaWord = "\u0DB4\u0DBB\u0DAB", frequency = 830), // පරණ
        SinhalaDictionaryEntry(latinInput = "oyawa", sinhalaWord = "\u0D94\u0DBA\u0DCF\u0DC0", frequency = 845), // ඔයාව
        SinhalaDictionaryEntry(latinInput = "ape", sinhalaWord = "\u0D85\u0DB4\u0DDA", frequency = 885), // අපේ
        SinhalaDictionaryEntry(latinInput = "eya", sinhalaWord = "\u0D91\u0DBA\u0DCF", frequency = 890), // එයා
        SinhalaDictionaryEntry(latinInput = "eyata", sinhalaWord = "\u0D91\u0DBA\u0DCF\u0DA7", frequency = 855), // එයාට
        SinhalaDictionaryEntry(latinInput = "eyala", sinhalaWord = "\u0D91\u0DBA\u0DCF\u0DBD\u0DCF", frequency = 840), // එයාලා
        SinhalaDictionaryEntry(latinInput = "katha", sinhalaWord = "\u0D9A\u0DAD\u0DCF", frequency = 880), // කතා
        SinhalaDictionaryEntry(latinInput = "kathawa", sinhalaWord = "\u0D9A\u0DAD\u0DCF\u0DC0", frequency = 850), // කතාව
        SinhalaDictionaryEntry(latinInput = "welawa", sinhalaWord = "\u0DC0\u0DD9\u0DBD\u0DCF\u0DC0", frequency = 870), // වෙලාව
        SinhalaDictionaryEntry(latinInput = "dawasak", sinhalaWord = "\u0DAF\u0DC0\u0DC3\u0D9A\u0DCA", frequency = 835), // දවසක්
        SinhalaDictionaryEntry(latinInput = "bohomath", sinhalaWord = "\u0DB6\u0DDC\u0DC4\u0DDC\u0DB8\u0DAD\u0DCA", frequency = 815), // බොහොමත්
        SinhalaDictionaryEntry(latinInput = "sthuthiyi", sinhalaWord = "\u0DC3\u0DCA\u0DAD\u0DD6\u0DAD\u0DD2\u0DBA\u0DD2", frequency = 875), // ස්තූතියි
        SinhalaDictionaryEntry(latinInput = "samawenna", sinhalaWord = "\u0DC3\u0DB8\u0DCF\u0DC0\u0DD9\u0DB1\u0DCA\u0DB1", frequency = 830), // සමාවෙන්න
        SinhalaDictionaryEntry(latinInput = "karunakara", sinhalaWord = "\u0D9A\u0DBB\u0DD4\u0DAB\u0DCF\u0D9A\u0DBB", frequency = 815), // කරුණාකර
        SinhalaDictionaryEntry(latinInput = "baha", sinhalaWord = "\u0DB6\u0DD0\u0DC4\u0DD0", frequency = 825), // බැහැ
        SinhalaDictionaryEntry(latinInput = "owu", sinhalaWord = "\u0D94\u0DC0\u0DCA", frequency = 900), // ඔව්
        SinhalaDictionaryEntry(latinInput = "nisa", sinhalaWord = "\u0DB1\u0DD2\u0DC3\u0DCF", frequency = 890), // නිසා
        SinhalaDictionaryEntry(latinInput = "hinda", sinhalaWord = "\u0DC4\u0DD2\u0DB1\u0DCA\u0DAF\u0DCF", frequency = 875), // හින්දා
        SinhalaDictionaryEntry(latinInput = "ekka", sinhalaWord = "\u0D91\u0D9A\u0DCA\u0D9A", frequency = 900), // එක්ක
        SinhalaDictionaryEntry(latinInput = "uda", sinhalaWord = "\u0D8B\u0DA9", frequency = 845), // උඩ
        SinhalaDictionaryEntry(latinInput = "yata", sinhalaWord = "\u0DBA\u0DA7", frequency = 830), // යට
        SinhalaDictionaryEntry(latinInput = "athule", sinhalaWord = "\u0D87\u0DAD\u0DD4\u0DBD\u0DDA", frequency = 825), // ඇතුලේ
        SinhalaDictionaryEntry(latinInput = "eliyata", sinhalaWord = "\u0D91\u0DC5\u0DD2\u0DBA\u0DA7", frequency = 825), // එළියට
        SinhalaDictionaryEntry(latinInput = "waradi", sinhalaWord = "\u0DC0\u0DD0\u0DBB\u0DAF\u0DD2", frequency = 860), // වැරදි
        SinhalaDictionaryEntry(latinInput = "weradi", sinhalaWord = "\u0DC0\u0DD0\u0DBB\u0DAF\u0DD2", frequency = 835), // වැරදි
        SinhalaDictionaryEntry(latinInput = "sathutui", sinhalaWord = "\u0DC3\u0DAD\u0DD4\u0DA7\u0DD4\u0DBA\u0DD2", frequency = 845), // සතුටුයි
        SinhalaDictionaryEntry(latinInput = "duka", sinhalaWord = "\u0DAF\u0DD4\u0D9A", frequency = 835), // දුක
        SinhalaDictionaryEntry(latinInput = "baya", sinhalaWord = "\u0DB6\u0DBA", frequency = 835), // බය
        SinhalaDictionaryEntry(latinInput = "kammali", sinhalaWord = "\u0D9A\u0DB8\u0DCA\u0DB8\u0DD0\u0DBD\u0DD2", frequency = 835), // කම්මැලි
        SinhalaDictionaryEntry(latinInput = "mahansi", sinhalaWord = "\u0DB8\u0DC4\u0DB1\u0DCA\u0DC3\u0DD2", frequency = 835), // මහන්සි
        SinhalaDictionaryEntry(latinInput = "nidimatha", sinhalaWord = "\u0DB1\u0DD2\u0DAF\u0DD2\u0DB8\u0DAD", frequency = 815), // නිදිමත
        SinhalaDictionaryEntry(latinInput = "badagini", sinhalaWord = "\u0DB6\u0DA9\u0D9C\u0DD2\u0DB1\u0DD2", frequency = 820), // බඩගිනි
        SinhalaDictionaryEntry(latinInput = "yamu", sinhalaWord = "\u0DBA\u0DB8\u0DD4", frequency = 895), // යමු
        SinhalaDictionaryEntry(latinInput = "enawada", sinhalaWord = "\u0D91\u0DB1\u0DC0\u0DAF", frequency = 875), // එනවද
        SinhalaDictionaryEntry(latinInput = "yanawada", sinhalaWord = "\u0DBA\u0DB1\u0DC0\u0DAF", frequency = 875), // යනවද
        SinhalaDictionaryEntry(latinInput = "innawada", sinhalaWord = "\u0D89\u0DB1\u0DCA\u0DB1\u0DC0\u0DAF", frequency = 875), // ඉන්නවද
        SinhalaDictionaryEntry(latinInput = "dannawada", sinhalaWord = "\u0DAF\u0DB1\u0DCA\u0DB1\u0DC0\u0DAF", frequency = 875), // දන්නවද
        SinhalaDictionaryEntry(latinInput = "mokak", sinhalaWord = "\u0DB8\u0DDC\u0D9A\u0D9A\u0DCA", frequency = 880), // මොකක්
        SinhalaDictionaryEntry(latinInput = "mokuth", sinhalaWord = "\u0DB8\u0DDC\u0D9A\u0DD4\u0DAD\u0DCA", frequency = 850), // මොකුත්
        SinhalaDictionaryEntry(latinInput = "kawruhari", sinhalaWord = "\u0D9A\u0DC0\u0DD4\u0DBB\u0DD4\u0DC4\u0DBB\u0DD2", frequency = 820), // කවුරුහරි
        SinhalaDictionaryEntry(latinInput = "kolamba", sinhalaWord = "\u0D9A\u0DDC\u0DC5\u0DB9", frequency = 840), // කොළඹ
        SinhalaDictionaryEntry(latinInput = "nuwara", sinhalaWord = "\u0DB1\u0DD4\u0DC0\u0DBB", frequency = 820), // නුවර
        SinhalaDictionaryEntry(latinInput = "singlish", sinhalaWord = "\u0DC3\u0DD2\u0D82\u0D9C\u0DCA\u0DBD\u0DD2\u0DC2\u0DCA", frequency = 860), // සිංග්ලිෂ්
    )
}
