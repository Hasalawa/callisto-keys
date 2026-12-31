# Google Play Console Publishing Guide — Callisto Keys

> **Important:** Google Play Console policies, account verification rules, target API deadlines, and testing track minimums change periodically. Always verify the current official requirements in Play Console before submitting.

## 1. Pre-Submission Checklist
1. Generate and securely back up your **Upload Key** outside source control (see [RELEASE_GUIDE.md](RELEASE_GUIDE.md)).
2. Host [PRIVACY_POLICY.md](../PRIVACY_POLICY.md) at a public HTTPS URL and fill in all `[DEVELOPER ACTION REQUIRED]` placeholders (entity name, contact email, effective date).
3. Replace placeholder contact info in store listing (`docs/PLAY_STORE_LISTING.md`).
4. Run full unit tests, `lintDebug`, `assembleRelease`, and `bundleRelease` with signing credentials configured.
5. Verify signed `app-release.aab` via `bundletool` / `jarsigner -verify` and physical-device QA (API 26–35+).

## 2. Step-by-Step Play Console Workflow
1. **Developer Account:** Sign in or register at Google Play Console and complete required identity/account verification.
2. **Create App:** Choose **App name:** `Callisto Keys`, **Default language:** `English (United States)`, **Type:** App, **Pricing:** Free (or desired tier).
3. **Play App Signing:** Opt in to **Play App Signing** so Google manages the **App Signing Key** and you sign releases locally/CI with your **Upload Key**.
4. **Store Listing:** Paste title, short description, full description, app icon (`512×512`), feature graphic (`1024×500`), and real release screenshots from [PLAY_STORE_LISTING.md](PLAY_STORE_LISTING.md).
5. **Privacy Policy:** Enter the live HTTPS URL of your hosted Privacy Policy.
6. **App Access:** Declare that all core functionality is available without login credentials.
7. **Ads:** Declare **No, my app does not contain ads**.
8. **Content Rating:** Complete the IARC questionnaire accurately.
9. **Target Audience & Content:** Select intended age group (typically 13+ / general audience; review carefully if targeting children).
10. **Data Safety Form:** Fill in answers directly from [DATA_SAFETY_DECLARATION.md](DATA_SAFETY_DECLARATION.md).
11. **Permissions & Sensitive APIs:** Explain `RECORD_AUDIO` (user-initiated voice typing only) and confirm no Accessibility/overlay/storage permissions are requested.
12. **Countries / Regions:** Select target distribution countries (include Sri Lanka for Sinhala users).
13. **Internal Testing Track:** Upload signed `app-release.aab`, add internal testers, install from Play Store link, verify IME activation, Sinhala/English typing, upgrades, and crash-free operation.
14. **Closed Testing Track:** If required by your Play Console account type/policy, complete the required closed testing period with opted-in testers before applying for production access.
15. **Open Testing (Optional):** Gather broader device/OEM feedback across Samsung, Xiaomi, Pixel, etc.
16. **Production Release:** Promote tested AAB to Production (recommend staged rollout: 5% → 20% → 50% → 100%), attach [RELEASE_NOTES.md](../RELEASE_NOTES.md).
17. **Monitor Review & Pre-Launch Report:** Inspect Play Console's Pre-Launch Report (screenshots, ANRs, crashes, accessibility hints) and respond to any policy feedback promptly.
18. **Future Updates:** Increment `VERSION_CODE` monotonically in `version.properties`, update `VERSION_NAME`, update `CHANGELOG.md` and `RELEASE_NOTES.md`, tag `vX.Y.Z`, and repeat.

## 3. Keyboard-Specific Policy Verification
- `CallistoKeyboardService` is exported solely with `android.permission.BIND_INPUT_METHOD` and `res/xml/method.xml`.
- Keyboard activation uses standard Android system settings (`ACTION_INPUT_METHOD_SETTINGS`) and picker (`showInputMethodPicker()`), never attempting silent enablement.
- Passwords, PINs, OTPs, payment fields, and `IME_FLAG_NO_PERSONALIZED_LEARNING` disable prediction, learning, voice, and clipboard capture.
- Store descriptions and in-app screens accurately disclose `INTERNET` (optional GIF/AI) and `RECORD_AUDIO` (optional tap-to-speak voice typing) — zero misleading "no internet permission" or "works everywhere" claims.
