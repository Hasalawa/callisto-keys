package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState

/**
 * Structured Sinhala Direct Unicode keyboard layout.
 *
 * Keeps all Sinhala Unicode code points decoupled from UI views and exposes two clean pages:
 * - Page 1 (`ShiftState.OFF`): core vowel signs, independent vowels, and everyday consonants.
 * - Page 2 (`ShiftState.ONESHOT` / `CAPS_LOCK`): remaining vowel signs, independent vowels,
 *   Mahaprana aspirates, and Sanyaka consonants (also reachable via long-press popups).
 */
object SinhalaDirectLayout {

    private data class SinhalaKeySpec(
        val id: String,
        val label: String,
        val text: String = label,
        val hint: String? = null,
        val alternatives: List<PopupOption> = emptyList(),
    )

    private fun opt(label: String, text: String = label, description: String = label) =
        PopupOption(label = label, text = text, accessibilityLabel = description)

    private val page1Row1 = listOf(
        SinhalaKeySpec(
            id = "si_hal",
            label = "\u0DCA",
            hint = "\u0D82",
            alternatives = listOf(
                opt("\u0DCA", "\u0DCA", "Al-lakuna"),
                opt("\u0D82", "\u0D82", "Anusvara"),
                opt("\u0D83", "\u0D83", "Visarga"),
                opt("්‍ර join", "\u0DCA\u200D", "Sinhala conjunct joiner"),
                opt("‌", "\u0DCA\u200C", "Zero-width non-joiner"),
            ),
        ),
        SinhalaKeySpec("si_aa_sign", "\u0DCF", hint = "\u0DD0", alternatives = listOf(opt("\u0DCF"), opt("\u0DD0"), opt("\u0DD1"))),
        SinhalaKeySpec("si_i_sign", "\u0DD2", hint = "\u0DD3", alternatives = listOf(opt("\u0DD2"), opt("\u0DD3"), opt("\u0DDB"))),
        SinhalaKeySpec("si_u_sign", "\u0DD4", hint = "\u0DD6", alternatives = listOf(opt("\u0DD4"), opt("\u0DD6"), opt("\u0DD8"), opt("\u0DDE"))),
        SinhalaKeySpec("si_e_sign", "\u0DD9", hint = "\u0DDA", alternatives = listOf(opt("\u0DD9"), opt("\u0DDA"), opt("\u0DDC"), opt("\u0DDD"))),
        SinhalaKeySpec("si_a", "\u0D85", hint = "\u0D86", alternatives = listOf(opt("\u0D85"), opt("\u0D86"), opt("\u0D87"), opt("\u0D88"))),
        SinhalaKeySpec("si_i", "\u0D89", hint = "\u0D8B", alternatives = listOf(opt("\u0D89"), opt("\u0D8A"), opt("\u0D8B"), opt("\u0D8C"))),
        SinhalaKeySpec("si_e", "\u0D91", hint = "\u0D94", alternatives = listOf(opt("\u0D91"), opt("\u0D92"), opt("\u0D94"), opt("\u0D95"))),
        SinhalaKeySpec("si_ka", "\u0D9A", hint = "\u0D9B", alternatives = listOf(opt("\u0D9A"), opt("\u0D9B"), opt("\u0D9F"))),
        SinhalaKeySpec("si_ga", "\u0D9C", hint = "\u0D9D", alternatives = listOf(opt("\u0D9C"), opt("\u0D9D"), opt("\u0D9E"))),
    )

    private val page1Row2 = listOf(
        SinhalaKeySpec("si_tha", "\u0DAD", hint = "\u0DAE", alternatives = listOf(opt("\u0DAD"), opt("\u0DAE"))),
        SinhalaKeySpec("si_da", "\u0DAF", hint = "\u0DB3", alternatives = listOf(opt("\u0DAF"), opt("\u0DB0"), opt("\u0DB3"))),
        SinhalaKeySpec("si_na", "\u0DB1", hint = "\u0DAB", alternatives = listOf(opt("\u0DB1"), opt("\u0DAB"), opt("\u0DA4"), opt("\u0DA5"))),
        SinhalaKeySpec("si_pa", "\u0DB4", hint = "\u0DB5", alternatives = listOf(opt("\u0DB4"), opt("\u0DB5"), opt("\u0DC6"))),
        SinhalaKeySpec("si_ba", "\u0DB6", hint = "\u0DB7", alternatives = listOf(opt("\u0DB6"), opt("\u0DB7"))),
        SinhalaKeySpec("si_ma", "\u0DB8", hint = "\u0DB9", alternatives = listOf(opt("\u0DB8"), opt("\u0DB9"))),
        SinhalaKeySpec("si_ya", "\u0DBA", hint = "්‍ය", alternatives = listOf(opt("\u0DBA"), opt("්‍ය", "\u0DCA\u200D\u0DBA", "Yansaya"))),
        SinhalaKeySpec("si_ra", "\u0DBB", hint = "්‍ර", alternatives = listOf(opt("\u0DBB"), opt("්‍ර", "\u0DCA\u200D\u0DBB", "Rakaransaya"))),
        SinhalaKeySpec("si_la", "\u0DBD", hint = "\u0DC5", alternatives = listOf(opt("\u0DBD"), opt("\u0DC5"))),
    )

