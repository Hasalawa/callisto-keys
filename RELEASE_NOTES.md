# Callisto Keys v1.0.0 — Release Notes

**Initial Production-Candidate Release (`versionCode = 1`, `versionName = 1.0.0`)**

### What's New
- **Multilingual Typing:** English QWERTY, Sinhala Direct, and Sinhala Phonetic (Singlish → සිංහල) with live composing preview and Unicode-safe Backspace/cursor editing.
- **Themes & Layout Customization:** 10 built-in WCAG contrast-checked themes plus Custom Theme Studio (colors, gradients, patterns, Photo Picker backgrounds, height, width, key shape, font scale, sound & haptics).
- **Smart Productivity:** Offline English/Sinhala suggestions, next-word prediction, autocorrection with Backspace undo, local English grammar/rewrite assist, Personal Dictionary (edit, search, TSV export/import), and English swipe typing (with experimental Sinhala swipe toggle).
- **Voice, Clipboard & Media:** Tap-to-speak Voice Typing button, Smart Clipboard Manager with custom Text Snippets, Unicode Emoji picker with skin tones, offline built-in animated GIFs & bilingual sticker packs, and optional HTTPS GIF provider configuration.
- **Personalization & Privacy Controls:** On-device Personalization Hub with recommendation-first undoable tips, Privacy & Security Center with live numeric latency diagnostics and one-tap **Wipe All Local Data**, automatic password/payment/incognito protection, and Android Keystore AES-256-GCM encryption for optional user-entered GIF API keys.

### Known Notes & Limitations
- Online Sinhala voice recognition depends on your device's installed Speech Services provider (e.g., Google Speech Services).
- Direct GIF/sticker insertion (`commitContent`) depends on target app MIME support; unsupported fields offer explicit Share or Copy Link fallbacks.
- Experimental Sinhala swipe typing is off by default behind a toggle.
- This release build is unsigned until configured with your production Upload Key (see `docs/RELEASE_GUIDE.md`).
