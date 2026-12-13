package com.callisto.keys.core.media.sticker

import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.model.StickerPack

/**
 * Original first-party Callisto Keys sticker packs (Sinhala & English expressive stickers)
 * rendered deterministically to PNGs inside app-private cache storage without copyrighted assets.
 */
object BuiltInStickerCatalog {

    const val CUSTOM_PACK_ID = "user_custom"

    val builtInPacks: List<StickerPack> = listOf(
        StickerPack(
            id = "callisto_greetings",
            name = "Greetings",
            description = "Everyday Sinhala & English friendly greetings",
            author = "Callisto Keys Studio",
            badgeEmoji = "🙏",
            isBuiltIn = true,
            stickers = listOf(
                sticker("cg_ayubowan", "callisto_greetings", "ආයුබෝවන්", "Warm Hello", 0xFF4C8DFFL, "🙏"),
                sticker("cg_gm", "callisto_greetings", "සුබ උදෑසනක්", "Good Morning", 0xFFFFB547L, "☀️"),
                sticker("cg_gn", "callisto_greetings", "සුබ රාත්‍රියක්", "Good Night", 0xFF7B61FFL, "🌙"),
                sticker("cg_thanks", "callisto_greetings", "ස්තුතියි!", "Thank You", 0xFF3DDC97L, "💚"),
                sticker("cg_ok", "callisto_greetings", "හරි, එල!", "Sounds Good", 0xFF00B4D8L, "👍"),
                sticker("cg_omw", "callisto_greetings", "මම එනවා", "On My Way", 0xFF4C8DFFL, "🚀"),
            ),
        ),
        StickerPack(
            id = "callisto_emotions",
            name = "Vibes",
            description = "Minimalist graphite & electric-accent reaction badges",
            author = "Callisto Keys Studio",
            badgeEmoji = "✨",
            isBuiltIn = true,
            stickers = listOf(
                sticker("ce_love", "callisto_emotions", "ආදරෙයි", "Sending Love", 0xFFFF5C8AL, "💖"),
                sticker("ce_lol", "callisto_emotions", "හිනා යනවා", "Too Funny", 0xFFFFB547L, "😂"),
                sticker("ce_wow", "callisto_emotions", "නියමයි!", "Awesome!", 0xFF4C8DFFL, "🤩"),
                sticker("ce_congrats", "callisto_emotions", "සුබ පැතුම්!", "Congrats!", 0xFF3DDC97L, "🎉"),
                sticker("ce_hug", "callisto_emotions", "Take Care", "Warm Hug", 0xFFFF7A90L, "🤗"),
                sticker("ce_cool", "callisto_emotions", "Chill Mode", "No Stress", 0xFF38BDF8L, "😎"),
            ),
        ),
        StickerPack(
            id = "callisto_lanka",
            name = "Lanka",
            description = "Sri Lankan everyday expressions, tea breaks, and cricket cheer",
            author = "Callisto Keys Studio",
            badgeEmoji = "🇱🇰",
            isBuiltIn = true,
            stickers = listOf(
                sticker("cl_tea", "callisto_lanka", "තේ එකක් බොමු?", "Tea Break", 0xFF3DDC97L, "☕"),
                sticker("cl_cricket", "callisto_lanka", "ජය වේවා!", "Go Sri Lanka!", 0xFFFFB547L, "🏏"),
                sticker("cl_kohomada", "callisto_lanka", "කොහොමද?", "How Are You?", 0xFF4C8DFFL, "👋"),
                sticker("cl_gedara", "callisto_lanka", "ගෙදර ආවා", "Home Safe", 0xFF818CF8L, "🏠"),
                sticker("cl_party", "callisto_lanka", "සුබ උපන්දිනයක්", "Happy Birthday", 0xFFFF6B8BL, "🎂"),
                sticker("cl_hundred", "callisto_lanka", "සුපිරි 100!", "Superb!", 0xFF2DD4BFL, "💯"),
            ),
        ),
    )

    val allBuiltInStickers: List<Sticker> = builtInPacks.flatMap { it.stickers }

    private fun sticker(
        id: String,
        packId: String,
        displayName: String,
        subtitle: String,
        accentHex: Long,
        badgeEmoji: String,
    ): Sticker = Sticker(
        id = id,
        packId = packId,
        displayName = displayName,
        subtitle = subtitle,
        accentHex = accentHex,
        badgeEmoji = badgeEmoji,
        mimeType = "image/png",
    )
}
