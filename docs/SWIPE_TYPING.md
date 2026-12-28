# Callisto Keys — Swipe Typing Engine (Phase 9)

## Overview
Phase 9 adds a fully offline, privacy-first swipe typing engine integrated directly into `CallistoKeyboardService` and the custom `KeyboardGridView` rendering pipeline.

- **English swipe typing**: **Stable** offline support backed by a curated lexicon (`dictionaries/en_swipe_v1.tsv`), `EnglishSeedDictionary`, and the user's local personal dictionary.
- **Sinhala swipe typing (`සිං Ph` & `සිං`)**: **Experimental** (opt-in behind **Settings → Typing → Swipe Typing → Sinhala swipe typing (Experimental)**, default `OFF`). Normal Sinhala Direct and Sinhala Phonetic tap typing remain unchanged and always active.

## Architecture
- `:keyboard:swipe` (pure-Kotlin JVM module, zero Android UI dependencies):
  - `domain/model`: `GesturePoint`, `NormalizedPoint`, `KeyBounds`, `KeyboardGeometry`, `GesturePath`, `SwipeCandidate`, `GestureResult`, `SwipeConfiguration`, `SwipeScoringWeights`.
  - `domain/recognizer`: `KeyHitTester`, `GestureNormalizer`, `KeyPathExtractor`, `GestureTracker`, `SwipeGestureRecognizer`.
  - `data/dictionary`: `LocalDictionaryDataSource`, `DictionaryIndexer`, `WordFrequencyStore`.
  - `data/repository`: `SwipeDictionaryRepositoryImpl` (bound via Hilt in `:data/di/DataModule.kt`).
  - `domain/decoder`: `CandidateGenerator`, `CandidateRanker`, `DefaultSwipeDecoder` (with 64-entry bounded LRU cache).
  - `domain/usecase`: `DecodeSwipeGestureUseCase`, `RankSwipeCandidatesUseCase`.
- `:keyboard:presentation`:
  - `GestureTrailOverlayView`: Allocation-free Canvas Bezier trail fading out over 180 ms using the active theme's accent color.
  - `SwipeGestureController`: Owns per-gesture `GestureTracker`, guards against sensitive fields, non-alphabet modes, and active overlays/voice recording.
  - `KeyTileView`: Subtle accent tint + border highlight for keys traversed during an active swipe.
  - `KeyboardGridView`: Emits measured `KeyboardGeometry` on `onLayout` and `rebindTiles` (zero hardcoded coordinates).
  - `KeyboardTouchCoordinator`: Cleanly distinguishes taps, two-thumb typing, Spacebar cursor drags, Backspace repeats, long-press popups, and swipes.
- `:keyboard:service`:
  - `SwipeCandidateController`: Runs `DecodeSwipeGestureUseCase` off the main thread (`dispatcherProvider.default`), cancels obsolete jobs, validates `inputSessionToken`, applies capitalization & leading-space rules, and dispatches `SwipeWordCommitted` or `SwipeCandidatesReady`.
- `:feature:settings`:
  - `SwipeSettingsScreen` & `SwipeSettingsViewModel` backed by DataStore preferences (`CallistoPreferencesDataSource`).

## Gesture Recognition & Decoding Algorithm
1. **Tracking**: `GestureTracker` records up to `256` deduplicated points on a single non-repeatable, non-cursor-drag pointer. Swipe activates only once distance ≥ `effectiveMinDistancePx` and at least `2` distinct swipeable keys are crossed.
2. **Preprocessing**: `GestureNormalizer` filters tiny jitter, applies 0/1/2 smoothing passes (`LOW`/`MEDIUM`/`HIGH`), converts coordinates into key-unit space (`keyUnitPx`), resamples uniformly to `24` points by arc length, and computes a centroid-centered, unit-span shape signature.
3. **Key-Path Extraction**: `KeyPathExtractor` produces deduplicated visited key sequences and inflection keys (direction turn ≥ `38°` or dwell ≥ `55 ms`).
4. **Candidate Lookup**: `DictionaryIndexer` stores inverted `(startKey, endKey)` buckets. `CandidateGenerator` inspects up to 4 keys around the start and end points (`proximityRadiusKeyUnits`) without scanning the full lexicon.
5. **Weighted Ranking** (`SwipeScoringWeights`):
   - Banded DTW location distance (`band = 4`, key-unit space) + endpoint accuracy (`0.40`).
   - Translation/scale-invariant shape curve similarity (`0.22`).
   - Ordered key-sequence + inflection coverage with missed-key guard (`0.20`).
   - Dictionary frequency + personal dictionary bonus + local acceptance boost (`0.14`).
   - Local offline `NextWordPredictor` context bonus (`0.04`).
