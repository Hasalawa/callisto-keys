# Callisto Keys Third-Party Services & External Communication

Callisto Keys is designed to operate **100% offline** by default. Zero analytics, telemetry, crash-reporting, or advertising SDKs are included.

## 1. Summary of External Services

| Service | Default State | Trigger | Data Sent | Safeguards |
| --- | --- | --- | --- | --- |
| **Android Speech Recognition Service** (Google / OEM provider) | User-initiated only (runtime `RECORD_AUDIO`) | Tapping the keyboard Mic button | Audio stream for the active dictation session | Blocked in password, payment, and `noMicrophoneKey` fields; stops immediately on release/cancel/field switch; prefers on-device pack on API 31+ when installed and requested. |
| **Tenor v2 / GIPHY v1 / Custom HTTPS Proxy** | Built-in offline catalog by default (no embedded keys) | Opening GIF search or searching/downloading GIFs when user configures an API key or HTTPS proxy | Search query string, cursor, limit, client key (`callisto_keys`) | HTTPS only; SSRF/redirect validation (`MAX_REDIRECT_HOPS = 3`); GIF magic byte verification; bounded JSON/image/GIF caps; blocked in sensitive fields; user API key encrypted with Android Keystore AES-256-GCM. |
| **Optional Remote AI Provider** | **OFF** (`allowRemoteAiProcessing = false`, `DisabledAIProvider` bound) | Only if user explicitly enables remote AI AND a developer configures an HTTPS backend | Sanitized short context tail, current word, language tag, style tag | Blocked in password, payment, `noPersonalizedLearning`, email/URI (when enabled), and no-suggestion fields; emails & 6+ digit numbers scrubbed; strict timeouts & bounded retries. |

## 2. How to Stay 100% Offline
1. Keep **Allow Remote AI Processing** turned **OFF** (default).
2. Keep GIF provider on **Disabled** (or leave API key & proxy URL blank to use only the built-in offline reaction GIF catalog).
3. Do not tap the **Microphone** button (or revoke `RECORD_AUDIO` in Android Settings), or enable **Prefer Offline** if an on-device speech pack is installed on your device.

## 3. Supply-Chain & Dependency Notes
- All dependencies are declared centrally in `gradle/libs.versions.toml` using Kotlin `2.1.20`, AGP `8.13.2`, Hilt `2.56.2`, Room `2.7.1`, DataStore `1.1.3`, Coroutines `1.10.1`, Compose BOM `2025.02.00`, and `androidx.core` `1.15.0`.
- HTTP networking uses Android's built-in `HttpsURLConnection` with system trust anchors (`network_security_config.xml`) — no OkHttp/Retrofit/Ktor or third-party AI/analytics SDKs are bundled.
- Android's platform `SpeechRecognizer` privacy policy depends on the device's selected speech recognition service (e.g., Google Speech Services when cloud recognition is used for Sinhala without an offline pack).
