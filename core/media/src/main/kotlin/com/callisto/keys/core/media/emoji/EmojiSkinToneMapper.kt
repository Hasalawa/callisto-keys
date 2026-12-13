package com.callisto.keys.core.media.emoji

import com.callisto.keys.domain.model.EmojiSkinTonePreference

/**
 * Safely applies Fitzpatrick Unicode skin-tone modifiers (`U+1F3FB..U+1F3FF`) only to emojis
 * that support modifiers, stripping trailing `U+FE0F` presentation selectors where required
 * and preserving ZWJ profession sequences (`👩‍💻` -> `👩🏽‍💻`).
 */
object EmojiSkinToneMapper {

    private const val ZWJ = 0x200D
    private const val VARIATION_SELECTOR_16 = 0xFE0F

    fun applySkinTone(
        baseUnicode: String,
        supportsSkinTone: Boolean,
        skinTone: EmojiSkinTonePreference,
    ): String {
        if (!supportsSkinTone || skinTone == EmojiSkinTonePreference.DEFAULT || skinTone.modifier.isEmpty()) {
            return baseUnicode
        }
        val modifierCp = Character.codePointAt(skinTone.modifier, 0)
        val firstCp = Character.codePointAt(baseUnicode, 0)
        val firstCount = Character.charCount(firstCp)
        val rest = baseUnicode.substring(firstCount)

        // If base starts with <baseCp><FE0F><ZWJ...>, omit FE0F before inserting skin tone modifier.
        val cleanedRest = if (rest.isNotEmpty() && Character.codePointAt(rest, 0) == VARIATION_SELECTOR_16) {
            rest.substring(Character.charCount(VARIATION_SELECTOR_16))
        } else {
            rest
        }

        // If cleanedRest starts immediately with a skin tone modifier already, replace it cleanly.
        val finalRest = if (cleanedRest.isNotEmpty() && isSkinToneModifier(Character.codePointAt(cleanedRest, 0))) {
            val existingLen = Character.charCount(Character.codePointAt(cleanedRest, 0))
            cleanedRest.substring(existingLen)
        } else {
            cleanedRest
        }

        // Do not alter multi-person ZWJ sequences if unsupported; supportsSkinTone flag gates this cleanly.
        val sb = StringBuilder()
        sb.appendCodePoint(firstCp)
        sb.appendCodePoint(modifierCp)
        sb.append(finalRest)
        return sb.toString()
    }

    fun stripSkinTone(unicode: String): String {
        val sb = StringBuilder(unicode.length)
        var i = 0
        while (i < unicode.length) {
            val cp = Character.codePointAt(unicode, i)
            val count = Character.charCount(cp)
            if (!isSkinToneModifier(cp)) {
                sb.appendCodePoint(cp)
            }
            i += count
        }
        return sb.toString()
    }

    fun containsZwj(unicode: String): Boolean = unicode.indexOf(ZWJ.toChar()) >= 0

    private fun isSkinToneModifier(cp: Int): Boolean = cp in 0x1F3FB..0x1F3FF
}
