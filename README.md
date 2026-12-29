# Callisto Keys

**Callisto Keys** (`com.callisto.keys`) is a privacy-first, modular, native Android Input Method Editor (IME) built with Kotlin, Jetpack Compose, Clean Architecture, Hilt, DataStore, and a low-latency custom Android View keyboard surface.

## Phase 1–8 Capabilities

Callisto Keys delivers a complete production-ready IME foundation (Phase 1), an advanced core keyboard engine & interaction system (Phase 2), a **Sinhala + English Multilingual Typing Engine** (Phase 3), **Premium UI, Themes & Keyboard Customization** (Phase 4), **AI-Powered Smart Suggestions & Intelligent Autocorrection** (Phase 5), **Multilingual Voice Typing & Speech-to-Text** (Phase 6), a **Privacy-First Smart Clipboard Manager & Text Snippets System** (Phase 7), and an **Integrated Emoji, GIF & Sticker Media System** (Phase 8), alongside customizable full-screen Falling Flowers & Hearts typing overlays:

- **Genuine Android IME (`InputMethodService`)** registered with `BIND_INPUT_METHOD`, `res/xml/method.xml`, and full lifecycle management (`onCreate`, `onCreateInputView`, `onStartInput`, `onStartInputView`, `onFinishInputView`, `onUpdateSelection`, `onKeyDown`/`onKeyUp`, `onConfigurationChanged`, `onDestroy`).
- **Predictable State Machine (`KeyboardStateReducer`)**: Immutable `KeyboardState` (`mode`, `shiftState`, `languageTag`, `editorConfiguration`, `cursorState`, `interactionState`, `layout`, `configuration`) with layout reference-identity preservation across transient popup/cursor/visibility events.
- **Dynamic Layout Engine (`KeyboardLayoutEngine`)**:
  - `AlphabetLayout`: QWERTY rows, top-row long-press digits `1`–`0`, Shift/Caps Lock styling, Spacebar cursor-drag key, context-aware `,`/`@`/`/` and `.` long-press punctuation popups.
  - `NumberLayout`: Digits `0`–`9`, arithmetic operators, punctuation, and `=\<` symbol toggle.
  - `SymbolLayout`: Brackets, currency symbols (`$ € £ ¥ ₹`), math/special symbols (`± × ÷ √ π`), and mode switches.
  - `NumericPadLayout`: Clean 4×4 `NUMBER_PAD` and `PHONE_PAD` (long-press `0` → `+`) without inappropriate text punctuation.
- **Advanced Shift & Caps Lock**: Single tap → `ONESHOT` (auto-resets after normal character commit), double-tap within 350ms or long-press Shift → `CAPS_LOCK`, and Shift state preservation across layout switches.
- **Coroutine Long-Press & Backspace Repeat (`KeyGestureHandler`)**: Lifecycle-safe `LongPressHandler` and `RepeatHandler` bound to the IME/View `CoroutineScope` with immediate cancellation on release, input finish, or destruction.
- **Unicode-Safe Editing & Cursor Navigation**:
  - `UnicodeGraphemeAnalyzer` preserves UTF-16 surrogate pairs, combining marks, variation selectors, keycaps, skin-tone modifiers, ZWJ emoji sequences, and flag pairs during deletion and cursor movement.
  - `DeleteController`, `CursorController`, `SelectionController`, and `TextEditingController` manage selection replacement, grapheme-safe Backspace, `setSelection` cursor movement with `DPAD_LEFT`/`DPAD_RIGHT` fallbacks, and safe multiline/action handling.
  - Dedicated accessible toolbar cursor buttons (`←` / `→`) plus Spacebar long-press/horizontal drag cursor navigation.
