# Callisto Keys Phase 6 Voice Typing & Multilingual Speech-to-Text

## 1. Architecture Overview

`:core:voice` implements a modular, privacy-first speech-to-text subsystem wired directly into `CallistoKeyboardService` and companion Settings without embedding raw speech logic inside UI or service classes.

- **`VoiceInputManager`**: Clean facade coordinating `VoiceInputEngine`, `VoiceInputRepository`, `VoicePermissionManager`, `VoiceTextProcessor`, and `VoicePrivacyGuard`.
- **`VoiceInputEngine` & `VoiceSessionController`**: Deterministic state machine transitioning cleanly across `IDLE`, `REQUESTING_PERMISSION`, `INITIALIZING`, `LISTENING`, `PROCESSING`, `PARTIAL_RESULT`, `FINAL_RESULT`, `ERROR`, and `STOPPED`. Monotonic `sessionId` tokens discard stale callbacks from previous or cancelled sessions, and `lastCommittedSessionId` prevents duplicate commits.
- **`SpeechRecognitionProvider` & `AndroidSpeechRecognitionProvider`**: Abstracts platform `SpeechRecognizer`. Checks `SpeechRecognizer.isRecognitionAvailable(context)` and API 31+ `SpeechRecognizer.isOnDeviceRecognitionAvailable(context)`, routes main-thread recognizer creation/disposal cleanly, and only creates `createOnDeviceSpeechRecognizer` when `preferOffline = true` and supported on the device — never pretending cloud speech recognition is offline.
- **`VoiceLanguageResolver`**: Resolves `SINHALA` (`si-LK`), `ENGLISH_US` (`en-US`), `ENGLISH_UK` (`en-GB`), `DEVICE_DEFAULT`, and `AUTO` against provider capability metadata (`checkRecognitionSupport` on API 33+), surfacing explicit unsupported notes rather than silently substituting unrelated languages.
- **`VoiceTextProcessor`**: Normalizes Sinhala Unicode (`SinhalaNormalizationService`, NFC) without altering mixed-script tokens (`"මම today office යනවා"`, `"Please මට message එකක් එවන්න"`), formats spacing/newlines safely, applies English sentence-start capitalization & basic spoken punctuation only when enabled, and computes leading insertion spaces around cursor context.

## 2. Runtime Permission & Foreground Service Evaluation

- **Runtime `RECORD_AUDIO` Flow**: Declared in `app/src/main/AndroidManifest.xml` alongside Android 11+ `<queries>` for `android.speech.RecognitionService`. Requested only at runtime when the user explicitly taps the toolbar Microphone button (`VoicePermissionActivity`), with clear rationale and an App Settings deep link when permanently denied.
- **No Foreground Service Required**: Audio capture occurs strictly during an active user-initiated keyboard session and is immediately cancelled in `onFinishInputView`, `onStartInput` (on field/app switch), permission revocation, and `onDestroy`. Therefore no background audio recording or foreground service is introduced.

## 3. InputConnection & Privacy Guarantees

- **Session-Token Guard**: `CallistoKeyboardService` assigns a fresh `currentInputSessionToken` whenever `onStartInput` binds a new editor. `VoicePrivacyGuard.canCommitTranscript(...)` rejects delayed results if the user switched applications or moved into a password/sensitive field.
- **Zero Audio/Transcript Logging or Storage**: No audio files are written, no spoken words are saved to disk or transmitted to Callisto AI providers without explicit user consent, and `sanitizeDiagnosticEvent(...)` logs strictly numeric session IDs, states, and error codes (`FatalCount=0`).
- **Sensitive Fields Blocked**: Password, PIN, payment, `IME_FLAG_NO_PERSONALIZED_LEARNING`, and `TYPE_TEXT_FLAG_NO_SUGGESTIONS` contexts hide the mic button and reject voice starts (`SENSITIVE_FIELD_BLOCKED`).

## 4. Verification & Device Limitations

- Verified on Android 15 (`android-35;google_apis;x86_64`, `CallistoKeyboardViewTest` 6/6 OK, `CallistoAppInstrumentationTest` 1/1 OK) and live IME sessions:
  - Discovered `com.google.android.as` (`AiAiSpeechRecognitionService`) and `com.google.android.tts` (`GoogleTTSRecognitionService`) via `pm query-services -a android.speech.RecognitionService`.
  - Confirmed `VoicePermissionActivity` launches when `RECORD_AUDIO` is denied, and `AndroidSpeechRecognitionProvider` binds cleanly (`VoiceSessionController: voice_session=3 state=INITIALIZING -> LISTENING`) once `RECORD_AUDIO` is granted.
  - On the headless x86_64 emulator without downloaded offline language packs or live human Sinhala speech audio, `SodaSpeechRecognizer` logged offline pack unavailability (`error 13`). Live spoken Sinhala (`si-LK`) accuracy and offline voice recognition depend on the user's physical Android device, installed Google/OEM Speech Services packs, and active language support.
