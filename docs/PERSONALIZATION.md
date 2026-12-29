# Callisto Keys — Intelligent Personalization Engine (Phase 10)

## Overview
Phase 10 introduces an offline, local-first personalization engine (`:core:personalization` + `:feature:personalization`) that adapts suggestion ranking, preferred emoji ordering, and user-approved keyboard recommendations while maintaining strict privacy guarantees.

## Architecture
- **`:core:personalization`** (pure Kotlin JVM module, zero Android UI dependencies):
  - `domain/model`: `PersonalizationSettings`, `SuggestionFeedbackRecord`, `TypingBehaviorStats`, `AdaptiveRecommendation`, `RecommendationRecord`, `UserKeyboardPreference`, `ResettablePreference`, `PersonalizationResetScope`, `MediaPersonalizationSummary`, `PersonalizationProfile`, `PersonalizationEvent`.
  - `domain/repository`: `TypingBehaviorRepository` (+ `InMemoryTypingBehaviorRepository`), `PersonalizationRepository`.
  - `domain/engine`:
    - `PersonalizationPolicy`: Strict privacy gates + token sanitization.
    - `SuggestionRankingPersonalizer`: Implements `SuggestionPersonalizationHook` (acyclic hook inside `:core:ai`).
    - `AdaptiveSettingsManager`: Pure recommendation-first evaluator (zero silent mutations).
    - `PersonalizationEventProcessor`: 250 ms event deduplication + policy-gated aggregation.
    - `PersonalizationEngine`: Central orchestrator for events, ranking, profiles, approvals/reverts, and scoped resets.
  - `domain/usecase`: `RecordSuggestionFeedbackUseCase`, `GetPersonalizedSuggestionsUseCase`, `GetPersonalizationProfileUseCase`, `UpdateKeyboardPreferenceUseCase`, `ResetPersonalizationUseCase`.
- **`:feature:personalization`** (Android Compose library with Hilt/KSP):
  - `PersonalizationDashboardScreen` (`CallistoRoutes.PERSONALIZATION_DASHBOARD`) — My Keyboard, Typing Preferences, Learning Preferences, Privacy-Safe Insights, Adaptive Recommendations, and granular Reset Controls.
  - `PersonalizationSettingsScreen` (`CallistoRoutes.PERSONALIZATION_SETTINGS`) — all 7 learning toggles, Personal Dictionary shortcut, individual preference resets, and Clear Learning Data dialog.
  - `AdaptiveRecommendationCard` — displays current vs. suggested setting, reason, Apply, Dismiss, and Undo.
- **`:data`**:
  - `CallistoDatabase` bumped `version = 5 → 6` with explicit `MIGRATION_5_6` adding:
    - `personalization_suggestion_feedback` (bounded to 500 entries by `lastUpdatedAt`)
    - `personalization_behavior_counters` (aggregate language, layout, symbol, emoji category, and summary counters)
    - `personalization_recommendations` (status + reversible `previousValue`)
  - `RoomTypingBehaviorRepository` exposes volatile in-memory snapshots (`feedbackSnapshot`, `behaviorStatsSnapshot`, `recommendationsSnapshot`) so keypress ranking never performs main-thread SQLite I/O.
  - `RoomPersonalDictionaryRepository` extended with `updateWord(...)` and `clearAll()`.
- **`:core:media`**:
  - Reuses existing `EmojiRepository`, `StickerRepository`, and `GifRepository` (zero duplicate storage). `CallistoMediaManager` toggles log-dampened frequency ordering and restores `preferredEmojiCategory` when `personalizationEnabled && personalizedEmojiOrderingEnabled`.

## Personalization Ranking Algorithm
`SuggestionRankingPersonalizer` runs synchronously on volatile snapshots right after `SuggestionRanker.rank(...)`:
- Disabled immediately when `!personalizationEnabled`, `!personalizedSuggestionsEnabled`, or `isSensitiveField`.
- Keeps `SuggestionType.EXACT_INPUT` anchored so the user's literal typed text is never hijacked.
- Applies a bounded additive delta clamped to `[-0.12, +0.18]`:
  - `positive = ln(1 + accepted + swipeAccepted * 1.2) * 0.085`
  - `negative = ln(1 + rejected + corrected * 1.1) * 0.065`
  - `decay = exp(-ageDays / 14.0)`
  - `delta = clamp((positive - negative) * decay, -0.12, +0.18)`
- Normalizes Sinhala tokens via `SinhalaNormalizationService` before lookup for accurate Sinhala & mixed Sinhala-English behavior.

## Adaptive Recommendations (Recommendation-First)
- **Default language**: Suggests switching `defaultLanguageMode` after ≥ 8 session samples when one language exceeds 72% usage and differs from the current default.
- **Autocorrection softening**: Suggests relaxing `BALANCED → CONSERVATIVE → OFF` after ≥ 5 reverted autocorrections.
- **Swipe auto-insert**: Suggests enabling auto-insert after ≥ 10 manual swipe selections when swipe typing is enabled and auto-insert is off.
- Every recommendation stores `previousValue` when applied so clicking **Undo** restores the exact prior setting. Dismissed recommendations never re-nag until the user resets recommendations.

## Privacy Guarantees
- 100% local on-device storage (DataStore + Room). Zero cloud sync, telemetry, or remote AI learning.
- Disabled automatically in password, PIN, sensitive, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields.
- `PersonalizationPolicy.sanitizeCandidateToken(...)` rejects multi-word strings, blanks, strings > 40 chars, URLs/emails/Bearer tokens, and digit-heavy OTP/card/PIN strings (`digitCount >= 4` or `digitCount >= letterCount`).
- Never logs raw keystrokes or stores full messages/conversations.

## Reset & Deletion Semantics
- **Ranking only**: Clears `personalization_suggestion_feedback`; keeps personal dictionary, stats, themes, and settings.
- **Typing stats only**: Clears `personalization_behavior_counters`.
- **Recommendations only**: Clears `personalization_recommendations`.
- **Personal dictionary only**: Clears `personal_dictionary` (separate confirmation).
- **All personalization**: Clears feedback, stats, and recommendations and resets the 8 personalization toggles to defaults while keeping themes and personal dictionary intact unless explicitly cleared.

## Real-Device Testing Checklist
1. Open **Dashboard → Personalization Hub** and verify your active theme, language, height, emoji counts, and personal dictionary count match reality.
2. Tap a suggestion repeatedly in English and Sinhala; verify it gradually nudges higher without displacing your exact typed word.
3. Toggle **Personalized suggestions** off in **Personalization Settings** and confirm dictionary-default ordering returns immediately.
4. Edit, export (TSV), import, and delete an entry in **Personal Dictionary** (including a Sinhala Unicode word).
5. Focus a password field and verify zero new feedback entries appear in **Personalization Hub → Tracked suggestion tokens**.
6. Apply an adaptive recommendation, verify the keyboard updates, and tap **Undo** to confirm the prior setting is restored.
7. Run **Reset learned suggestion ranking** and verify personal dictionary entries and theme remain untouched.
