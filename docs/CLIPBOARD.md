# Callisto Keys Smart Clipboard Manager & Snippets (Phase 7)

## 1. Architecture Overview

Phase 7 introduces `:core:clipboard` (`com.callisto.keys.core.clipboard`), integrated cleanly into `:data` (Room v4), `:keyboard:presentation`, `:keyboard:service`, `:feature:settings`, and `:app` without coupling clipboard business rules to Android Views or leaking clipboard text to AI/logging:

- **`model/ClipboardModels.kt`**: Defines `ClipboardItem`, `ClipboardItemType` (`PLAIN_TEXT`, `HTML_TEXT`, `URI_TEXT`), `ClipboardCategory` (`GENERAL`, `URL`, `EMAIL`, `PHONE`, `CODE`, `MULTILINE`), `TextSnippet`, `SnippetCategory`, `ClipboardTab` (`RECENT`, `PINNED`, `FAVORITES`, `SNIPPETS`), `ClipboardCaptureOutcome`, `ClipboardPasteRequest`, and `ClipboardState`.
- **`datasource/AndroidClipboardDataSource.kt`**: Lifecycle-scoped wrapper around Android's `ClipboardManager`.
- **`validation/ClipboardValidator.kt`**: Enforces plain-text validation, 20 KB UTF-8 cap (`20 * 1024` bytes), CRLF normalization without modifying Sinhala ZWJ/ZWNJ/combining marks or emoji sequences, SHA-256 deduplication hashing, surrogate-safe codepoint counts & previews, and local regex categorization.
- **`security/ClipboardSecurityManager.kt`**: Evaluates `ClipDescription.EXTRA_IS_SENSITIVE` (`android.content.extra.IS_SENSITIVE` fallback on API < 33), best-effort sensitive-pattern heuristics (OTPs, Luhn payment cards, JWTs, API keys/tokens, password-like tokens), paste session-token & password-field guards, and metadata-only log summaries.
- **`history/ClipboardHistoryManager.kt` & `ClipboardFormatter.kt`**: Handles deduplication/timestamp refresh, pinning (up to 25 pinned items preserved across cleanup), favoriting, delete + undo restoration, background expiration (`pruneExpired`), and max unpinned limits (`trimExcessUnpinned`).
- **`manager/CallistoClipboardManager.kt`**: `@Singleton` facade managing `StateFlow<ClipboardState>`, debounced search (`120ms`), `SharedFlow<ClipboardPasteRequest>`, clear-on-disable wipes, and IME lifecycle hooks.

## 2. Android Clipboard API Integration & OS Limitations

Android's `ClipboardManager` restricts background access starting in Android 10 (API 29) and adds visual copy toasts and `EXTRA_IS_SENSITIVE` in Android 13 (API 33):

1. **No Background Surveillance or Polling**: Callisto Keys does NOT run persistent background clipboard monitoring, does NOT declare `SYSTEM_ALERT_WINDOW` or Accessibility permissions, and never polls `ClipboardManager`.
2. **Lifecycle-Scoped Observation**: `AndroidClipboardDataSource.startObserving(...)` is called ONLY inside `CallistoKeyboardService.onStartInputView(...)` (and stopped immediately in `onFinishInputView(...)` and `onDestroy()`).
3. **Foreground / Focus Compliance**: On Android 10+, OS policies permit `ClipboardManager.getPrimaryClip()` only for the app currently holding window focus or the active default IME. When another app restricts access or Callisto Keys is not active in the foreground, copies made while the keyboard is closed are not guaranteed to be captured automatically; users can tap the explicit **`+`** button in the keyboard Clipboard panel whenever the IME is open to read/save the current primary clip.
4. **`SecurityException` & Non-Text Safety**: All `primaryClip` reads catch `SecurityException` / null states cleanly and return `ClipboardReadResult.Restricted`, `Empty`, or `Unsupported` (rejecting image/video/binary URIs without crashing).

## 3. Room Database v4 Schema & Encryption Evaluation

`CallistoDatabase` (`version = 4`, `MIGRATION_3_4`) adds two indexed tables in `data/local/ClipboardEntities.kt`:

- **`clipboard_history`**:
  - Columns: `id` (PK), `content`, `contentType`, `category`, `createdAt`, `updatedAt`, `isPinned`, `isFavorite`, `contentHash`, `source`, `previewText`, `isSensitive`, `characterCount`.
  - Indices: unique `index_clipboard_history_contentHash`, `index_clipboard_history_isPinned_updatedAt`, `index_clipboard_history_createdAt`.
- **`text_snippets`**:
  - Columns: `id` (PK), `title`, `content`, `category`, `createdAt`, `updatedAt`, `usageCount`, `isFavorite`.
  - Indices: `index_text_snippets_category_updatedAt`, `index_text_snippets_title`.

### Storage Encryption-at-Rest Evaluation
- Clipboard history and custom snippets are stored strictly locally in Android's app-private database directory (`callisto_keys.db`), protected by Linux UID app-sandbox isolation, device-level File-Based Encryption (FBE), and `android:allowBackup="false"`.
- Per-column cipher encryption was deliberately NOT added in Phase 7 because it prevents SQLite indexed prefix/substring `LIKE` queries (degrading debounced Sinhala/English search on large histories) and risks unrecoverable user data loss if an Android Keystore key is invalidated across OS/lock-screen resets without cloud recovery. This architecture can be augmented with SQLCipher/Keystore in a future opt-in vault release if needed.

## 4. Privacy & Paste Guarantees

- **Zero AI Sharing**: Clipboard items and snippets are never passed to `SuggestionEngine`, `ContextBuilder`, or `AIProvider`.
- **Zero Log Leakage**: Neither `CallistoLogger` nor `ClipboardSecurityManager` logs clipboard text, snippet content, or search queries (`safeLogSummary` logs outcome enums and character counts only).
- **Sensitive Field Protection**: `CallistoKeyboardService` hides the clipboard toolbar icon (`INVISIBLE`), blocks panel opening, and refuses `ClipboardPasteRequest` commits whenever `EditorConfiguration.isSensitive == true` or `expectedSessionToken != currentInputSessionToken`.
- **Automatic Cleanup**: Expired unpinned items older than `clipboardAutoCleanupDays` (default 7 days) and entries exceeding `clipboardMaxHistoryItems` (default 100) are pruned on `Dispatchers.IO`, while pinned entries and user-authored `TextSnippet`s are preserved until deleted manually or wiped via Settings.

## 5. Phase 7 Scope Boundaries

Out of scope in Phase 7: image/video/file clipboard history, cloud clipboard sync, cross-device sharing, automatic cloud backup, AI clipboard summarization/rewriting, and GIF support.
