# Google Play Data Safety Declaration Guide (Callisto Keys)

This declaration reflects the **actual verified behavior** of `com.callisto.keys` `v1.0.0`. Re-verify if you later bind a live `RemoteAIProvider` backend, add analytics/crash SDKs, or bundle a default GIF API key.

## 1. High-Level Summary
- **Does your app collect or share any of the required user data types?**
  - **Out-of-the-box build (default configuration):** **No** data is collected or transmitted by the developer (`DisabledAIProvider` bound by default; zero analytics SDKs; zero embedded GIF API keys; zero developer backend).
  - **If a user taps Voice Typing (without offline speech pack):** Audio is handed off to the device's OS-configured Android `SpeechRecognizer` provider (e.g., Google Speech Services). Disclose this clearly in the Privacy Policy and store listing.
  - **If a user explicitly configures a GIF API key / HTTPS Proxy:** The GIF search query is sent directly from the device to the configured provider (Tenor, GIPHY, or custom HTTPS proxy).
  - **If a future release enables a hosted Remote AI backend:** You MUST update Data Safety to declare **Messages / Other user-generated content (ephemeral text snippets)** as *collected (optional, encrypted in transit, user-controlled)* and specify the retention/deletion policy.

## 2. Data-Type Checklist

| Play Console Data Type | Collected by Callisto Keys? | Shared with Third Parties? | Ephemeral / Local Only | Notes |
| --- | --- | --- | --- | --- |
| Personal info (Name, Email, Address, Phone) | No | No | N/A | Zero accounts or sign-in. |
| Financial info (Cards, Bank) | No | No | N/A | Payment fields detected & blocked. |
| Location (Approx / Precise) | No | No | N/A | No location permission. |
| Messages / Emails / SMS | No | No | Ephemeral `InputConnection` | Never logged, stored, or uploaded. |
| Photos & Videos | No | No | Local Photo Picker copy | Stored strictly in `files/backgrounds/` or `files/stickers/imported/`. |
| Audio files (Voice typing) | No (by developer) | OS-selected `SpeechRecognizer` on user tap | Not saved locally | Disclose OS speech provider behavior. |
| App activity (In-app search / GIF queries) | Optional (user-configured provider) | Configured GIF provider only | Not sent to developer | Zero analytics/tracking. |
| App info & performance (Crash logs, Diagnostics) | No | No | Local in-memory ring buffer | Zero crash-reporting SDKs. |
| Device or other IDs (AAID, IMEI) | No | No | N/A | Not accessed. |
| Contacts / Calendar | No | No | N/A | No permission requested. |

## 3. Security Practices Section (Play Console)
- **Is data encrypted in transit?** **Yes** — `network_security_config.xml` sets `cleartextTrafficPermitted="false"` globally; all remote GIF/AI transport enforces `https://` with manual redirect validation.
- **Can users request that data be deleted?** **Yes** — Users can wipe all local data via **Privacy & Security Center → Wipe All Local Data**, individual resets, or app uninstall/clear storage. Because the developer stores zero server-side data, no external deletion request is needed.
- **Independent security review:** **No** (mark "No" accurately unless an external audit is completed).