- **Hardware Keyboard Support (`HardwareKeyHandler`)**: Syncs physical Caps Lock and avoids duplicate character commits on pass-through physical typing.
- **Responsive UI, Safe Areas & Accessibility**: Portrait height presets (`200dp`–`284dp`), landscape height capping, Android 15 edge-to-edge bottom navigation-bar inset padding, cached `Typeface` instances (`CallistoTypefaces`), `KeyPopupOverlayView`, and `AccessibilityNodeInfoCompat` `Button` roles + `stateDescription`.
- **Companion Application (Jetpack Compose + Material 3)**: Animated Splash, 2-step Onboarding, Dashboard with live readiness + ephemeral Typing Sandbox + live interactive keyboard preview, Settings (DataStore + Sinhala/Language preferences), and About/Privacy.
- **Multilingual Typing (`:core:language`)**:
  - **English QWERTY (`EN`)**: Standard QWERTY layout preserving all Phase 2 Shift, Caps Lock, and editor-aware behaviors.
  - **Sinhala Direct (`සිං`)**: Dedicated 2-page Sinhala Unicode layout (`SinhalaDirectLayout`) keeping Direct key presses independent of phonetic transliteration.
  - **Sinhala Phonetic (`සිං Ph`)**: Deterministic longest-valid-match transliteration engine (`RuleBasedSinhalaTransliterationEngine`) updating live composing text via `InputConnection.setComposingText()` and committing cleanly on Space/punctuation/Enter/candidate selection.
  - **Mixed Sinhala + English Typing**: Compact toolbar switcher (`EN` | `සිං` | `සිං Ph` + Globe cycle key) switches modes mid-sentence without erasing existing text.
  - **Offline Sinhala Dictionary & Suggestions**: Room (`CallistoDatabase`) + lock-free in-memory `PrefixTrieDictionary` powering fast keystroke candidate suggestions (`OfflineWordCandidateProvider`) without main-thread SQLite I/O.
  - **Sinhala Unicode Safety**: `SinhalaNormalizationService` (NFC) + `UnicodeGraphemeAnalyzer` preserving Sinhala vowel signs, halant, `ZWJ` conjuncts (`ශ්‍රී`, `ක්‍ර`), `ZWNJ`, and emoji-adjacent clusters during cursor movement and Backspace.
- **Theme Engine & Customization (`:keyboard:theme`, `:feature:themes`)**:
  - **10 WCAG-Verified Built-In Themes**: `Callisto Midnight`, `Arctic Blue`, `Nebula Purple`, `Obsidian`, `Aurora`, `Minimal Light`, `Ocean`, `Emerald`, `Rose Gold`, and `Classic` (`BuiltInThemes`).
  - **Theme Store & Custom Theme Studio**: Interactive preview grid using live `CallistoThemePreview` components (no static screenshots), category & search filtering, color pickers, gradient/pattern/Android Photo Picker wallpaper backgrounds + dark overlay scrim, key geometry sliders, WCAG contrast validator + auto-fix, and Room v2 persistence (`CustomThemeEntity`).
  - **Layout, Haptic & Audio Customization**: Adaptive height presets (`200dp`–`284dp`) + custom height (`180dp`–`320dp`), width (`85%`–`100%`), key size, spacing, key shape (`Squared`/`Soft`/`Rounded`), font scale, tap preview popup toggle, haptic strength, and sound volume presets — applied reactively to the open IME without service restart.
- **Smart Suggestions, Autocorrection & Personal Dictionary (`:core:ai`)**:
  - **Unified Suggestion Engine**: Ranks English completions (`EnglishSeedDictionary` + `EnglishPrefixTrie`), Sinhala dictionary/transliteration candidates, Personal Dictionary entries, next-word predictions, and optional provider-neutral AI results (`AIProvider`) without overwriting user-entered words silently unless explicitly configured.
  - **English, Sinhala & Mixed Next-Word Prediction**: Offline `NextWordPredictor` trigram and bigram tables predict context-aware English, Sinhala, and mixed-language next words inside a compact zero-relayout `FixedToolbarSlot`.
  - **Intelligent Autocorrection & Undo**: `AutocorrectionEngine` supports `OFF`, `CONSERVATIVE`, and `BALANCED` modes using weighted Damerau-Levenshtein edit distance, 3+ repeated character collapse, contraction restoration, and one-tap Backspace revert (`UndoAutocorrectState`).
  - **Sentence & Grammar Assist (English)**: Inline toolbar `✦ Fix` / rewrite strip offers local grammar/spelling/tone improvements (`Fix Grammar`, `Fix Spelling`, `Improve`, `Shorter`, `Professional`, `Friendly`) while preserving original text until explicit tap approval.
  - **Local Personal Dictionary**: Room v3 (`personal_dictionary_entries`) + `@Volatile` snapshot protects custom names, English terms, and Sinhala vocabulary from unwanted autocorrection.
  - **Privacy-First AI Governance**: Remote AI defaults to **OFF** (`DisabledAIProvider`, `allowRemoteAiProcessing = false`) and is blocked across password, PIN, payment, `IME_FLAG_NO_PERSONALIZED_LEARNING`, and `TYPE_TEXT_FLAG_NO_SUGGESTIONS` contexts.
