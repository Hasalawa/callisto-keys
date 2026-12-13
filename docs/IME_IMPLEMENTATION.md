# Callisto Keys IME Implementation Guide

## 1. Input View Rendering Strategy Decision

### Options Evaluated
1. **`ComposeView` inside `InputMethodService`**: Requires manually attaching `ViewTreeLifecycleOwner`, `ViewTreeViewModelStoreOwner`, and `ViewTreeSavedStateRegistryOwner` to the IME `Dialog` decor view, managing `WindowRecomposer` disposal across `onFinishInputView`/`onDestroy`, and incurring Compose slot-table overhead for ~35 rapidly invalidating key tiles.
2. **Modular Custom Android View Architecture (Selected)**: Composes focused single-responsibility Views inside a `FrameLayout` root (`CallistoKeyboardView` → `KeyboardToolbarView` + `KeyboardGridView` → recycled `KeyTileView`s + `KeyPopupOverlayView` + `KeyboardIconRenderer` + `KeyboardTouchCoordinator` + `KeyboardFeedbackController`).

### Why Custom Views Were Selected for the IME Surface
- **Zero-Allocation Drawing**: `KeyTileView`, `KeyboardToolbarView`, `KeyPopupOverlayView`, `KeyboardIconRenderer`, and `KeyboardBackgroundRenderer` pre-allocate `Paint`, `RectF`, `Matrix`, and share process-wide cached `Typeface` instances (`CallistoTypefaces`).
- **Lazy Feedback Lookup & Memory Trim**: `KeyboardFeedbackController` resolves `AudioManager` lazily so initial view construction incurs zero Binder latency when key sounds are disabled; `CallistoKeyboardView.releaseCachedResources()` recycles cached background bitmaps cleanly during `onTrimMemory` and `onDestroy`.
- **Layout Identity Fast-Path & Zero-Relayout Toolbar**: `KeyboardGridView.renderLayout` checks reference equality (`if (layoutModel === newLayout) return`) so transient popup hovers and cursor updates skip tile rebinding completely. `KeyboardToolbarView` hosts a fixed-bounds `FixedToolbarSlot` that toggles visibility (`INVISIBLE`/`VISIBLE`) and relayouts suggestion pills, inline Sentence Assist, and inline Voice Typing strips in-place with bounds locked, plus a right-cluster `ToolbarMicButton` (`KeyIcon.MICROPHONE`), ensuring `CallistoKeyboardView.isLayoutRequested == false` during active typing, popup previews, live suggestion updates, and voice state changes.
- **Compact Window Bounding**: `CallistoKeyboardService` and `CallistoKeyboardView` measure inside compact height constraints instead of expanding to full screen (`Requested w=1080 h=907` verified on Android 15 `1080x2400`).
- **Deterministic Multi-Pointer & Gesture Routing**: `KeyboardTouchCoordinator` delegates timing to coroutine-based `KeyGestureHandler` (`LongPressHandler` + `RepeatHandler`), handles overlapping two-thumb taps, slide-to-select popups, and Spacebar horizontal cursor dragging.
- **Edge-to-Edge Safe Insets & Accessibility**: `CallistoKeyboardView` applies bottom `WindowInsetsCompat.Type.navigationBars()` padding, while `KeyTileView` and `KeyboardToolbarView` configure `AccessibilityDelegateCompat` `Button` roles, `stateDescription`, and `ACTION_LONG_CLICK` support.

## 2. IME Lifecycle (`CallistoKeyboardService`)

