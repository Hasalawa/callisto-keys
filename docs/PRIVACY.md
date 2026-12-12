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

`InputTypeClassifier` flags all password variations (`TYPE_TEXT_VARIATION_PASSWORD`, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `TYPE_TEXT_VARIATION_WEB_PASSWORD`, and `TYPE_NUMBER_VARIATION_PASSWORD`) with `EditorContext.isSensitive = true`:
- Auto-capitalization flags are ignored (`ShiftState.UNSHIFTED`).
- The IME toolbar displays `CALLISTO · SECURE INPUT` with a dedicated indicator.
- Learning, suggestion caches, and personalized state remain completely disabled.

## 3. Permission Audit

| Permission | Declared On | Purpose & Governance |
| --- | --- | --- |
| `android.permission.BIND_INPUT_METHOD` | `<service>` (`CallistoKeyboardService`) | Required by Android's IME contract so only the Android system can bind to the keyboard service. Never requested as a runtime or user permission. |
| All other permissions | None | Not declared anywhere in the application. |
