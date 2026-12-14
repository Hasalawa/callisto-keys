package com.callisto.keys.core.media.gif

import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.GifPage

enum class BuiltInGifMotionStyle {
    BOUNCE,
    PULSE,
    CONFETTI,
    FLOAT_HEARTS,
    WAVE,
    SPIN_STARS,
}

data class BuiltInGifSpec(
    val id: String,
    val title: String,
    val primaryGlyph: String,
    val subtitle: String,
    val accentColorArgb: Int,
    val secondaryColorArgb: Int,
    val bgStartArgb: Int,
    val bgEndArgb: Int,
    val motionStyle: BuiltInGifMotionStyle,
    val categories: List<String>,
    val keywords: List<String>,
)

/**
 * Curated offline catalog of 24 original bilingual animated GIF89a reactions so the GIF tab
 * loads immediately without bundled API secrets or network setup.
 */
object BuiltInGifCatalog {

    const val URI_SCHEME: String = "callisto-gif://"
    private const val ATTRIBUTION = "Callisto Animated GIF"

    fun isBuiltInUri(url: String): Boolean = url.startsWith(URI_SCHEME)

    fun buildUri(id: String): String = "$URI_SCHEME$id"

    fun extractId(url: String): String? =
        url.takeIf { it.startsWith(URI_SCHEME) }?.removePrefix(URI_SCHEME)?.takeIf { it.isNotBlank() }