1. `onCreate()`: Initializes `SupervisorJob` `serviceScope`, `AndroidInputConnectionBridge`, `TextEditingController`, `KeyActionDispatcher`, `KeyEventProcessor`, and `HardwareKeyHandler`; warms `SinhalaDictionaryRepository` and `PersonalDictionaryRepository.warmSnapshot()` asynchronously; combines `ObserveKeyboardPreferencesUseCase()` with `ThemeRepository.observeActiveTheme()` to push live theme/layout/feedback/AI/voice settings changes without restarting the IME; collects `VoiceInputManager.snapshot` & guarded `VoiceInputManager.commitEvents`; and launches a `flatMapLatest` AI trigger pipeline so rapid keystrokes cancel stale remote requests ("switch first, wait second").
2. `onCreateInputView()`: Instantiates `CallistoKeyboardView(this, externalScope = serviceScope, fullScreenOverlaySupported = true)`, applies the current `KeyboardTheme` + `KeyboardPreferences`, wires voice toolbar callbacks, and connects `onKeyboardEvent = { eventProcessor.process(it) }`.
3. `onStartInput(attribute, restarting)`: Cancels active touches, updates `currentInputSessionToken` & `VoiceInputManager.updateContext(...)` (cancelling active recording if switching into another field or password), and dispatches `KeyboardEvent.SessionStarted(EditorInfoMapper.map(attribute), restarting)`.
4. `onStartInputView(info, restarting)`: Refreshes permission return / revocations (`refreshAfterPermissionReturn`, `onPermissionRevoked`), dispatches `SessionStarted` + `SessionVisible`, and refreshes theme/layout/voice UI before display.
5. `onFinishInputView(finishingInput)`: Cancels any active voice session (`voiceInputManager.cancel()`), calls `cancelActiveTouches()` (cancelling all coroutine repeat/long-press jobs), and dispatches `KeyboardEvent.SessionFinished`.
6. `onUpdateSelection(...)`: Dispatches `KeyboardEvent.SelectionChanged(newSelStart, newSelEnd, selectedText, textBeforeCursor)` only when selection state requires non-sensitive context/Sentence Assist updates, keeping `CursorController`, `SelectionController`, and smart prediction context synchronized without logging user text.
7. `onKeyDown` / `onKeyUp`: Filters out soft-keyboard synthetic events (`FLAG_SOFT_KEYBOARD`) and routes physical keyboard events to `HardwareKeyHandler` without duplicating printable text commits.
8. `onConfigurationChanged(newConfig)`: Cancels active touches and triggers re-layout for orientation/density changes.
9. `onTrimMemory(level)` / `onDestroy()`: Cancels active touches, calls `keyboardView?.releaseCachedResources()` on trim/teardown, nulls `keyboardView`, and cancels `serviceScope`.

## 3. InputConnection Safety (`AndroidInputConnectionBridge`)

`AndroidInputConnectionBridge` wraps every `InputConnection` call (`commitText`, `setComposingText`, `finishComposingText`, `deleteSurroundingText`, `deleteSurroundingTextInCodePoints`, `getTextBeforeCursor`, `getTextAfterCursor`, `getSelectedText`, `setSelection`, `sendKeyEvent`, `performEditorAction`) in null-safe `runCatching` guards and never logs user text or retrieved surrounding characters.

## 3.1 Multilingual Composing & Language Switching Lifecycle

- **`SINHALA_PHONETIC`**: Letters update `ComposingState.latinBuffer`, compute Sinhala Unicode via `TransliterationEngine`, and push live underlined previews via `setComposingText(text, 1)` without inserting duplicate characters. Space, punctuation, Enter, candidate chip tap, cursor movement, or mode switch commit or finish composing cleanly before continuing.
- **`SINHALA_DIRECT`**: Keys emit Sinhala Unicode directly from `SinhalaDirectLayout`; optional prefix dictionary suggestions update `KeyboardToolbarView` candidates cleanly.
- **Smart Suggestions, Autocorrect & Sentence Assist (`Phase 5`)**:
  - English typing maintains `ComposingState.englishBuffer` + `textBeforeCursorWindow` and evaluates local `SuggestionEngine` candidates instantaneously on each keystroke while dispatching asynchronous optional AI refreshes via `aiTriggerFlow`.
  - In `CONSERVATIVE` / `BALANCED` modes, Space/punctuation can apply high-confidence non-personal corrections via `KeyAction.ReplaceBeforeCursor` while saving `UndoAutocorrectState`; an immediate Backspace (`UndoLastAutocorrect`) restores the exact typed word and cancels suppression for that token.
  - Inline Sentence Assist (`✦ Fix`) opens rewrite/grammar strips inside `FixedToolbarSlot` (`Fix Grammar`, `Fix Spelling`, `Improve`, `Shorter`, `Professional`, `Friendly`) and applies `ApplySentenceAssist` only on explicit tap.
