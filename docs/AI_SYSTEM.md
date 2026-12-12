# Callisto Keys Phase 5 AI & Smart Suggestion System

## 1. Overview

`:core:ai` provides a pure-Kotlin, offline-first, provider-neutral typing intelligence layer backing English, Sinhala Direct, Sinhala Phonetic, and Mixed Sinhala-English input across Callisto Keys. Keystrokes never block on network or database I/O: local ranking, prefix completion, autocorrection, next-word prediction, and English grammar checks execute immediately on-device while optional remote AI requests run asynchronously with structured cancellation.

## 2. Module Components (`:core:ai`)

- **`SuggestionEngine`**: Coordinates `EnglishSeedDictionary`, `SinhalaDictionaryRepository`, `TransliterationEngine`, `PersonalDictionaryRepository`, `NextWordPredictor`, `AutocorrectionEngine`, `SuggestionRanker`, and `ContextBuilder`. Also provides synchronous `getLocalGrammarAssist(...)` for offline Sentence Assist.
- **`EnglishSeedDictionary` (`EnglishPrefixTrie`)**: Embedded curated English frequency dictionary (~600+ high-frequency words + contractions + conversational vocabulary) indexed in an $O(\text{len})$ prefix trie for sub-millisecond candidate lookup.
- **`AutocorrectionEngine`**: Evaluates `OFF`, `CONSERVATIVE`, and `BALANCED` levels using weighted Damerau-Levenshtein edit distance, keyboard-adjacent substitution awareness, collapse of 3+ repeated characters (while preserving valid doubles such as `hello` and `cool`), common transposition/contraction fixes (`teh → the`, `dont → don't`), and strict protection for personal dictionary words and intentional capitalization.
- **`NextWordPredictor`**: Uses offline English, Sinhala, and mixed Sinhala-English bigram/trigram tables (for example, `how are → you / we / they`, `mama office → yanawa`) plus sentence-start defaults without scanning unbounded histories.
- **`GrammarCorrectionEngine`**: Provides local English grammar, spelling, capitalization (`i → I`), article (`a/an`), subject-verb (`i has → I have`, `he don't → he doesn't`), and phrasing/style rewrites (`Fix Grammar`, `Fix Spelling`, `Improve`, `Shorter`, `Professional`, `Friendly`) while leaving original text unmodified until explicit user acceptance.
- **`SuggestionRanker`**: Normalizes confidence, boosts exact input, verified dictionary hits, and personal dictionary usage counts, filters duplicates case-insensitively across sources, and caps displayed strips cleanly to configured `suggestionCount` (`1–5`).
- **`PersonalDictionaryRepository`**: Interface + `InMemoryPersonalDictionaryRepository` in `:core:ai`, backed in production by `RoomPersonalDictionaryRepository` (`CallistoDatabase` v3, `personal_dictionary_entries`) with an atomic `@Volatile` snapshot so hot typing reads never touch SQLite.
- **`ContextBuilder` & `AIPrivacyManager`**: Restricts context windows (capped to 40 characters / last few tokens for word suggestions; explicit selected text only for rewrites) and enforces sensitive-context rules across passwords, PINs, payment inputs, `IME_FLAG_NO_PERSONALIZED_LEARNING`, and `TYPE_TEXT_FLAG_NO_SUGGESTIONS`.
- **`SuggestionCache`**: Bounded thread-safe LRU cache keyed by request kind, language mode, and compact normalized context; clearable from Settings (`Clear Suggestion Cache`).
- **`AIProvider`, `DisabledAIProvider`, `RemoteAIProvider`, & `SuggestionRepository`**:
  - `DataModule` binds `DisabledAIProvider` by default (strictly offline; zero hardcoded API keys; zero `INTERNET` permission in the APK).
  - `RemoteAIProvider` implements HTTPS `HttpTransport` orchestration with strict timeouts (`1,500ms`), max-1 transient retry with exponential backoff, malformed-JSON handling, and duplicate in-flight/consecutive key suppression in `DefaultSuggestionRepository`.

## 3. On-Device LLM Evaluation & Design Rationale

Callisto Keys targets API 26+ devices (including memory-constrained hardware) where a system IME shares tight memory limits (`TOTAL PSS: ~114 MB` verified active on Android 15). Bundling multi-hundred-megabyte GGUF/TFLite weights or downloading opaque models silently would harm cold-start latency, storage, and RAM. Instead, Callisto Keys uses deterministic local tries, weighted Damerau-Levenshtein scoring, curated n-grams, and rule-based English grammar checks locally, while preserving a clean `AIProvider` interface (`RemoteAIProvider` + backend HTTPS `AIProviderConfig`) for integrators who choose to supply their own server proxy.

## 4. Known Limitations

1. **Remote AI Default**: No remote endpoint or API key is embedded in Callisto Keys; `DisabledAIProvider` is bound by default until an integrator provides an authenticated HTTPS backend configuration and network permission.
2. **Sinhala Grammar Correction**: Automatic grammar/rewrite assistance currently targets English only (`GrammarCorrectionEngine`) to avoid emitting low-confidence Sinhala grammatical rewrites without a verified Sinhala grammar model. Sinhala typing remains supported via `SinhalaDictionaryRepository`, `RuleBasedSinhalaTransliterationEngine`, mixed next-word predictions, and `PersonalDictionaryRepository`.
