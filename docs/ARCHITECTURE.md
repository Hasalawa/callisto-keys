# Callisto Keys Architecture

## 1. Architectural Principles

Callisto Keys follows **Clean Architecture** and **MVVM** across 20 Gradle modules with a strict directed acyclic dependency graph (`Presentation → Domain ← Data`).

```
                      +-------------------+
                      |       :app        |
                      +---------+---------+
                                |
       +------------------------+------------------------+
       |                        |                        |
       v                        v                        v
+--------------+      +------------------+      +------------------+
| :feature:*   |      | :keyboard:service|      |      :data       |
+------+-------+      +--------+---------+      +--------+---------+
       |                       |                         |
       |              +--------+---------+               |
       |              v                  v               |
       |   +---------------------+ +------------------+  |
       |   |:keyboard:presentation| | :keyboard:engine |  |
       |   +----------+----------+ +--------+---------+  |
       |              |                     |            |
       +--------------+----------+----------+------------+
                                 |
                                 v
                           +-----------+
                           |  :domain  |  (Pure Kotlin JVM)
                           +-----+-----+
                                 |
                                 v
                           +-----------+
                           |:core:common| (Pure Kotlin JVM)
                           +-----------+
```

## 2. Layer Responsibilities

### Core Layer (`:core:*`)
- **`:core:common`**: Pure-Kotlin primitives (`AppResult`, `DispatcherProvider`, `TimeProvider`, `CallistoLogger`).
- **`:core:ai`**: Pure-Kotlin AI & suggestion intelligence module (`SuggestionEngine`, `EnglishSeedDictionary` / `EnglishPrefixTrie`, `AutocorrectionEngine`, `NextWordPredictor`, `GrammarCorrectionEngine`, `SuggestionRanker`, `SuggestionCache`, `ContextBuilder`, `AIPrivacyManager`, `PersonalDictionaryRepository`, `SuggestionRepository`, and provider-neutral `AIProvider` / `DisabledAIProvider` / `RemoteAIProvider`) — see [docs/AI_SYSTEM.md](AI_SYSTEM.md).
- **`:core:clipboard`**: Modular clipboard history & snippets core (`CallistoClipboardManager`, `ClipboardHistoryManager`, `ClipboardValidator`, `ClipboardSecurityManager`, `ClipboardFormatter`, `SystemClipboardDataSource`, `AndroidClipboardDataSource`, `ClipboardModule`) — see [docs/CLIPBOARD.md](CLIPBOARD.md).
- **`:core:designsystem`**: Centralized design tokens (`CallistoColorTokens`, `KeyboardVisualTokens`), dual light/dark `CallistoTheme`, `CallistoSpacing`, `CallistoShapes`, `CallistoMotion`, reusable Compose components (`CallistoButton`, `CallistoCard`, `CallistoSlider`, `CallistoColorPicker`, `CallistoSegmentedControl`, `CallistoBottomSheet`, `CallistoDialog`, `CallistoThemePreview`, `CallistoSettingsItem`), and `ImeSystemActions`.
- **`:core:language`**: Pure-Kotlin Sinhala transliteration engine (`RuleBasedSinhalaTransliterationEngine`), rule definitions (`SinhalaTransliterationRules`), Unicode normalization (`SinhalaNormalizationService`), `SinhalaSeedDictionary`, in-memory `PrefixTrieDictionary`, and `WordCandidateProvider` (`OfflineWordCandidateProvider`).
- **`:core:media`**: Modular Phase 8 media core (`CallistoMediaManager`, `UnicodeEmojiCatalog`, `EmojiSkinToneMapper`, `GifProvider`, `ConfigurableGifProvider`, `HttpGifRemoteDataSource`, `GifUrlValidator`, `OriginalStickerRenderer`, `MediaCacheManager`, `RichContentSupportChecker`, `MediaContentInserter`, `MediaModule`) — see [docs/MEDIA_SYSTEM.md](MEDIA_SYSTEM.md).
- **`:core:preferences`**: Singleton `DataStore<Preferences>` (`callisto_keys_preferences.preferences_pb`) with `ReplaceFileCorruptionHandler`, shared safely across `MainActivity` and `CallistoKeyboardService`.
- **`:core:testing`**: `MainDispatcherRule`, `FakeTimeProvider`, `FakeKeyboardPreferencesRepository`, and `FakeImeStatusRepository`.
- **`:core:voice`**: Modular speech-to-text engine (`VoiceInputManager`, `VoiceInputEngine`, `VoiceSessionController`, `VoiceTextProcessor`, `VoiceLanguageResolver`, `VoicePrivacyGuard`, `AndroidVoicePermissionManager`, `AndroidSpeechRecognitionProvider`, `VoiceModule`) — see [docs/VOICE_TYPING.md](VOICE_TYPING.md).

### Domain Layer (`:domain`)
- Pure Kotlin JVM module with zero Android framework imports.
- Models, repository interfaces, and 8 use cases governing preferences and system IME activation status.