- **Voice Typing & Guarded InputConnection Commit (`Phase 6`)**:
  - Tapping the toolbar Microphone (`ToolbarMicButton`) checks `RECORD_AUDIO` via `VoicePermissionManager`; if missing, launches `VoicePermissionActivity` cleanly via package-scoped `com.callisto.keys.action.REQUEST_VOICE_PERMISSION`.
  - When granted, `VoiceSessionController` starts `AndroidSpeechRecognitionProvider` (`SpeechRecognizer`), streams `LISTENING`, `PARTIAL_RESULT` live previews, and `FINAL_RESULT` into `FixedToolbarSlot`, and commits text via `AndroidInputConnectionBridge.commitText` only after `VoicePrivacyGuard.canCommitTranscript` confirms the original editor `inputSessionToken` is still active and non-sensitive.
- **Clipboard Panel Integration (`Phase 7`)**:
  - `ToolbarClipboardButton` (`KeyIcon.CLIPBOARD`) sits beside the microphone button in `KeyboardToolbarView`. `CallistoKeyboardView` swaps `gridView` ↔ `KeyboardClipboardPanelView` (`VISIBLE`/`INVISIBLE`) inside a shared `panelHostFrame` without changing keyboard height or shifting `onComputeInsets`.
  - Tapping Search inside the clipboard panel switches `FixedToolbarSlot` to `clipboardSearchScrollView` while keeping `gridView` interactive so `CallistoKeyboardService.handleClipboardSearchEvent` can filter English, Sinhala Direct, and mixed-script entries live without modifying the target app's editor.
  - `CallistoKeyboardService` starts `AndroidClipboardDataSource` observation only between `onStartInputView` and `onFinishInputView`/`onDestroy`, runs background expiry maintenance on `Dispatchers.IO`, and guards `ClipboardPasteRequest` execution via `ClipboardSecurityManager.canPaste(expectedSessionToken, currentInputSessionToken, isSensitive)`.
- **Unified Media Panel & `commitContent` (`Phase 8`)**:
  - `ToolbarMediaButton` (`KeyIcon.EMOJI`) sits alongside `ToolbarClipboardButton` and `ToolbarMicButton`; tapping it toggles `KeyboardMediaPanelView` (mutually exclusive with `KeyboardClipboardPanelView`) inside `CallistoKeyboardView.PanelHostFrame`, which constrains `mediaPanelView` and `clipboardPanelView` to `EXACTLY gridView.measuredHeight` so tab switches across Emoji, GIF, and Stickers never alter keyboard height.
  - Searching inside the media panel activates `mediaSearchScrollView` inside `FixedToolbarSlot` while routing key presses through `CallistoKeyboardService.handleMediaSearchEvent` (with UTF-16 code-point-safe Backspace).
  - Emoji clicks commit Unicode text directly via `AndroidInputConnectionBridge.commitText` (blocked on sensitive fields); GIF and Sticker selections verify `inputSessionToken`, `EditorConfiguration.isSensitive`, `EditorInfoCompat.getContentMimeTypes`, and confined `FileProvider` URIs (`com.callisto.keys.media.fileprovider`) before calling `InputConnectionCompat.commitContent` with `INPUT_CONTENT_GRANT_READ_URI_PERMISSION`, surfacing explicit **Share App** / **Copy Link** fallback actions when editors reject rich content.

## 4. Manifest & Subtype Registration

Registered in `keyboard/service/src/main/AndroidManifest.xml`:
- `android:permission="android.permission.BIND_INPUT_METHOD"` (system-enforced binding permission; never requested from user).
- `android:exported="true"`.
- `<intent-filter>` with `android.view.InputMethod`.
- `<meta-data android:name="android.view.im" android:resource="@xml/method" />` declaring `en_US` (`English (US) · QWERTY`) and `si_LK` (`Sinhala · Direct & Phonetic`) subtypes.