- **Voice Typing & Multilingual Speech-to-Text (`:core:voice`)**:
  - **Keyboard Microphone Control**: `ToolbarMicButton` + inline `FixedToolbarSlot` voice bar (`LISTENING`, live partial transcription, `■ Stop`, `✓ Insert` confirmation mode, `×` Cancel, friendly errors, and language switcher `සිං` / `EN-US` / `EN-GB` / `Sys` / `Auto`).
  - **Speech Recognition Abstraction**: `AndroidSpeechRecognitionProvider` behind `SpeechRecognitionProvider`, routing optional API 31+ `createOnDeviceSpeechRecognizer` cleanly without falsely claiming offline packs when unavailable.
  - **Guarded Permission & InputConnection Insertion**: Runtime-only `RECORD_AUDIO` via `VoicePermissionActivity`, monotonic `sessionId` stale-callback rejection, `VoiceTextProcessor` Sinhala NFC + mixed-script preservation, session-token field-switch protection, and password/sensitive blocking.
- **Falling Flowers & Hearts Visual Overlay**: Toggleable zero-relayout full-screen falling blossom and heart particles rendered over `onComputeInsets` touch-passthrough windows.
- **Smart Clipboard Manager & Custom Text Snippets (`:core:clipboard`)**:
  - **Keyboard Clipboard Panel (`KeyboardClipboardPanelView`)**: Accessible from `ToolbarClipboardButton` inside `CallistoKeyboardView` at the exact keyboard body height (zero height jump, full Phase 4 theme support), offering `Recent`, `Pinned`, `★ Fav`, and `Snippets` tabs, inline keyboard-driven search (`English`, `සිංහල`, mixed), manual `+` clip read, pause toggle, 2-step clear confirmation, and single-item delete + undo.
  - **Privacy & Sensitive Protection**: Lifecycle-scoped `ClipboardManager` observation respecting Android 10+ focus restrictions and `ClipDescription.EXTRA_IS_SENSITIVE`, best-effort heuristic exclusion for OTPs/cards/JWTs/API keys/password-like tokens, zero AI or log leakage, and automatic password-field paste blocking.
  - **Room v4 Persistence (`MIGRATION_3_4`) & Settings**: Separate `clipboard_history` (configurable cap, auto-expiry preserving pinned items) and `text_snippets` tables managed via `SettingsScreen` (`Clip` category) and `SnippetManagerScreen`.
- **Unified Emoji, GIF & Sticker Media System (`:core:media`)**:
  - **Emoji Picker**: CLDR-aligned Unicode emoji catalog across all 9 browse categories (`Smileys & Emotions` through `Flags`), English and Sinhala keyword search, `FREQUENTLY_USED` (frequency + recency sorting) and Favorites tracking, Fitzpatrick skin-tone modifiers preserving ZWJ sequences (`👩‍💻` → `👩🏽‍💻`), and Unicode-safe grapheme commitment.
  - **Provider-Independent GIF Discovery**: Bounded HTTPS-only `HttpGifRemoteDataSource` + `GifUrlValidator`, `ConfigurableGifProvider` (Off, Tenor, GIPHY, or Custom HTTPS Proxy) storing **zero API keys** inside the APK, 300ms debounced search cancellation, cursor pagination, duplicate suppression, and `LruCache` / bounded 20 MB disk cache.
  - **Built-In & Custom Stickers**: 3 original bilingual Sinhala & English PNG packs (`Greetings`, `Vibes`, `Lanka`) plus Android Photo Picker custom PNG imports stored in path-confined private storage.
  - **Rich Content Insertion (`InputConnectionCompat.commitContent`)**: Checks `EditorInfoCompat.getContentMimeTypes`, issues temporary read-granted `FileProvider` URIs (`com.callisto.keys.media.fileprovider`), blocks insertion on password/sensitive fields, and offers explicit **Share App** / **Copy Link** fallbacks when target apps reject rich content.

## Technology Stack