6. **Low-Confidence Handling**:
   - `< 0.27`: Rejected (`LOW_CONFIDENCE`), no text inserted.
   - `0.27 .. 0.42`: Returned as `SwipeCandidatesReady` (shown in suggestion bar without auto-insertion).
   - `>= 0.42` with auto-insert enabled: Inserted via `SwipeWordCommitted`; tapping any alternative chip replaces the inserted word in place via `ReplaceBeforeCursor`.

## Dictionary Source & Licensing
- **Asset**: `keyboard/swipe/src/main/resources/dictionaries/en_swipe_v1.tsv` (`DICTIONARY_VERSION = 1`).
- **Provenance**: Original curated frequency list authored for Callisto Keys (merged at runtime with `EnglishSeedDictionary` and the user's on-device personal dictionary). No third-party dictionary dumps or copyrighted corpora are bundled.
- **Sinhala**: Reuses the verified `SinhalaSeedDictionary` offline dataset (`SinhalaNormalizationService` + `TransliterationEngine`).

## Sinhala Swipe Status & Known Limitations
- **Status**: **Experimental** (disabled by default; enable in **Settings → Typing → Swipe Typing**).
- **Phonetic mode (`සිං Ph`)**: Decodes Latin QWERTY gestures against verified Singlish→Sinhala entries and enriches top matches with rule-based transliteration variants plus strong English fallbacks for mixed typing.
- **Direct mode (`සිං`)**: Maps Sinhala Unicode words to physical Page-1 host keys of `SinhalaDirectLayout` (decomposing split vowel signs `ො`/`ෝ`/`ෞ` and collapsing Page-2/popup alternatives while ignoring ZWJ/ZWNJ).
- **Limitations**:
  - Smaller offline Sinhala vocabulary compared to English.
  - Words relying heavily on Page-2 aspirates/sanyaka letters collapse onto Page-1 host keys, reducing disambiguation precision.
  - Multi-word phrases and real-device thumb kinematics for Sinhala require further real-world dataset tuning before promoting out of experimental.

## Privacy & Security
- 100% local on-device gesture decoding; zero network calls or new permissions.
- Disabled automatically in password, PIN, and sensitive input fields (no tracking, no trail, no decoding, no suggestions).
- Raw gesture coordinates and typed words are never logged or persisted.
- Only bounded in-memory acceptance counters (max 500 entries) boost future swipe rankings during the session.

## Real-Device Testing Checklist
1. Open any text app (Messages, Notes, Chrome), tap individual letters to confirm normal tap typing and two-thumb speed remain crisp.
2. Slide smoothly across `h → e → l → l → o` and confirm `hello` inserts with an accent trail fading out cleanly in 180 ms.
3. Tap an alternative suggestion chip right after a swipe and confirm it replaces the inserted word without duplicating text.
4. Slide across `don't` / `I'm` and verify apostrophe contractions appear and capitalize cleanly at sentence start.
5. Drag across Spacebar (cursor move), hold Backspace (repeat delete), hold top-row key (digit popup), and open Emoji/GIF/Sticker/Clipboard/Voice panels to confirm zero conflicts.
6. Focus a password field and verify swipe trail and swipe insertion are completely disabled.
7. Enable **Settings → Typing → Swipe Typing → Sinhala swipe typing (Experimental)** and test `mama`, `kohomada`, and `amma` on `සිං Ph`.
