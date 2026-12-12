# Callisto Keys Privacy & Security Architecture

## 1. Core Privacy Guarantees

Callisto Keys treats every keystroke as strictly private user data:

1. **Zero Network Permissions**: `app/src/main/AndroidManifest.xml` declares zero `<uses-permission>` entries. There is no `INTERNET` or `ACCESS_NETWORK_STATE` permission anywhere in the merged APK manifest.
2. **Zero Keystroke Logging**: `CallistoLogger` explicitly forbids logging typed text, key labels, or editor contents. In release builds (`BuildConfig.DEBUG == false`), `AppModule` omits Android `Log` emission completely.
3. **Zero Keystroke Storage or History**: Typed characters are forwarded directly to the host app's `InputConnection` and immediately discarded. The in-app Dashboard Typing Sandbox is held strictly in ephemeral Compose state and is never written to DataStore or disk.
4. **Zero Analytics or Telemetry**: No crash-reporting SDKs, analytics trackers, or network clients are included in `libs.versions.toml`.
5. **No Invasive Permissions**: Callisto Keys never requests `BIND_ACCESSIBILITY_SERVICE`, `SYSTEM_ALERT_WINDOW`, `READ_CONTACTS`, or `RECORD_AUDIO`.
6. **Backup Disabled**: `android:allowBackup="false"` is configured in `AndroidManifest.xml`.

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

## 3. Permission Audit

| Permission | Declared On | Purpose & Governance |
| --- | --- | --- |
| `android.permission.BIND_INPUT_METHOD` | `<service>` (`CallistoKeyboardService`) | Required by Android's IME contract so only the Android system can bind to the keyboard service. Never requested as a runtime or user permission. |
| All other permissions | None | Not declared anywhere in the application. |
