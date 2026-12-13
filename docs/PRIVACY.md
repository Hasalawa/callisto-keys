# Callisto Keys Privacy & Security Architecture

## 1. Core Privacy Guarantees

Callisto Keys treats every keystroke as strictly private user data:

1. **Strictly Scoped Network Permission**: `app/src/main/AndroidManifest.xml` declares `INTERNET` solely for explicit user-initiated Phase 8 GIF search/preview/download requests over HTTPS when a GIF provider or proxy is configured (`ACCESS_NETWORK_STATE` is not declared). Keystrokes, clipboard items, personal dictionary entries, and custom themes are never transmitted.
2. **Runtime-Only Microphone Access (`RECORD_AUDIO`)**: Declared solely for explicit tap-to-speak Phase 6 voice typing. Microphone capture runs only while a user-initiated voice session is active, stops immediately on release/cancel/field-switch/permission-revoke, and never records audio files or runs background listening.
3. **Zero Keystroke or Transcript Logging**: `CallistoLogger` and `VoicePrivacyGuard.sanitizeDiagnosticEvent` explicitly forbid logging typed text, spoken words, or editor contents. In release builds (`BuildConfig.DEBUG == false`), `AppModule` omits Android `Log` emission completely.
4. **Zero Keystroke Storage or History**: Typed characters and voice transcripts are forwarded directly to the host app's `InputConnection` and discarded. The in-app Dashboard Typing Sandbox is held strictly in ephemeral Compose state and is never written to DataStore or disk.
5. **Zero Analytics or Telemetry**: No crash-reporting SDKs, analytics trackers, or network clients are included in `libs.versions.toml`.
6. **No Invasive Permissions**: Callisto Keys never requests `BIND_ACCESSIBILITY_SERVICE`, `SYSTEM_ALERT_WINDOW`, `READ_CONTACTS`, storage, or foreground-service permissions.
7. **Backup Disabled**: `android:allowBackup="false"` is configured in `AndroidManifest.xml`.

## 2. Password & Sensitive Field Protection

`InputTypeClassifier` flags all password variations (`TYPE_TEXT_VARIATION_PASSWORD`, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `TYPE_TEXT_VARIATION_WEB_PASSWORD`, and `TYPE_NUMBER_VARIATION_PASSWORD`), PIN inputs, `IME_FLAG_NO_PERSONALIZED_LEARNING`, and `TYPE_TEXT_FLAG_NO_SUGGESTIONS`:
- Auto-capitalization flags are ignored (`ShiftState.OFF`).
- The IME toolbar displays `CALLISTO · SECURE INPUT` with a dedicated indicator.
- Learning, autocorrection, next-word suggestions, Sentence Assist, suggestion caching, and personal dictionary recording are disabled in sensitive contexts.

## 3. Phase 5 AI & Personal Dictionary Privacy

1. **Opt-In Remote Processing (Off by Default)**: `allowRemoteAiProcessing` defaults to `false` (`DisabledAIProvider` bound by default in `DataModule`). Even if remote AI is toggled on in Settings, `AIPrivacyManager` blocks remote transmission unless `allowRemoteAiProcessing == true` AND the target editor is non-sensitive (`!isSensitive && !noPersonalizedLearning`).
2. **Minimum Context & No Secret Keys**: `ContextBuilder` caps context windows cleanly (at most 40 characters / last few words for word/next-word calls, and selected text only on explicit Sentence Assist action). Zero API keys exist in source, `BuildConfig`, or APK resources.
3. **Local-Only Personal Dictionary**: Custom words saved via `PersonalDictionaryScreen` remain strictly inside Room (`personal_dictionary_entries`) in app-private storage, with zero cloud sync or upload.
4. **Logcat Verification**: Live Android 15 IME runtime inspection across `com.callisto.keys` log output recorded `TypedTextLeakMatches=0` and zero crashes.

## 4. Phase 7 Smart Clipboard & Snippet Privacy

