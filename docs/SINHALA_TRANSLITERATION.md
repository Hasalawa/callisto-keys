# Sinhala Transliteration Engine Architecture

## 1. Overview

The Sinhala phonetic transliteration engine lives in the pure-Kotlin `:core:language` JVM module (`com.callisto.keys.core.language`), completely decoupled from Android `View`, Compose UI, and `InputMethodService` classes.

Phonetic typing (`SINHALA_PHONETIC`) and Sinhala Direct typing (`SINHALA_DIRECT`) are strictly separated:

- **Sinhala Direct**: Maps keys directly to Sinhala Unicode characters and vowel signs in `SinhalaDirectLayout`, using optional direct-prefix dictionary suggestions.
- **Sinhala Phonetic**: Buffers Latin characters in `ComposingState.latinBuffer`, converts the full active token deterministically via `RuleBasedSinhalaTransliterationEngine`, updates the live composing span through `InputConnection.setComposingText`, and commits cleanly on Space, punctuation, Enter, or suggestion selection.

## 2. Rule Resolution Strategy

`RuleBasedSinhalaTransliterationEngine` uses a **longest-valid-match first** scanner backed by `SinhalaTransliterationRules`:

1. Rules are sorted in descending order of `latinPattern.length` so multi-character phonetic sequences (`aeae`, `aae`, `nh`, `ng`, `sh`, `th`, `dh`, `ch`, `kh`, `gh`, `ph`, `bh`) always match before single letters.
2. When a consonant is immediately followed by `r` + a vowel and the base consonant supports Sinhala **Rakaransaya** (`ක්‍ර`, `ප්‍ර`, `ශ්‍ර`), the engine emits `<base> + U+0DCA + U+200D + U+0DBB` followed by the dependent vowel sign.
3. Consonants followed by a dependent vowel rule emit `<base> + <vowel sign>` (with `'a'` mapping to the inherent vowel `""`); consonants without a following vowel automatically receive Al-lakuna (`U+0DCA`).
4. Word-internal contextual nasal ligatures (`nh` -> `ංහ`, `ng` -> `ංග`) allow natural Singlish spellings such as `sinhala -> සිංහල` and `nangi -> නංගි`.
5. `SinhalaNormalizationService` applies Unicode NFC normalization and handles Sinhala combining marks (`U+0D80..U+0DFF`) and `ZWJ`/`ZWNJ`.
6. When exact verified entries exist in `SinhalaDictionaryRepository` (for example everyday shortened long-vowel Singlish spellings like `amma -> අම්මා`, `oyata -> ඔයාට`, `yanawa -> යනවා`), dictionary disambiguation ranks the verified word first while keeping the literal rule output available in the candidate bar.

## 3. How to Add New Transliteration Rules

Rules are self-contained inside `core/language/src/main/kotlin/com/callisto/keys/core/language/rules/SinhalaTransliterationRules.kt`:

1. Add vowel mappings to `independentVowels` (word-initial/post-vowel) and matching dependent pillam to `dependentVowels`.
2. Add consonant or contextual ligature mappings to `consonants`, specifying `alternativeOutputs` if ambiguous forms should appear in the suggestion strip and `requiresWordInternalPosition = true` if the cluster should not trigger at index 0.
3. Add verification assertions to `SinhalaTransliterationEngineTest.kt` and run `gradlew.bat :core:language:test`.

No UI, View, or `InputMethodService` code changes are required.

## 4. Known Transliteration Limitations

- Conversational Singlish drops long-vowel doubling unpredictably (for example `-a` vs `-aa` at word endings); words not present in the offline verified seed dictionary default to deterministic rule output unless the user types double vowels (`aa`, `ii`, `uu`, `ee`, `oo`) or selects an alternate candidate.
- Arbitrary informal English-loan transliterations and context-dependent grammatical inflections are out of scope for Phase 3 (deferred to Phase 5 contextual ranking).
- Sanyaka (`ඳ`, `ඬ`, `ඟ`) and retroflex/dental distinctions (`t`/`th`, `d`/`dh`, `n`/`N`, `l`/`L`) use explicit case or multi-letter conventions when not disambiguated by the local dictionary.