    private val page1Row3 = listOf(
        SinhalaKeySpec("si_wa", "\u0DC0"),
        SinhalaKeySpec("si_sa", "\u0DC3", hint = "\u0DC1", alternatives = listOf(opt("\u0DC3"), opt("\u0DC1"), opt("\u0DC2"))),
        SinhalaKeySpec("si_ha", "\u0DC4"),
        SinhalaKeySpec("si_ta", "\u0DA7", hint = "\u0DA8", alternatives = listOf(opt("\u0DA7"), opt("\u0DA8"))),
        SinhalaKeySpec("si_dda", "\u0DA9", hint = "\u0DAC", alternatives = listOf(opt("\u0DA9"), opt("\u0DAA"), opt("\u0DAC"))),
        SinhalaKeySpec("si_ca", "\u0DA0", hint = "\u0DA1", alternatives = listOf(opt("\u0DA0"), opt("\u0DA1"))),
        SinhalaKeySpec("si_ja", "\u0DA2", hint = "\u0DA3", alternatives = listOf(opt("\u0DA2"), opt("\u0DA3"), opt("\u0DA6"))),
    )

    private val page2Row1 = listOf(
        SinhalaKeySpec("si_ae_sign", "\u0DD0"),
        SinhalaKeySpec("si_aae_sign", "\u0DD1"),
        SinhalaKeySpec("si_ii_sign", "\u0DD3"),
        SinhalaKeySpec("si_uu_sign", "\u0DD6"),
        SinhalaKeySpec("si_ee_sign", "\u0DDA"),
        SinhalaKeySpec("si_o_sign", "\u0DDC"),
        SinhalaKeySpec("si_oo_sign", "\u0DDD"),
        SinhalaKeySpec("si_aa", "\u0D86"),
        SinhalaKeySpec("si_ae", "\u0D87"),
        SinhalaKeySpec("si_aae", "\u0D88"),
    )

    private val page2Row2 = listOf(
        SinhalaKeySpec("si_ii", "\u0D8A"),
        SinhalaKeySpec("si_u", "\u0D8B"),
        SinhalaKeySpec("si_uu", "\u0D8C"),
        SinhalaKeySpec("si_ee", "\u0D92"),
        SinhalaKeySpec("si_o", "\u0D94"),
        SinhalaKeySpec("si_oo", "\u0D95"),
        SinhalaKeySpec("si_anusvara", "\u0D82"),
        SinhalaKeySpec("si_visarga", "\u0D83"),
        SinhalaKeySpec("si_ru_sign", "\u0DD8"),
    )

    private val page2Row3 = listOf(
        SinhalaKeySpec("si_sha", "\u0DC1"),
        SinhalaKeySpec("si_ssa", "\u0DC2"),
        SinhalaKeySpec("si_lla", "\u0DC5"),
        SinhalaKeySpec("si_nna", "\u0DAB"),
        SinhalaKeySpec("si_sanyaka_da", "\u0DB3"),
        SinhalaKeySpec("si_sanyaka_dda", "\u0DAC"),
        SinhalaKeySpec("si_fa", "\u0DC6"),
    )

    fun build(
        shiftState: ShiftState,
        editor: EditorConfiguration,
        languageTag: String = LanguageMode.SINHALA_DIRECT.languageTag,
    ): KeyboardLayout {
        val isSecondaryPage = shiftState != ShiftState.OFF
        val row1Specs = if (isSecondaryPage) page2Row1 else page1Row1
        val row2Specs = if (isSecondaryPage) page2Row2 else page1Row2
        val row3Specs = if (isSecondaryPage) page2Row3 else page1Row3

        val (shiftIcon, shiftAccessibility, shiftStateDesc) = when (shiftState) {
            ShiftState.OFF -> Triple(KeyIcon.SHIFT_OFF, "More Sinhala characters", "Primary page")
            ShiftState.ONESHOT -> Triple(KeyIcon.SHIFT_ON, "Primary Sinhala characters", "Secondary page")
            ShiftState.CAPS_LOCK -> Triple(KeyIcon.CAPS_LOCK, "Primary Sinhala characters", "Locked secondary page")
        }

        val thirdRowKeys = buildList {
            add(
                KeyDefinition(
                    id = "key_shift",
                    primaryLabel = "",
                    primaryAction = KeyAction.Shift,
                    longPressAction = KeyAction.CapsLockToggle,
                    size = KeySize.Wide,
                    visualStyle = if (shiftState == ShiftState.OFF) {
                        KeyVisualStyle.FUNCTIONAL
                    } else {
                        KeyVisualStyle.ACCENT_ACTION
                    },
                    icon = shiftIcon,
                    accessibilityLabel = shiftAccessibility,
                    accessibilityStateDescription = shiftStateDesc,
                ),
            )
            row3Specs.forEach { spec -> add(toKeyDefinition(spec)) }
            add(CommonLayoutKeys.backspaceKey())
        }

        val bottomRow = CommonLayoutKeys.buildBottomRow(
            modeSwitchLabel = "?123",
            targetMode = KeyboardMode.NUMBER,
            editor = editor,
            languageMode = LanguageMode.SINHALA_DIRECT,
        )

        return KeyboardLayout(
            mode = KeyboardMode.ALPHABET,
            languageTag = languageTag,
            rows = listOf(
                KeyboardRow(keys = row1Specs.map(::toKeyDefinition)),
                KeyboardRow(keys = row2Specs.map(::toKeyDefinition), horizontalInsetRatio = 0.05f),
                KeyboardRow(keys = thirdRowKeys),
                bottomRow,
            ),
        )
    }

    private fun toKeyDefinition(spec: SinhalaKeySpec): KeyDefinition = KeyDefinition(
        id = spec.id,
        primaryLabel = spec.label,
        secondaryLabel = spec.hint,
        primaryAction = KeyAction.CommitText(spec.text),
        longPressAction = spec.alternatives.getOrNull(1)?.let { KeyAction.CommitText(it.text) },
        longPressOptions = spec.alternatives,
        accessibilityLabel = spec.label,
    )
}