### Data Layer (`:data`)
- **`KeyboardPreferencesRepositoryImpl`**: Wraps `CallistoPreferencesDataSource` on `dispatchers.io` (including Phase 5 AI, autocorrection level, suggestion count, and AI privacy preferences) and returns explicit `AppResult` outcomes.
- **`RoomSinhalaDictionaryRepository`**: Wraps Room `CallistoDatabase` and maintains an atomic `@Volatile PrefixTrieDictionary` cache for zero-blocking main-thread lookups.
- **`RoomPersonalDictionaryRepository`**: Wraps `CallistoDatabase` v3 (`personal_dictionary_entries`, `PersonalDictionaryEntity`, `MIGRATION_2_3`) and maintains a `@Volatile` in-memory snapshot (`warmSnapshot()`) for zero-latency keystroke checks.
- **`RoomClipboardHistoryRepository` & `RoomTextSnippetRepository`**: Wrap `CallistoDatabase` v4 (`clipboard_history` & `text_snippets` tables via `MIGRATION_3_4`) on `dispatchers.io` with indexed search, duplicate hash lookups, expiry pruning, and snippet usage counters.
- **`RoomEmojiRepository`, `RoomGifRepository` & `RoomStickerRepository`**: Wrap `CallistoDatabase` v5 (`media_emoji_usage`, `media_gif_items`, `media_sticker_usage`, `media_imported_stickers` tables via `MIGRATION_4_5`) on `dispatchers.io`.
- **`RoomThemeRepository`**: Merges `BuiltInThemes` with Room `custom_themes` (`CustomThemeEntity`) and `selectedThemeId` in DataStore to emit the active `KeyboardTheme` reactively.
- **`KeyboardBackgroundImageStorage`**: Implements `BackgroundImageImporter` using `ContentResolver` on `Dispatchers.IO` to downsample Photo Picker URIs cleanly into private `files/backgrounds/`.
- **`AndroidImeStatusRepository`**: Queries `InputMethodManager.enabledInputMethodList` and `Settings.Secure.DEFAULT_INPUT_METHOD` (plus `currentInputMethodInfo` on API 34+) and observes `Intent.ACTION_INPUT_METHOD_CHANGED`.

### Keyboard Layer (`:keyboard:*`)
- **`:keyboard:theme`**: Pure-Kotlin theme domain (`KeyboardTheme`, `BuiltInThemes`, `ThemeContrastValidator`, `ThemeManager`, `ThemeRepository`, `BackgroundImageImporter`).
- **`:keyboard:engine`**: Modular pure-Kotlin engine organized into `config/`, `state/`, `layout/`, `editing/`, `event/`, and `gesture/` — see [docs/KEYBOARD_ENGINE.md](KEYBOARD_ENGINE.md).
- **`:keyboard:presentation`**: Modular custom Android Views (`CallistoKeyboardView`, `KeyboardBackgroundRenderer`, `KeyboardToolbarView`, `KeyboardClipboardPanelView`, `KeyboardMediaPanelView`, `KeyboardGridView`, `KeyTileView`, `KeyPopupOverlayView`, `KeyboardIconRenderer`, `KeyboardTouchCoordinator`, `KeyboardFeedbackController`, `CallistoTypefaces`) and Compose preview (`CallistoKeyboardPreview`).
- **`:keyboard:service`**: Android `InputMethodService` (`CallistoKeyboardService`), `AndroidInputConnectionBridge`, `EditorInfoMapper`, and IME manifest/metadata registration.

### Feature Layer (`:feature:*`)
- **`:feature:onboarding`**: 2-step system activation guide + privacy summary.
- **`:feature:dashboard`**: Live IME readiness status, system launcher buttons, ephemeral typing sandbox, live themed keyboard preview, and navigation hub.
- **`:feature:themes`**: `ThemeStoreScreen` (10 built-in + custom themes grid, live preview bottom sheet, filter/search) and `CustomThemeStudioScreen` (color/background/shape studio + WCAG contrast check).
- **`:feature:settings`**: Categorized Settings (`All`, `Themes`, `Typing`, `AI`, `Voice`, `Clip`, `Media`, `Lang`, `More`), `PersonalDictionaryScreen` / `PersonalDictionaryViewModel`, `SnippetManagerScreen` / `SnippetManagerViewModel`, and `AboutScreen`.

## 3. Detailed Design Documents

- [Design System](DESIGN_SYSTEM.md)
- [Theme & Customization System](THEME_SYSTEM.md)
- [Keyboard Engine Architecture](KEYBOARD_ENGINE.md)
- [Dynamic Keyboard Layouts](KEYBOARD_LAYOUTS.md)
- [Interactions, Gestures & Text Editing](KEYBOARD_INTERACTIONS.md)
- [IME Service & InputConnection Strategy](IME_IMPLEMENTATION.md)
- [AI & Smart Suggestion System](AI_SYSTEM.md)
- [Voice Typing & Speech-to-Text](VOICE_TYPING.md)
- [Smart Clipboard & Text Snippets](CLIPBOARD.md)
- [Emoji, GIF & Sticker Media System](MEDIA_SYSTEM.md)
- [Sinhala Transliteration Engine](SINHALA_TRANSLITERATION.md)
- [Offline Sinhala Dictionary](SINHALA_DICTIONARY.md)
- [Privacy & Permission Audit](PRIVACY.md)
