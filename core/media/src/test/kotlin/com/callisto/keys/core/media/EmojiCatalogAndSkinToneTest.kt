package com.callisto.keys.core.media

import com.callisto.keys.core.media.emoji.EmojiSkinToneMapper
import com.callisto.keys.core.media.emoji.UnicodeEmojiCatalog
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogAndSkinToneTest {

    @Test
    fun catalog_covers_all_standard_browse_categories() {
        val browseCategories = EmojiCategory.entries.filter {
            it != EmojiCategory.FREQUENTLY_USED && it != EmojiCategory.FAVORITES
        }
        browseCategories.forEach { category ->
            val items = UnicodeEmojiCatalog.allEmojis.filter { it.category == category }
            assertTrue("Category $category must not be empty", items.isNotEmpty())
        }
    }

    @Test
    fun skin_tone_modifier_applies_to_eligible_hand_and_person_zwj_only() {
        val thumbsUp = UnicodeEmojiCatalog.allEmojis.first { it.unicode == "👍" }
        assertTrue(thumbsUp.supportsSkinTone)
        assertEquals(
            "👍🏽",
            EmojiSkinToneMapper.applySkinTone(
                baseUnicode = thumbsUp.unicode,
                supportsSkinTone = true,
                skinTone = EmojiSkinTonePreference.MEDIUM,
            ),
        )

        val technologist = UnicodeEmojiCatalog.allEmojis.first { it.unicode == "👩‍💻" }
        assertTrue(technologist.supportsSkinTone)
        val tonedTech = EmojiSkinToneMapper.applySkinTone(
            baseUnicode = technologist.unicode,
            supportsSkinTone = true,
            skinTone = EmojiSkinTonePreference.MEDIUM_LIGHT,
        )
        assertTrue(EmojiSkinToneMapper.containsZwj(tonedTech))
        assertEquals("👩🏼‍💻", tonedTech)
    }

    @Test
    fun skin_tone_modifier_does_not_alter_ineligible_smileys_or_flags() {
        val smiley = UnicodeEmojiCatalog.allEmojis.first { it.unicode == "😀" }
        assertFalse(smiley.supportsSkinTone)
        assertEquals(
            "😀",
            EmojiSkinToneMapper.applySkinTone(
                baseUnicode = smiley.unicode,
                supportsSkinTone = smiley.supportsSkinTone,
                skinTone = EmojiSkinTonePreference.DARK,
            ),
        )

        val sriLankaFlag = UnicodeEmojiCatalog.allEmojis.first { it.unicode == "🇱🇰" }
        assertFalse(sriLankaFlag.supportsSkinTone)
        assertEquals(
            "🇱🇰",
            EmojiSkinToneMapper.applySkinTone(
                baseUnicode = sriLankaFlag.unicode,
                supportsSkinTone = sriLankaFlag.supportsSkinTone,
                skinTone = EmojiSkinTonePreference.LIGHT,
            ),
        )
    }

    @Test
    fun catalog_contains_complex_zwj_flags_keycaps_and_sinhala_keywords() {
        val flag = UnicodeEmojiCatalog.allEmojis.firstOrNull { it.unicode == "🇱🇰" }
        val keycap = UnicodeEmojiCatalog.allEmojis.firstOrNull { it.unicode == "1️⃣" }
        val family = UnicodeEmojiCatalog.allEmojis.firstOrNull { it.unicode == "👨‍👩‍👧‍👦" }
        assertTrue(flag != null && flag.sinhalaKeywords.any { it.contains("ශ්‍රී ලංකා") })
        assertTrue(keycap != null)
        assertTrue(family != null && EmojiSkinToneMapper.containsZwj(family.unicode))

        val sinhalaHeartMatches = UnicodeEmojiCatalog.allEmojis.filter { item ->
            item.sinhalaKeywords.any { it.contains("ආදර") }
        }
        assertTrue(sinhalaHeartMatches.isNotEmpty())
    }
}