- **Language**: Kotlin 2.1.20 (JVM 17)
- **UI**: Jetpack Compose (Material 3 + dual Light/Dark `CallistoTheme`) for companion app + Custom Android Views (`CallistoKeyboardView`) for the IME surface
- **Architecture**: Clean Architecture + MVVM (`Presentation → Domain ← Data`) across 20 Gradle modules
- **DI**: Hilt 2.56.2 (KSP)
- **Async**: Kotlin Coroutines & Flow
- **Persistence**: Jetpack DataStore Preferences (local-only settings) + Room 2.7.1 (`CallistoDatabase` v5 with `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, and `MIGRATION_4_5` for Sinhala dictionary, custom themes, personal dictionary, clipboard history, text snippets, and emoji/GIF/sticker usage & imports) + `PrefixTrieDictionary` + `EnglishPrefixTrie` + downsampled local wallpaper storage (`KeyboardBackgroundImageStorage`)
- **Minimum SDK**: API 26 (Android 8.0) | **Target / Compile SDK**: API 35 (Android 15)
- **Testing**: JUnit 4, MockK, Coroutines Test, AndroidX Test, Compose UI Test

## Module Structure

| Module | Type | Responsibility |
| --- | --- | --- |
| `:app` | Android Application | Application class, Hilt entry point, `MainActivity`, navigation graph, splash screen |
| `:core:ai` | Kotlin JVM | Unified `SuggestionEngine`, `EnglishSeedDictionary` (`EnglishPrefixTrie`), `AutocorrectionEngine`, `NextWordPredictor`, `GrammarCorrectionEngine`, `SuggestionRanker`, `SuggestionCache`, `ContextBuilder`, `AIPrivacyManager`, `PersonalDictionaryRepository`, `SuggestionRepository`, provider-neutral `AIProvider` |
| `:core:clipboard` | Android Library | `CallistoClipboardManager`, `ClipboardHistoryManager`, `ClipboardValidator`, `ClipboardSecurityManager`, `ClipboardFormatter`, `AndroidClipboardDataSource`, repository contracts |
| `:core:common` | Kotlin JVM | `AppResult`, `DispatcherProvider`, `TimeProvider`, privacy-safe `CallistoLogger` |
| `:core:designsystem` | Android Library | `CallistoColorTokens`, `KeyboardVisualTokens`, dual light/dark `CallistoTheme`, reusable UI components (`CallistoButton`, `CallistoSlider`, `CallistoColorPicker`, `CallistoThemePreview`, etc.), `ImeSystemActions` |
| `:core:language` | Kotlin JVM | `RuleBasedSinhalaTransliterationEngine`, `SinhalaTransliterationRules`, `SinhalaNormalizationService`, `SinhalaSeedDictionary`, `PrefixTrieDictionary`, `OfflineWordCandidateProvider` |
| `:core:media` | Android Library | `CallistoMediaManager`, `UnicodeEmojiCatalog`, `EmojiSkinToneMapper`, `GifProvider`, `ConfigurableGifProvider`, `HttpGifRemoteDataSource`, `GifUrlValidator`, `OriginalStickerRenderer`, `MediaCacheManager`, `MediaContentInserter`, `RichContentSupportChecker` |
| `:core:preferences` | Android Library | Singleton `DataStore<Preferences>` & `CallistoPreferencesDataSource` |
| `:core:testing` | Android Library | `MainDispatcherRule`, `FakeTimeProvider`, fake repositories for tests |
| `:core:voice` | Android Library | `VoiceInputManager`, `VoiceInputEngine`, `VoiceSessionController`, `VoiceTextProcessor`, `VoiceLanguageResolver`, `VoicePrivacyGuard`, `VoicePermissionManager`, `AndroidSpeechRecognitionProvider` |
| `:domain` | Kotlin JVM | Pure domain models (`LanguageMode`, `SinhalaInputMethod`, etc.), repository interfaces, and use cases (zero Android imports) |
| `:data` | Android Library | `KeyboardPreferencesRepositoryImpl`, Room repositories (Sinhala dictionary, Personal dictionary, Clipboard/Snippets, Emoji/GIF/Stickers, Custom themes), `CallistoDatabase` (v5), `AndroidImeStatusRepository`, Hilt `DataModule` |
| `:keyboard:engine` | Kotlin JVM | Modular engine (`config/`, `state/`, `layout/`, `editing/`, `event/`, `gesture/`) |
| `:keyboard:theme` | Kotlin JVM | Pure-Kotlin theme engine (`KeyboardTheme`, `BuiltInThemes`, `ThemeContrastValidator`, `ThemeManager`, `ThemeRepository`, `BackgroundImageImporter`) |
| `:keyboard:presentation` | Android Library | `CallistoKeyboardView`, `KeyboardBackgroundRenderer`, `KeyboardToolbarView`, `KeyboardClipboardPanelView`, `KeyboardMediaPanelView`, `KeyboardGridView`, `KeyTileView`, `KeyPopupOverlayView`, `KeyboardTouchCoordinator`, `CallistoKeyboardPreview` |
| `:keyboard:service` | Android Library | `CallistoKeyboardService`, `AndroidInputConnectionBridge`, `EditorInfoMapper`, IME manifest & `method.xml` |
| `:feature:onboarding` | Android Library | `OnboardingScreen`, `OnboardingViewModel` |
| `:feature:dashboard` | Android Library | `DashboardScreen`, `DashboardViewModel` |
| `:feature:settings` | Android Library | Categorized `SettingsScreen` (`All`, `Themes`, `Typing`, `AI`, `Voice`, `Clip`, `Media`, `Lang`, `More`), `PersonalDictionaryScreen`, `SnippetManagerScreen`, `AboutScreen`, ViewModels |
| `:feature:themes` | Android Library | `ThemeStoreScreen`, `ThemeStoreViewModel`, `CustomThemeStudioScreen`, `CustomThemeStudioViewModel` |

## Development Setup & Build Instructions

```powershell
# Clean and run all unit tests
.\gradlew.bat clean testDebugUnitTest :core:ai:test :core:language:test :keyboard:theme:test :keyboard:engine:test :domain:test :core:common:test --console=plain

# Run Android lint across all modules
.\gradlew.bat lintDebug --console=plain

# Build debug APK
.\gradlew.bat assembleDebug --console=plain

# Run instrumentation tests on connected emulator or device
.\gradlew.bat connectedDebugAndroidTest
```

### Installing, Enabling, and Selecting Callisto Keys

1. Install `app\build\outputs\apk\debug\app-debug.apk`.
2. Open **Callisto Keys**, tap **Enable in Android Settings** (`Settings.ACTION_INPUT_METHOD_SETTINGS`), toggle **Callisto Keys** on, return, and tap **Select Callisto Keys** (`showInputMethodPicker()`).
3. Test in the Dashboard **Typing Sandbox** or any external Android app.

## Documentation

- [Architecture Overview](docs/ARCHITECTURE.md)
- [Design System](docs/DESIGN_SYSTEM.md)
- [Theme & Customization System](docs/THEME_SYSTEM.md)
- [IME Implementation Guide](docs/IME_IMPLEMENTATION.md)
- [Keyboard Engine Design](docs/KEYBOARD_ENGINE.md)
- [Dynamic Keyboard Layouts](docs/KEYBOARD_LAYOUTS.md)
- [Keyboard Interactions & Editing](docs/KEYBOARD_INTERACTIONS.md)
- [Privacy Architecture](docs/PRIVACY.md)
- [Security Architecture](docs/SECURITY.md)
- [Data Handling Inventory](docs/DATA_HANDLING.md)
- [Third-Party Services](docs/THIRD_PARTY_SERVICES.md)
- [AI & Smart Suggestion System](docs/AI_SYSTEM.md)
- [Voice Typing & Speech-to-Text](docs/VOICE_TYPING.md)
- [Smart Clipboard & Text Snippets](docs/CLIPBOARD.md)
- [Emoji, GIF & Sticker Media System](docs/MEDIA_SYSTEM.md)
- [Sinhala Transliteration Engine](docs/SINHALA_TRANSLITERATION.md)
- [Offline Sinhala Dictionary](docs/SINHALA_DICTIONARY.md)
- [Testing & Verification Report](docs/TESTING.md)

## Current Scope & Future Roadmap

Current notes and platform boundaries:
- Tenor and GIPHY direct integrations require configuring an HTTPS proxy endpoint in **Settings → Media** (or a developer-provided runtime API key); zero provider secrets are embedded inside the APK. Emoji and Stickers function 100% offline.
- Direct GIF/Sticker `commitContent` insertion requires target application support for `image/gif` or `image/png`; unsupported fields offer explicit **Share App** or **Copy Link** fallbacks instead of faking insertion.
- Live Sinhala spoken recognition and on-device offline speech packs depend on the physical Android device's installed Google/OEM Speech Services packs. Background clipboard capture on Android 10+ is restricted by OS focus rules when Callisto Keys is not active in the foreground.
- Cloud clipboard/history synchronization, AI clipboard rewriting, and swipe/glide typing remain out of scope.
