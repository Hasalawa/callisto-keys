# Offline Sinhala Dictionary Architecture

## 1. Storage & Indexing Strategy

Callisto Keys combines persistent offline SQLite storage (**Room**) in `:data` with a zero-I/O in-memory **Prefix Trie** (`PrefixTrieDictionary`) in `:core:language`:

- **Domain Model**: `SinhalaDictionaryEntry(id, latinInput, sinhalaWord, frequency, language, isVerified)` in `:core:language`.
- **Persistence Layer**: `CallistoDatabase` (`sinhala_dictionary` and `dictionary_metadata` tables) accessed via `SinhalaDictionaryDao` and `RoomSinhalaDictionaryRepository`.
- **Fast Keystroke Path**: `RoomSinhalaDictionaryRepository` initializes an atomic `@Volatile PrefixTrieDictionary` immediately from `SinhalaSeedDictionary.entries` and refreshes it asynchronously from Room on `ensureSeeded()` and writes (`dispatchers.io`). Keystroke lookups (`lookupExactPhonetic`, `lookupPhoneticPrefix`, `lookupSinhalaPrefix`) run purely in memory (`O(prefix + k)`) without blocking the UI thread.

## 2. Suggestion Generation (`WordCandidateProvider`)

`OfflineWordCandidateProvider` serves both Sinhala typing modes when `suggestionsEnabled = true` and the target editor field is non-sensitive:

- **`SINHALA_PHONETIC`**: Combines verified exact dictionary matches, deterministic rule output, alternative phonetic rule variants, and Latin-prefix dictionary completions.
- **`SINHALA_DIRECT`**: Queries `lookupSinhalaPrefix` on the NFC-normalized composing word to suggest Sinhala prefix completions while tapping Sinhala keys directly.
- **Password & Sensitive Fields**: Suggestions and dictionary lookups are suppressed completely whenever `EditorConfiguration.isSensitive` is true.

## 3. How to Add New Dictionary Entries

1. **Seed Dataset**: Add verified `SinhalaDictionaryEntry(latinInput, sinhalaWord, frequency)` items to `SinhalaSeedDictionary.entries` in `core/language/src/main/kotlin/com/callisto/keys/core/language/dictionary/SinhalaSeedDictionary.kt` and increment `DICTIONARY_VERSION` so existing installations re-seed automatically via `RoomSinhalaDictionaryRepository.ensureSeeded()`.
2. **Runtime Extensibility**: Future Phase 4/5 features can insert custom verified entries via `SinhalaDictionaryRepository.insertOrUpdateEntries(...)`, which updates both Room and the live `PrefixTrieDictionary` snapshot safely under a mutex.
