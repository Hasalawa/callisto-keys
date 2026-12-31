# Privacy Policy for Callisto Keys

**Effective Date:** `[DEVELOPER ACTION REQUIRED: Insert Effective Date]`  
**Developer / Legal Entity:** `[DEVELOPER ACTION REQUIRED: Insert Developer Name or Company]`  
**Contact Email:** `[DEVELOPER ACTION REQUIRED: Insert Support/Privacy Email]`  
**Public Policy URL:** `[DEVELOPER ACTION REQUIRED: Host this policy at a public HTTPS URL]`  
**Application:** Callisto Keys (`com.callisto.keys`)

---

## 1. Overview
Callisto Keys is an offline-first multilingual Android keyboard (Input Method Editor) for English and Sinhala. Your typing privacy is foundational to the application's architecture: **we do not operate analytics servers, do not collect keystroke logs, do not sell personal data, and do not embed advertising SDKs.**

## 2. Information Processed Locally on Your Device
All core features run locally inside Android app-private storage (`android:allowBackup="false"`, excluded from cloud backup and device-to-device transfer):
- **Keystrokes & Typing Buffers:** Forwarded directly to the active target app via Android's `InputConnection`. Keystrokes are never recorded to disk or uploaded.
- **Preferences & Themes:** Keyboard height, layout, feedback settings, custom themes, and optional downsampled Photo Picker wallpaper images.
- **Personal Dictionary & Snippets:** Words and reusable snippets you explicitly save or import.
- **Clipboard History (Optional):** Non-sensitive plain-text clips observed only while the keyboard input view is open in the foreground. Respects Android 10+ focus restrictions and `ClipDescription.EXTRA_IS_SENSITIVE`. Best-effort filters skip OTPs, Luhn payment cards, JWTs, API/Bearer tokens, and password-like tokens when **Exclude Sensitive Clipboard Items** is enabled (default: ON).
- **On-Device Personalization (Optional):** Bounded local aggregate counters (up to 500 sanitized suggestion tokens, 64 symbols per bucket, emoji/language counts). Multi-word strings, URLs, emails, and digit-heavy OTP/PIN/card fragments are rejected.

## 3. Password, Payment, and Incognito Field Protections
When an editor field is identified as a password, visible password, numeric PIN, OTP/verification code, payment/card field, or sets `IME_FLAG_NO_PERSONALIZED_LEARNING` (incognito), Callisto Keys automatically disables:
- Word prediction, autocorrection, and Sentence Assist
- Remote AI requests
- On-device personalization and swipe word learning
- Automatic clipboard capture and emoji usage recording
- Voice typing (also respects `noMicrophoneKey` / `nm`)
- Rich-content (GIF/sticker) insertion

*Limitation:* Some apps use custom input views or omit standard Android flags/hints; automatic sensitive-field detection is best-effort defense-in-depth.

## 4. Permissions We Request
- **`android.permission.BIND_INPUT_METHOD`** (system-only service permission on `CallistoKeyboardService`): Required by Android so only the OS can bind to the keyboard. Never requested from users directly.
- **`android.permission.RECORD_AUDIO`** (optional runtime permission): Requested only when you tap the microphone button for voice typing. Stops immediately when you release, cancel, switch fields, or revoke permission. Callisto Keys does not save audio files or run background listening.
- **`android.permission.INTERNET`**: Used solely for explicit user-initiated GIF search/preview/download over HTTPS (when configured) or opt-in remote AI assistance (disabled by default). Never used for keystroke logging, analytics, or clipboard uploads.

## 5. Third-Party Services & External Communication
Callisto Keys operates offline by default, with three optional external interactions:
1. **Android Speech Recognition Services (Google / OEM):** When you tap the microphone button, audio is processed by the device's configured Android speech provider. On API 31+ devices with installed offline speech packs and **Prefer Offline** enabled, recognition stays on-device; otherwise, the provider (e.g., Google Speech Services for Sinhala) may process audio remotely under its own privacy policy.
2. **GIF Providers (Tenor v2 / GIPHY v1 / Custom HTTPS Proxy):** Built-in animated GIFs, emoji, and built-in stickers run offline with zero embedded API keys. If you configure an API key (encrypted at rest using Android Keystore AES-256-GCM) or HTTPS proxy URL, only your GIF search query, cursor, and limit are sent over HTTPS with strict redirect/SSRF validation.
3. **Optional Remote AI Provider:** **Disabled by default** (`allowRemoteAiProcessing = false`). If enabled by a user with a configured HTTPS backend, only a short sanitized context tail (emails and 6+ digit numbers scrubbed), current word, and language/style tag are transmitted — never in password, payment, or incognito fields.

## 6. Data Retention & Deletion
- Clipboard history respects your configured item limit (`20–200`, default `100`) and auto-expiry (`0–365` days, default `7`; pinned items preserved).
- GIF disk cache is capped at `20 MB` with a `7-day` TTL.
- In-app deletion: Open **Privacy & Security Center** to clear clipboard history, reset personalization, clear GIF cache/API key, or tap **Wipe All Local Data**.
- Complete removal: Uninstalling Callisto Keys or clearing app storage in Android Settings permanently removes all local data (no cloud copies exist).

## 7. Children's Privacy
Callisto Keys does not knowingly collect personal information from children or anyone else.

## 8. Changes to This Policy
Updates will be published at `[DEVELOPER ACTION REQUIRED: Hosted URL]` with an updated effective date.

## 9. Contact
For privacy questions or requests, contact: `[DEVELOPER ACTION REQUIRED: Insert Privacy Email]`.
