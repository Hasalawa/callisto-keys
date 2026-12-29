# Callisto Keys Data Handling Inventory

## 1. Data Processed Ephemerally (Never Stored)
- Typed characters and composing buffers forwarded directly to the host app's `InputConnection`.
- Password, PIN, OTP, and payment field contents.
- Transient `EditorInfo.hintText`, `label`, and `privateImeOptions` used in memory to classify sensitive fields.
- Voice audio buffers handled by the system `SpeechRecognizer` (Callisto Keys never writes audio files).
- Dashboard Typing Sandbox text (ephemeral Compose memory state only).
- Performance timings (`KeyboardStartupMetrics`, `PerformanceMonitor` 64-slot numeric ring buffers — zero text).

## 2. Local Data Storage Inventory

### A. Jetpack DataStore (`callisto_keys_preferences.preferences_pb`)
Stores user-configured settings only:
- Appearance & layout (`selected_theme_id`, `height_preset`, `custom_height_dp`, `key_size_preset`, `key_spacing_preset`, `keyboard_width_percent`, `key_shape_preset`, `font_scale_preset`, `custom_background_image_path`, `custom_background_overlay_alpha`, `key_press_preview_enabled`, `falling_flowers_enabled`, `falling_hearts_enabled`).
- Feedback & typing (`sound_enabled`, `sound_level`, `haptic_enabled`, `haptic_strength`, `default_language_mode`, `default_sinhala_input_method`, `sinhala_phonetic_enabled`, `remember_last_language`, `last_used_language_mode`, `suggestions_enabled`, `phonetic_commit_top_suggestion_on_space`).
- AI, voice, clipboard, media, swipe, and personalization toggles.
- `media_gif_api_key`: Encrypted with Android Keystore AES-256-GCM (`enc:v1:` prefix) via `AndroidKeystoreSecretCipher`.
- `media_gif_proxy_base_url`: Validated via `SecureConfigurationValidator.isSafeHttpsUrl` before saving.

### B. Room Database (`callisto_keys.db`, schema v6)
All tables live in app-private storage, excluded from cloud backup and device-to-device transfer, with `CorruptionRecoveringOpenHelperFactory` handling corruption cleanly:

| Table | Purpose | Retention / Cap |
| --- | --- | --- |
| `sinhala_dictionary` / metadata | Bundled offline Sinhala dictionary | Static seeded vocabulary |
| `custom_themes` | User-created themes from Theme Studio | User managed |
| `personal_dictionary` | Explicitly saved/imported user words | User managed |
| `clipboard_history` | Recent non-sensitive plain-text clips | Configurable (`20–200`, default `100`) & auto-expiry (`0–365` days, default `7`; pinned preserved) |
| `text_snippets` | User-saved reusable text snippets | User managed |
| `media_emoji_usage` | Emoji usage counts, recency & favorites | Bounded by catalog |
| `media_gif_items` | Recently used & favorite GIF metadata | User managed |
| `media_sticker_usage` | Sticker usage counts & favorites | User managed |
| `media_imported_stickers` | Metadata for Photo Picker imported stickers | User managed |
| `personalization_suggestion_feedback` | Aggregate counts per sanitized token | Bounded to `500` entries by `lastUpdatedAt` |
| `personalization_behavior_counters` | Aggregate language/layout/symbol/emoji counts | `64` symbols per bucket |
| `personalization_recommendations` | Recommendation status & undo `previousValue` | User managed |

### C. Internal App Directories
- `files/backgrounds/` — Downsampled JPEG wallpapers picked via Android Photo Picker (canonical path confined).
- `files/stickers/imported/` — User-imported sticker PNGs (canonical path confined, exposed only via non-exported `FileProvider`).
- `cache/media_share/gifs/` — Cached GIF downloads (7-day TTL, 20 MB cap, magic-byte verified).
- `cache/media_share/stickers/` — Rendered built-in sticker share files.

### D. Volatile In-Memory Caches
- `SuggestionCache`: Bounded LRU (`128` entries), cleared on `TRIM_MEMORY_BACKGROUND` and explicit wipe.
- `MediaCacheManager` bitmap `LruCache`: Bounded to `min(max(maxMemory/16, 2 MB), 8 MB)`, evicted on `TRIM_MEMORY_UI_HIDDEN` and service destroy.

## 3. Data Not Collected
- Keystroke logs or raw typing sequences.
- Passwords, PINs, OTPs, payment card numbers, or authentication tokens.
- Full messages, emails, or cross-app activity graphs.
- Contacts, location, call logs, SMS, or advertising identifiers.

## 4. User Deletion & Reset Procedures
- **Granular controls**:
  - **Privacy & Security Center**: Clear Clipboard History, Reset Learned Personalization, Clear GIF Cache & Stored API Key.
  - **Personalization Hub / Settings**: Reset ranking only, stats only, recommendations only, or all personalization.
  - **Personal Dictionary**: Edit, delete individual words, or clear all.
- **Full wipe**: **Privacy & Security → Wipe All Local Data** deletes all clipboard history (including pinned), personalization tables/toggles, personal dictionary words, recent emojis/stickers, GIF/suggestion caches, stored GIF API key, and in-memory performance counters.
- **Uninstall / OS Clear Storage**: Removes all local Room, DataStore, and internal file data permanently (no cloud copies exist).
