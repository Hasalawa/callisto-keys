# Callisto Keys Security Architecture (Phase 11)

## 1. Threat Model & Design Principles
Callisto Keys (`com.callisto.keys`, `minSdk = 26`, `targetSdk = 35`) is a native Android `InputMethodService`. Its primary security assets are:
1. User keystrokes, passwords, PINs, OTPs, and payment data entered into third-party apps.
2. Clipboard history, personal dictionary entries, and custom snippets.
3. Optional user-entered GIF provider API key.
4. Safe IPC boundaries across `InputConnection`, `FileProvider`, and `VoicePermissionActivity`.

## 2. Component Export Audit

| Component | Module | Exported | Permission / Guard |
| --- | --- | --- | --- |
| `MainActivity` | `:app` | `true` | Launcher activity (`MAIN`/`LAUNCHER`). |
| `VoicePermissionActivity` | `:app` | `false` | Validates `intent.action == ACTION_REQUEST_VOICE_PERMISSION`; otherwise calls `finish()` immediately. |
| `CallistoKeyboardService` | `:keyboard:service` | `true` | Protected by `android.permission.BIND_INPUT_METHOD` (system-only binding). |
| `androidx.core.content.FileProvider` | `:app` | `false` | `grantUriPermissions="true"`; authority `${applicationId}.media.fileprovider`; scoped to `cache/media_share/` and `files/stickers/imported/`. |

## 3. Network & Transport Hardening
- **Network Security Config (`app/src/main/res/xml/network_security_config.xml`)**: `cleartextTrafficPermitted="false"`, trusting system CAs only.
- **SSRF & URL Validation (`SecureConfigurationValidator`, `GifUrlValidator`)**:
  - Enforces `https://` scheme, max length `2048`, rejects whitespace/control chars, `userInfo`, `localhost`, `.local`, `.internal`, `0.0.0.0/8`, RFC-1918 (`10.*`, `172.16..31.*`, `192.168.*`), CGNAT (`100.64..127.*`), loopback (`127.*`, `::1`), link-local (`169.254.*`, `fe80:`), IPv6 ULA (`fc`/`fd`), multicast/reserved, IPv4-mapped IPv6 (`::ffff:`), and `..` / `%2e%2e` / `\` path traversal.
- **Manual Redirect Validation (`HttpGifRemoteDataSource`)**:
  - `instanceFollowRedirects = false` on every `HttpsURLConnection`.
  - Follows HTTP `301`/`302`/`303`/`307`/`308` manually up to `SecurityPolicy.MAX_REDIRECT_HOPS = 3`, re-validating every hop against `GifUrlValidator.isSafeHttpsUrl`.
- **GIF Magic Byte Verification**: Verifies `GIF87a` or `GIF89a` header before promoting temporary downloads into cache; cleans up `.tmp` files in `finally`.
- **No Embedded Secrets**: Zero hardcoded API keys, tokens, or credentials exist in source, `BuildConfig`, or APK resources.
- **Remote AI Safety (`RemoteAIProvider`)**: HTTPS-only endpoints, `300 ms–10 s` timeouts, max 3 attempts, 429 rate-limit stop, context scrubbing, and `DisabledAIProvider` bound by default.

## 4. Secret & Backup Protection
- **Android Keystore Encryption (`AndroidKeystoreSecretCipher`)**:
  - Optional user-entered `mediaGifApiKey` is encrypted at rest in DataStore using AES-256-GCM (`AES/GCM/NoPadding`, 12-byte random IV, 128-bit tag) under Android Keystore alias `callisto_keys_secret_v1` with prefix `enc:v1:`.
  - Legacy unencrypted entries remain readable and upgrade transparently on next write; corrupted values or invalidated keys fail closed (`""`).
- **Backup & Device-to-Device Exclusion**:
  - `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, and `android:fullBackupContent="@xml/backup_rules"` exclude `database`, `sharedpref`, `file`, and `external` from both cloud backup and device-to-device transfer.

## 5. Path Confinement & URI Validation
- **`ContentUriValidator`**: Checks `ALLOWED_MEDIA_MIME_TYPES` (`image/gif`, `image/png`, `image/webp`, `image/jpeg`), file existence/size (`1 B..10 MB`), canonical path confinement inside approved roots (`cache/media_share/` or `files/stickers/imported/`), safe sticker IDs (`^[A-Za-z0-9._-]{1,80}$`), and owned `content://` `FileProvider` authority before sharing or `commitContent`.
- **Temporary Grant Revocation**: `MediaContentInserter` revokes temporary read URI permission if `InputConnectionCompat.commitContent` throws.
- **Background Images (`KeyboardBackgroundImageStorage`, `KeyboardBackgroundRenderer`)**: Enforces `content://` scheme on Photo Picker imports and checks canonical path prefix with `+ File.separator` (preventing CWE-22 sibling prefix bypass) on both decode and delete.

## 6. InputConnection, Lifecycle & Database Reliability
- **`AndroidInputConnectionBridge`**: Rejects negative lengths/selection bounds, strips NUL (`\u0000`) characters, caps `commitText`/`setComposingText` IPC payloads to `10_000` characters, and handles `null`/dead `InputConnection` safely.
- **Database Corruption Recovery (`CorruptionRecoveringOpenHelperFactory`)**: If `callisto_keys.db` becomes corrupted, logs metadata only, increments `KeyboardStartupMetrics.dbRecoveryCount`, and deletes the corrupted file so SQLite recreates the schema cleanly instead of crash-looping the IME.
- **Singleton Lifecycle Safety**: `CallistoClipboardManager.onServiceDestroyed()` and `CallistoMediaManager.onServiceDestroyed()` clean up listeners, jobs, and caches without cancelling singleton `CoroutineScope`s, so IME service recreation in the same process stays functional.
- **Logging (`SafeDiagnosticLogger`, `app/proguard-rules.pro`)**: Redacts emails, `Bearer` tokens, API key prefixes, query secret parameters, and 6+ digit sequences even in debug builds; release builds omit `CallistoLogger` emission and strip `Log.v/d/i` via ProGuard `-assumenosideeffects`.

## 7. Known Technical Limitations
- Target apps may omit `inputType` flags or `hintText` on custom input views; heuristic payment/OTP detection is defense-in-depth and cannot guarantee 100% identification.
- Pattern-based clipboard sensitive detection cannot catch every arbitrary password format.
- Full SQLite database encryption (e.g., SQLCipher) is intentionally omitted because no passwords or raw message histories are stored, and adding it would introduce native binary bloat and keypress/startup latency.
- Certificate pinning is intentionally not enabled because endpoints are user-configurable and pinning without a rotation infrastructure risks outages.
- No independent third-party penetration test has been performed.
