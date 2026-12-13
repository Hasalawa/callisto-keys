# Callisto Keys Privacy & Security Architecture

## 1. Core Privacy Guarantees

Callisto Keys treats every keystroke as strictly private user data:

1. **Zero Network Permissions**: `app/src/main/AndroidManifest.xml` declares zero `INTERNET` or `ACCESS_NETWORK_STATE` entries anywhere in the merged APK manifest.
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

## 5. Permission Audit

| Permission / Query | Declared On | Purpose & Governance |
| --- | --- | --- |
| `android.permission.BIND_INPUT_METHOD` | `<service>` (`CallistoKeyboardService`) | Required by Android's IME contract so only the Android system can bind to the keyboard service. Never requested as a runtime or user permission. |
| `android.permission.RECORD_AUDIO` | `<uses-permission>` (`app/AndroidManifest.xml`) | Requested at runtime via `VoicePermissionActivity` only when the user taps the keyboard Microphone button; strictly no background capture. |
| `android.speech.RecognitionService` `<queries>` | `<queries>` (`app/AndroidManifest.xml`) | Package visibility query for Android 11+ `SpeechRecognizer.isRecognitionAvailable(context)`. |
| All other permissions | None | No `INTERNET`, `SYSTEM_ALERT_WINDOW`, storage, Accessibility, or foreground-service permissions exist anywhere in the application. |
