# Callisto Keys Phase 8: Emoji, GIF & Sticker Media System

Callisto Keys integrates a full-featured, privacy-first **Emoji, GIF, and Sticker system** directly inside `CallistoKeyboardService` and `CallistoKeyboardView`, hosted inside `:core:media`, `:data`, `:keyboard:presentation`, `:keyboard:service`, and `:feature:settings`.

---

## 1. Architecture Overview

| Component | Module | Responsibility |
| --- | --- | --- |
| `UnicodeEmojiCatalog` | `:core:media` | CLDR-aligned Unicode emoji catalog across all 9 browse categories (`Smileys & Emotions`, `People & Body`, `Animals & Nature`, `Food & Drink`, `Travel & Places`, `Activities`, `Objects`, `Symbols`, `Flags`) with English names, keywords, Sinhala search terms, skin-tone eligibility, ZWJ sequences, keycaps, variation selectors, and regional flags. |
| `EmojiSkinToneMapper` | `:core:media` | Applies Fitzpatrick modifiers (`U+1F3FB..U+1F3FF`) strictly when `supportsSkinTone == true`, strips colliding `U+FE0F` selectors where needed, and preserves multi-code-point ZWJ profession sequences (`👩‍💻` → `👩🏽‍💻`). |
| `GifProvider` / `ConfigurableGifProvider` | `:core:media` | Provider-independent GIF search, trending, suggestions, and preset categories supporting **Off**, **Tenor v2**, **GIPHY v1**, and **Custom HTTPS Proxy** without embedding any API keys or secrets inside the APK. |
| `HttpGifRemoteDataSource` | `:core:media` | Bounded (`2 MB` JSON/thumbnail, `8 MB` GIF download), HTTPS-only transport validated via `GifUrlValidator` (blocking `http://`, `localhost`, loopback, RFC-1918 private ranges, whitespace/control chars, and `..` path traversal). |
| `BuiltInStickerCatalog` & `OriginalStickerRenderer` | `:core:media` | 3 original bilingual Sinhala & English packs (`Greetings`, `Vibes`, `Lanka`) plus Photo Picker custom PNG imports (`custom_*`, `512px` scaled, `1 MB` cap) rendered into app-private confined storage. |
| `MediaCacheManager` | `:core:media` | Memory-safe `LruCache` (`RGB_565` decoded grid thumbnails) paired with a bounded (`20 MB` / 7-day TTL) disk cache and canonical CWE-22 path confinement (`media_share/` & `stickers/imported/`). |
| `RichContentSupportChecker` & `MediaContentInserter` | `:core:media` | Evaluates `EditorInfoCompat.getContentMimeTypes`, verifies active `inputSessionToken` & non-sensitive field status, builds confined `FileProvider` URIs (`com.callisto.keys.media.fileprovider`), and inserts via `InputConnectionCompat.commitContent` with `INPUT_CONTENT_GRANT_READ_URI_PERMISSION`. |
| `CallistoMediaManager` | `:core:media` | Central state orchestrator driving 300ms debounced GIF search with automatic cancellation, cursor pagination, duplicate suppression, Recent (`FREQUENTLY_USED` frequency+recency sorting) & Favorites persistence, inline previews, and explicit Share/Copy Link fallbacks. |
| `RoomEmojiRepository`, `RoomGifRepository`, `RoomStickerRepository` | `:data` | Room v5 (`MIGRATION_4_5`) persistence tables (`media_emoji_usage`, `media_gif_items`, `media_sticker_usage`, `media_imported_stickers`). |
| `KeyboardMediaPanelView` & `KeyboardToolbarView` | `:keyboard:presentation` | Theme-reactive custom View UI (`ToolbarMediaButton`, unified `Emoji`/`GIF`/`Stickers` tabs, inline preview card, category strips, skin-tone selector, retry/error states, and zero-height-jump `panelHostFrame` integration). |

---

## 2. GIF Provider Configuration & Zero-Secrets Guarantee

Callisto Keys **never stores third-party API keys in source files, `BuildConfig`, or APK resources**:

1. **Out-of-the-Box Safety**: Emoji and Stickers operate **100% offline** with zero network calls.
2. **Custom HTTPS Proxy (Recommended for Production)**: Configure a backend proxy endpoint in **Settings → Media → GIF Search Provider → Custom HTTPS Proxy** (e.g., `https://your-gif-proxy.example.com`). Proxy contracts support:
   - `GET {baseUrl}/search?q=<query>&cursor=<cursor>&limit=<limit>`
   - `GET {baseUrl}/trending?cursor=<cursor>&limit=<limit>`
   - `GET {baseUrl}/suggestions?q=<query>`
   Expected JSON responses follow `{ "items": [{ "id", "title", "previewUrl", "mediaUrl", "linkUrl", "width", "height", "attributionText" }], "nextCursor", "hasMore" }`.
3. **Tenor / GIPHY Direct**: Selecting Tenor or GIPHY without a developer-supplied runtime key (`CallistoMediaManager.setRuntimeGifApiKey`) or proxy gracefully displays `MediaError.ProviderNotConfigured` with direct guidance rather than crashing or using unauthorized endpoints.

---

## 3. Android Rich-Content Insertion (`commitContent`) & Fallbacks

Android apps declare rich media support inconsistently across fields:

- **Supported Editors**: When `EditorInfoCompat.getContentMimeTypes` includes `image/gif`, `image/png`, `image/*`, or `*/*`, `MediaContentInserter` generates a temporary read-granted `FileProvider` URI from [callisto_media_file_paths.xml](file:///d:/KeyBoard/callisto-keys/app/src/main/res/xml/callisto_media_file_paths.xml) and invokes `InputConnectionCompat.commitContent(...)`.
- **Unsupported Editors / Rejection**: Plain-text EditTexts, browser search bars, and certain third-party apps reject `commitContent` or omit image MIME types. Callisto Keys **never silently fakes insertion** — instead, `KeyboardMediaPanelView` presents an explicit fallback banner letting the user choose:
  - **Share App** (`Intent.ACTION_SEND` chooser using the same confined `FileProvider` URI + `FLAG_GRANT_READ_URI_PERMISSION`), or
  - **Copy Link** (for GIFs with a valid HTTPS share URL).
- **Sensitive Field Guard**: Password, PIN, payment, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields hide `ToolbarMediaButton`, close the media panel automatically, block rich-content insertion, and never store GIF search history.