    val specs: List<BuiltInGifSpec> = listOf(
        BuiltInGifSpec(
            id = "gif_ayubowan",
            title = "Ayubowan!",
            primaryGlyph = "🙏",
            subtitle = "ආයුබෝවන්",
            accentColorArgb = 0xFF56D49C.toInt(),
            secondaryColorArgb = 0xFF3E8BFF.toInt(),
            bgStartArgb = 0xFF162436.toInt(),
            bgEndArgb = 0xFF0E1824.toInt(),
            motionStyle = BuiltInGifMotionStyle.WAVE,
            categories = listOf("trending", "thank you", "happy"),
            keywords = listOf("ayubowan", "hello", "hi", "welcome", "namaste", "greeting", "ආයුබෝවන්"),
        ),
        BuiltInGifSpec(
            id = "gif_kohomada",
            title = "Kohomada?",
            primaryGlyph = "👋",
            subtitle = "කොහොමද?",
            accentColorArgb = 0xFF4C8DFF.toInt(),
            secondaryColorArgb = 0xFF7B61FF.toInt(),
            bgStartArgb = 0xFF182238.toInt(),
            bgEndArgb = 0xFF111624.toInt(),
            motionStyle = BuiltInGifMotionStyle.WAVE,
            categories = listOf("trending", "happy"),
            keywords = listOf("kohomada", "kohomda", "how are you", "hey", "කොහොමද"),
        ),
        BuiltInGifSpec(
            id = "gif_hari",
            title = "Hari Shok!",
            primaryGlyph = "✨",
            subtitle = "හරි ෂෝක්",
            accentColorArgb = 0xFF38BDF8.toInt(),
            secondaryColorArgb = 0xFFA855F7.toInt(),
            bgStartArgb = 0xFF1B233A.toInt(),
            bgEndArgb = 0xFF111524.toInt(),
            motionStyle = BuiltInGifMotionStyle.SPIN_STARS,
            categories = listOf("trending", "happy", "thumbs up"),
            keywords = listOf("hari", "hari shok", "nice", "good", "great", "හරි", "ෂෝක්"),
        ),
        BuiltInGifSpec(
            id = "gif_patta",
            title = "Patta!",
            primaryGlyph = "🔥",
            subtitle = "පට්ටයි",
            accentColorArgb = 0xFFFF7A3D.toInt(),
            secondaryColorArgb = 0xFFFFC857.toInt(),
            bgStartArgb = 0xFF2D1916.toInt(),
            bgEndArgb = 0xFF1A1014.toInt(),
            motionStyle = BuiltInGifMotionStyle.BOUNCE,
            categories = listOf("trending", "thumbs up", "celebrate"),
            keywords = listOf("patta", "pattai", "fire", "lit", "awesome", "පට්ට"),
        ),
        BuiltInGifSpec(
            id = "gif_supiri",
            title = "Supiri!",
            primaryGlyph = "🚀",
            subtitle = "සුපිරි",
            accentColorArgb = 0xFF5AE3FF.toInt(),
            secondaryColorArgb = 0xFF4C8DFF.toInt(),
            bgStartArgb = 0xFF12263C.toInt(),
            bgEndArgb = 0xFF0E1626.toInt(),
            motionStyle = BuiltInGifMotionStyle.BOUNCE,
            categories = listOf("trending", "happy", "celebrate"),
            keywords = listOf("supiri", "super", "amazing", "top", "සුපිරි"),
        ),
        BuiltInGifSpec(
            id = "gif_sthuthiyi",
            title = "Sthuthiyi!",
            primaryGlyph = "💐",
            subtitle = "ස්තූතියි",
            accentColorArgb = 0xFF34D399.toInt(),
            secondaryColorArgb = 0xFFF472B6.toInt(),
            bgStartArgb = 0xFF132A24.toInt(),
            bgEndArgb = 0xFF0F1B1A.toInt(),
            motionStyle = BuiltInGifMotionStyle.CONFETTI,
            categories = listOf("trending", "thank you"),
            keywords = listOf("sthuthi", "sthuthiyi", "thanks", "thank you", "thx", "ස්තූතියි"),
        ),
        BuiltInGifSpec(
            id = "gif_adarei",
            title = "Adarei",
            primaryGlyph = "💖",
            subtitle = "ආදරෙයි",
            accentColorArgb = 0xFFFF5C8A.toInt(),
            secondaryColorArgb = 0xFFFF9EBB.toInt(),
            bgStartArgb = 0xFF311626.toInt(),
            bgEndArgb = 0xFF1B0F1A.toInt(),
            motionStyle = BuiltInGifMotionStyle.FLOAT_HEARTS,
            categories = listOf("trending", "love heart"),
            keywords = listOf("adarei", "aadare", "love", "heart", "sweet", "ආදරෙයි"),
        ),
        BuiltInGifSpec(
            id = "gif_happy",
            title = "So Happy!",
            primaryGlyph = "😄",
            subtitle = "සතුටුයි",
            accentColorArgb = 0xFFFFC947.toInt(),
            secondaryColorArgb = 0xFF56D49C.toInt(),
            bgStartArgb = 0xFF282414.toInt(),
            bgEndArgb = 0xFF16181E.toInt(),
            motionStyle = BuiltInGifMotionStyle.BOUNCE,
            categories = listOf("trending", "happy"),
            keywords = listOf("happy", "smile", "joy", "sathutui", "yay", "සතුටුයි"),
        ),
        BuiltInGifSpec(
            id = "gif_love",
            title = "Big Love",
            primaryGlyph = "❤️",
            subtitle = "Sending Love",
            accentColorArgb = 0xFFFF4D6D.toInt(),
            secondaryColorArgb = 0xFFFF8FA3.toInt(),
            bgStartArgb = 0xFF2E141E.toInt(),
            bgEndArgb = 0xFF190E16.toInt(),
            motionStyle = BuiltInGifMotionStyle.FLOAT_HEARTS,
            categories = listOf("love heart", "happy"),
            keywords = listOf("love", "heart", "romance", "kiss", "hug"),
        ),
        BuiltInGifSpec(
            id = "gif_laugh",
            title = "Haha LOL!",
            primaryGlyph = "🤣",
            subtitle = "හිනා යනවා",
            accentColorArgb = 0xFFFBBF24.toInt(),
            secondaryColorArgb = 0xFFFB7185.toInt(),
            bgStartArgb = 0xFF2B2014.toInt(),
            bgEndArgb = 0xFF1A1416.toInt(),
            motionStyle = BuiltInGifMotionStyle.BOUNCE,
            categories = listOf("trending", "funny laugh"),
            keywords = listOf("funny", "laugh", "lol", "haha", "lmao", "rofl", "හිනා"),
        ),
        BuiltInGifSpec(
            id = "gif_party",
            title = "Celebrate!",
            primaryGlyph = "🥳",
            subtitle = "Suba Pathum!",
            accentColorArgb = 0xFFA78BFA.toInt(),
            secondaryColorArgb = 0xFFF472B6.toInt(),
            bgStartArgb = 0xFF221A3B.toInt(),
            bgEndArgb = 0xFF141126.toInt(),
            motionStyle = BuiltInGifMotionStyle.CONFETTI,
            categories = listOf("celebrate", "happy"),
            keywords = listOf("party", "celebrate", "congrats", "birthday", "suba pathum", "විශිෂ්ටයි"),
        ),
        BuiltInGifSpec(
            id = "gif_coffee",
            title = "Coffee Break",
            primaryGlyph = "☕",
            subtitle = "කෝපි එකක්",
            accentColorArgb = 0xFFD97706.toInt(),
            secondaryColorArgb = 0xFFFDE68A.toInt(),
            bgStartArgb = 0xFF281D16.toInt(),
            bgEndArgb = 0xFF171211.toInt(),
            motionStyle = BuiltInGifMotionStyle.WAVE,
            categories = listOf("coffee", "happy"),
            keywords = listOf("coffee", "tea", "chai", "break", "morning", "කෝපි"),
        ),
        BuiltInGifSpec(
            id = "gif_thumbs_up",
            title = "Yes! Done",
            primaryGlyph = "👍",
            subtitle = "එලම!",
            accentColorArgb = 0xFF3B82F6.toInt(),
            secondaryColorArgb = 0xFF22D3EE.toInt(),
            bgStartArgb = 0xFF13223A.toInt(),
            bgEndArgb = 0xFF0E1524.toInt(),
            motionStyle = BuiltInGifMotionStyle.PULSE,
            categories = listOf("thumbs up", "trending"),
            keywords = listOf("thumbs up", "yes", "ok", "elama", "done", "agree", "එලම"),
        ),
        BuiltInGifSpec(
            id = "gif_fire",
            title = "On Fire!",
            primaryGlyph = "⚡",
            subtitle = "Niyamai",
            accentColorArgb = 0xFFF59E0B.toInt(),
            secondaryColorArgb = 0xFFEF4444.toInt(),
            bgStartArgb = 0xFF2D1B12.toInt(),
            bgEndArgb = 0xFF191214.toInt(),
            motionStyle = BuiltInGifMotionStyle.PULSE,
            categories = listOf("trending", "celebrate"),
            keywords = listOf("fire", "energy", "niyamai", "boom", "lit"),
        ),
        BuiltInGifSpec(
            id = "gif_clap",
            title = "Bravo!",
            primaryGlyph = "👏",
            subtitle = "හොඳයි!",
            accentColorArgb = 0xFF2DD4BF.toInt(),
            secondaryColorArgb = 0xFF60A5FA.toInt(),
            bgStartArgb = 0xFF12292A.toInt(),
            bgEndArgb = 0xFF0F1722.toInt(),
            motionStyle = BuiltInGifMotionStyle.CONFETTI,
            categories = listOf("celebrate", "thank you", "thumbs up"),
            keywords = listOf("clap", "bravo", "hodai", "hondai", "well done", "හොඳයි"),
        ),
        BuiltInGifSpec(
            id = "gif_good_morning",
            title = "Good Morning",
            primaryGlyph = "☀️",
            subtitle = "සුබ උදෑසනක්",
            accentColorArgb = 0xFFFBBF24.toInt(),
            secondaryColorArgb = 0xFF38BDF8.toInt(),
            bgStartArgb = 0xFF2B2214.toInt(),
            bgEndArgb = 0xFF151C28.toInt(),
            motionStyle = BuiltInGifMotionStyle.SPIN_STARS,
            categories = listOf("happy", "coffee"),
            keywords = listOf("good morning", "morning", "sunrise", "udasanak", "සුබ උදෑසනක්"),
        ),
        BuiltInGifSpec(
            id = "gif_good_night",
            title = "Good Night",
            primaryGlyph = "🌙",
            subtitle = "සුබ රාත්‍රියක්",
            accentColorArgb = 0xFF818CF8.toInt(),
            secondaryColorArgb = 0xFFC084FC.toInt(),
            bgStartArgb = 0xFF141834.toInt(),
            bgEndArgb = 0xFF0B0E1D.toInt(),
            motionStyle = BuiltInGifMotionStyle.SPIN_STARS,
            categories = listOf("love heart", "happy"),
            keywords = listOf("good night", "night", "sleep", "rathriyak", "සුබ රාත්‍රියක්"),
        ),
        BuiltInGifSpec(
            id = "gif_sorry",
            title = "Sorry!",
            primaryGlyph = "🥺",
            subtitle = "සමාවෙන්න",
            accentColorArgb = 0xFF93C5FD.toInt(),
            secondaryColorArgb = 0xFFC4B5FD.toInt(),
            bgStartArgb = 0xFF1D2236.toInt(),
            bgEndArgb = 0xFF121523.toInt(),
            motionStyle = BuiltInGifMotionStyle.PULSE,
            categories = listOf("love heart"),
            keywords = listOf("sorry", "samawenna", "oops", "apology", "සමාවෙන්න"),
        ),
        BuiltInGifSpec(
            id = "gif_miss_you",
            title = "Miss You",
            primaryGlyph = "💫",
            subtitle = "Thinking of U",
            accentColorArgb = 0xFFF472B6.toInt(),
            secondaryColorArgb = 0xFF60A5FA.toInt(),
            bgStartArgb = 0xFF281932.toInt(),
            bgEndArgb = 0xFF141122.toInt(),
            motionStyle = BuiltInGifMotionStyle.FLOAT_HEARTS,
            categories = listOf("love heart"),
            keywords = listOf("miss", "miss you", "thinking", "mathakai"),
        ),
        BuiltInGifSpec(
            id = "gif_dance",
            title = "Dance Time",
            primaryGlyph = "💃",
            subtitle = "Vibe Check!",
            accentColorArgb = 0xFFEC4899.toInt(),
            secondaryColorArgb = 0xFF22D3EE.toInt(),
            bgStartArgb = 0xFF2C1532.toInt(),
            bgEndArgb = 0xFF141326.toInt(),
            motionStyle = BuiltInGifMotionStyle.CONFETTI,
            categories = listOf("celebrate", "funny laugh", "happy"),
            keywords = listOf("dance", "vibe", "music", "party", "happy"),
        ),
        BuiltInGifSpec(
            id = "gif_cool",
            title = "So Cool",
            primaryGlyph = "😎",
            subtitle = "Chill Mode",
            accentColorArgb = 0xFF06B6D4.toInt(),
            secondaryColorArgb = 0xFF3B82F6.toInt(),
            bgStartArgb = 0xFF112634.toInt(),
            bgEndArgb = 0xFF0C1520.toInt(),
            motionStyle = BuiltInGifMotionStyle.PULSE,
            categories = listOf("thumbs up", "funny laugh"),
            keywords = listOf("cool", "chill", "sunglasses", "swag", "boss"),
        ),
        BuiltInGifSpec(
            id = "gif_omg",
            title = "OMG!",
            primaryGlyph = "🤯",
            subtitle = "No Way!",
            accentColorArgb = 0xFFF97316.toInt(),
            secondaryColorArgb = 0xFFA855F7.toInt(),
            bgStartArgb = 0xFF2C1924.toInt(),
            bgEndArgb = 0xFF16111D.toInt(),
            motionStyle = BuiltInGifMotionStyle.SPIN_STARS,
            categories = listOf("funny laugh", "trending"),
            keywords = listOf("omg", "wow", "shocked", "no way", "what", "mokakda"),
        ),
        BuiltInGifSpec(
            id = "gif_ok",
            title = "OK!",
            primaryGlyph = "👌",
            subtitle = "Hari!",
            accentColorArgb = 0xFF10B981.toInt(),
            secondaryColorArgb = 0xFF38BDF8.toInt(),
            bgStartArgb = 0xFF112924.toInt(),
            bgEndArgb = 0xFF0D171B.toInt(),
            motionStyle = BuiltInGifMotionStyle.PULSE,
            categories = listOf("thumbs up", "thank you"),
            keywords = listOf("ok", "okay", "hari", "sure", "yes", "හරි"),
        ),
        BuiltInGifSpec(
            id = "gif_bye",
            title = "See Ya!",
            primaryGlyph = "✌️",
            subtitle = "Gihin Ennam",
            accentColorArgb = 0xFF6366F1.toInt(),
            secondaryColorArgb = 0xFF38BDF8.toInt(),
            bgStartArgb = 0xFF191D38.toInt(),
            bgEndArgb = 0xFF101322.toInt(),
            motionStyle = BuiltInGifMotionStyle.WAVE,
            categories = listOf("happy", "thumbs up"),
            keywords = listOf("bye", "goodbye", "see you", "yanawa", "gihin ennam"),
        ),
    )