1. **Android 10+ Focus & `EXTRA_IS_SENSITIVE` Compliance**: `AndroidClipboardDataSource` attaches `ClipboardManager.OnPrimaryClipChangedListener` only while the IME input view is active (`onStartInputView` → `onFinishInputView`), catches `SecurityException` cleanly when OS focus restricts reads, and honors `ClipDescription.EXTRA_IS_SENSITIVE` (`android.content.extra.IS_SENSITIVE` fallback below API 33) unconditionally.
2. **Sensitive Content Heuristics & Password Blocking**: When `clipboardExcludeSensitive` is enabled (default `true`), `ClipboardSecurityManager` skips OTPs, Luhn payment card numbers, JWTs, API/Bearer tokens, and password-like tokens. Clipboard controls are hidden and auto-paste is refused in password/sensitive fields (`EditorConfiguration.isSensitive`).
3. **Local-Only Database & Zero Cloud/AI Sharing**: `clipboard_history` and `text_snippets` live exclusively in app-private `callisto_keys.db` with `android:allowBackup="false"`, zero `INTERNET` permission, zero AI ingestion, and zero clipboard text in logs (`ClipboardSecurityManager.safeLogSummary` emits outcome/count metadata only).

## 5. Phase 8 Emoji, GIF & Sticker Media Security

1. **Zero Embedded Provider Secrets**: No Tenor, GIPHY, or third-party API keys are stored in source files, `BuildConfig`, or APK resources. Out-of-the-box GIF search cleanly prompts configuration (`MediaError.ProviderNotConfigured`) unless backed by a developer-configured HTTPS proxy endpoint or runtime key.
2. **SSRF & Transport Hardening (`GifUrlValidator`)**: `HttpGifRemoteDataSource` enforces HTTPS (`HttpsURLConnection`) with bounded payload caps (`2 MB` JSON/thumbnails, `8 MB` GIF files) and blocks `http://`, `localhost`, loopback (`127.*`, `::1`), RFC-1918 private subnets (`10.*`, `192.168.*`, `172.16..31.*`), control/whitespace characters, and `..` path traversal.
3. **Confined `FileProvider` (`com.callisto.keys.media.fileprovider`)**: Exported = `false` with `grantUriPermissions="true"` and `<paths>` strictly restricted in `callisto_media_file_paths.xml` to `cache/media_share/` and `files/stickers/imported/`. `MediaCacheManager.isPathInsideApprovedRoots` enforces canonical path checks before issuing temporary read grants to host editors.
4. **Password & Sensitive Protection**: `ToolbarMediaButton` and `KeyboardMediaPanelView` close and hide automatically on sensitive/password fields, blocking rich-content insertion and GIF search queries.

## 6. Permission Audit

| Permission / Query | Declared On | Purpose & Governance |
| --- | --- | --- |
| `android.permission.BIND_INPUT_METHOD` | `<service>` (`CallistoKeyboardService`) | Required by Android's IME contract so only the Android system can bind to the keyboard service. Never requested as a runtime or user permission. |
| `android.permission.RECORD_AUDIO` | `<uses-permission>` (`app/AndroidManifest.xml`) | Requested at runtime via `VoicePermissionActivity` only when the user taps the keyboard Microphone button; strictly no background capture. |
| `android.permission.INTERNET` | `<uses-permission>` (`app/AndroidManifest.xml`) | Used strictly for explicit user-initiated GIF search/preview/download via HTTPS (and optional opt-in remote AI); zero background network activity or keystroke/clipboard upload. |
| `android.speech.RecognitionService` `<queries>` | `<queries>` (`app/AndroidManifest.xml`) | Package visibility query for Android 11+ `SpeechRecognizer.isRecognitionAvailable(context)`. |
| `com.callisto.keys.media.fileprovider` | `<provider>` (`app/AndroidManifest.xml`) | Non-exported `FileProvider` granting temporary read-only URIs strictly inside `media_share/` and `stickers/imported/` for `InputConnectionCompat.commitContent` and explicit Share intents. |
| All other permissions | None | No `SYSTEM_ALERT_WINDOW`, external storage read/write, Accessibility, or foreground-service permissions exist anywhere in the application. |
