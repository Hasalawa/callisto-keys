# Callisto Keys Privacy Architecture (Phase 11)

## 1. Core Privacy Guarantees
1. **No Hidden Keystroke Collection**: Callisto Keys never records keystroke streams, complete messages, or private conversations, and never uploads typed text or clipboard contents.
2. **Minimal Permissions**:
   - `android.permission.BIND_INPUT_METHOD` — declared on `CallistoKeyboardService` so only the Android OS can bind to the IME.
   - `android.permission.RECORD_AUDIO` — requested at runtime only when the user taps the microphone button; never used in background.
   - `android.permission.INTERNET` — used solely for explicit user-initiated GIF search/preview/download over HTTPS or opt-in remote AI (disabled by default).
   - No contacts, SMS, call log, location, external storage, overlay (`SYSTEM_ALERT_WINDOW`), accessibility, or foreground-service permissions are declared.
3. **Zero Analytics or Telemetry**: No analytics, advertising, or crash-reporting SDKs are bundled.
4. **Backup Disabled**: `android:allowBackup="false"` plus `data_extraction_rules.xml` and `backup_rules.xml` exclude databases, preferences, and files from cloud backup and device-to-device transfer.
5. **Privacy-Safe Logging**: `SafeDiagnosticLogger` scrubs emails, API keys, bearer tokens, secret query parameters, and 6+ digit runs even in debug builds. Release builds omit `CallistoLogger` Android `Log` emission completely.

## 2. Sensitive, Payment, Password & Incognito Field Firewall
`EditorInfoMapper`, `InputTypeClassifier`, and `SensitiveFieldDetector` evaluate Android `inputType`, `imeOptions`, transient `hintText`/`labelText` (never logged or stored), and `privateImeOptions`:
- **Password / PIN / OTP**: `TYPE_TEXT_VARIATION_PASSWORD`, `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`, `TYPE_TEXT_VARIATION_WEB_PASSWORD`, `TYPE_NUMBER_VARIATION_PASSWORD`, and secret/OTP/PIN hints.
- **Payment fields**: `credit card`, `debit card`, `card number`, `cvv`, `cvc`, `csc`, `security code`, `expir`, `iban`, `routing number`, `account number` hints.
- **Incognito (`IME_FLAG_NO_PERSONALIZED_LEARNING`)**: Treated as non-learning across personalization, swipe learning, last-language persistence, automatic clipboard capture, emoji usage recording, and remote AI.
- **No-Microphone (`nm`, `noMicrophoneKey`)**: Blocks voice typing activation when requested by the target editor.

When a field is sensitive:
- Word prediction, autocorrection, Sentence Assist, remote AI requests, personalization learning, swipe word learning, voice typing, automatic clipboard capture, and rich-content insertion are blocked.
- Shift auto-capitalization is disabled (`ShiftState.OFF`).
- Necessary typing controls (character input, backspace, shift, enter/editor action) remain fully functional.

## 3. Feature-Specific Privacy
- **AI Suggestions (`:core:ai`)**: Off-by-default remote AI (`allowRemoteAiProcessing = false`, `DisabledAIProvider` bound by default). Context windows are bounded and scrubbed for emails and long digit runs in `AIPrivacyManager`.
- **Voice Typing (`:core:voice`)**: Activates only on explicit mic tap; cancels on release, field switch, or permission revoke; never saves audio files locally. Speech recognition uses the device's configured Android recognition provider (see [THIRD_PARTY_SERVICES.md](THIRD_PARTY_SERVICES.md)).
- **Clipboard (`:core:clipboard`)**: Observes `ClipboardManager` strictly while the IME input view is active (`onStartInputView` → `onFinishInputView`); honors `ClipDescription.EXTRA_IS_SENSITIVE` unconditionally; skips OTPs, Luhn payment cards, JWTs, bearer tokens, API key prefixes, and password-like tokens when `clipboardExcludeSensitive` is enabled (default `true`).
- **Personalization (`:core:personalization`)**: Local-only aggregate counters (bounded to 500 feedback tokens, 64 symbols per bucket); rejects multi-word strings, tokens > 40 chars, URLs/emails/Bearer tokens, and digit-heavy OTP/card/PIN strings.
- **Media (`:core:media`)**: Emoji and built-in stickers run 100% offline. Optional GIF API key is encrypted with Android Keystore AES-256-GCM.
- **Accessibility / Reduced Motion**: `CallistoKeyboardView` automatically disables falling flower/heart animations when Android's `ANIMATOR_DURATION_SCALE` is `0`.

## 4. Known Limitations
- Editors that omit standard `inputType` flags or hints cannot always be classified automatically as sensitive/payment fields.
- Heuristic sensitive-content detection for clipboard text is best-effort and not infallible.
- Speech recognition privacy when offline packs are absent depends on the device's selected Android Speech Services provider.