    private val specById: Map<String, BuiltInGifSpec> = specs.associateBy { it.id }

    fun findSpec(id: String): BuiltInGifSpec? = specById[id]

    fun trending(cursor: String?, limit: Int): GifPage {
        val sorted = specs
        return paginate(sorted, cursor, limit)
    }

    fun search(query: String, cursor: String?, limit: Int): GifPage {
        val clean = query.trim().lowercase()
        if (clean.isEmpty() || clean == "trending") {
            return trending(cursor, limit)
        }
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val ranked = specs.mapNotNull { spec ->
            val score = matchScore(spec, clean, tokens)
            if (score > 0) spec to score else null
        }.sortedByDescending { it.second }.map { it.first }
        return paginate(ranked, cursor, limit)
    }

    fun suggestions(query: String): List<String> {
        val clean = query.trim().lowercase()
        if (clean.length < 2) return emptyList()
        return specs
            .filter { spec ->
                spec.title.lowercase().contains(clean) ||
                    spec.keywords.any { it.lowercase().contains(clean) } ||
                    spec.categories.any { it.contains(clean) }
            }
            .map { it.title }
            .distinct()
            .take(5)
    }

    private fun matchScore(spec: BuiltInGifSpec, fullQuery: String, tokens: List<String>): Int {
        var score = 0
        if (spec.categories.any { it.equals(fullQuery, ignoreCase = true) }) score += 120
        if (spec.title.lowercase().contains(fullQuery)) score += 100
        if (spec.subtitle.lowercase().contains(fullQuery)) score += 90
        if (spec.keywords.any { it.lowercase() == fullQuery }) score += 110
        if (spec.keywords.any { it.lowercase().contains(fullQuery) }) score += 70
        tokens.forEach { token ->
            if (spec.categories.any { it.contains(token) }) score += 40
            if (spec.title.lowercase().contains(token)) score += 35
            if (spec.keywords.any { it.lowercase().contains(token) }) score += 30
        }
        return score
    }

    private fun paginate(
        source: List<BuiltInGifSpec>,
        cursor: String?,
        limit: Int,
    ): GifPage {
        val safeLimit = limit.coerceIn(1, 30)
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        if (offset >= source.size) {
            return GifPage(items = emptyList(), nextCursor = null, hasMore = false)
        }
        val slice = source.subList(offset, (offset + safeLimit).coerceAtMost(source.size))
        val nextOffset = offset + slice.size
        val hasMore = nextOffset < source.size
        return GifPage(
            items = slice.map { it.toGifItem() },
            nextCursor = if (hasMore) nextOffset.toString() else null,
            hasMore = hasMore,
        )
    }

    private fun BuiltInGifSpec.toGifItem(): GifItem {
        val uri = buildUri(id)
        return GifItem(
            id = id,
            providerId = "callisto_builtin",
            title = title,
            contentDescription = "$title $subtitle",
            previewUrl = uri,
            mediaUrl = uri,
            linkUrl = "",
            width = 180,
            height = 135,
            mimeType = "image/gif",
            attributionText = ATTRIBUTION,
        )
    }
}
