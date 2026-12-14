package com.callisto.keys.core.voice.engine

import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceCommitEvent
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.core.voice.privacy.VoicePrivacyGuard
import com.callisto.keys.core.voice.provider.SpeechRecognitionCallback
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.VoiceLanguagePreference
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "VoiceSessionController"

/**
 * Deterministic finite-state controller managing active voice sessions, monotonic session IDs
 * (rejecting stale callbacks), duplicate commit prevention, and sensitive field guards.
 */
@Singleton
class VoiceSessionController @Inject constructor(
    private val provider: SpeechRecognitionProvider,
    private val languageResolver: VoiceLanguageResolver,
    private val privacyGuard: VoicePrivacyGuard,
    private val textProcessor: VoiceTextProcessor,
    private val logger: CallistoLogger,
) : SpeechRecognitionCallback {

    private val sessionIdCounter = AtomicLong(0L)
    private val stateLock = Any()

    private var currentInputSessionToken: Long = 0L
    private var currentIsSensitiveField: Boolean = false
    private var latestPreferences: KeyboardPreferences = KeyboardPreferences()
    private var lastCommittedSessionId: Long = 0L
    private var activeLanguageResolutionTag: String? = null
    private var lastFinalCandidateRaw: String = ""

    private val _snapshot = MutableStateFlow(VoiceSessionSnapshot())
    val snapshot: StateFlow<VoiceSessionSnapshot> = _snapshot.asStateFlow()

    private val _commitEvents = MutableSharedFlow<VoiceCommitEvent>(extraBufferCapacity = 8)
    val commitEvents: SharedFlow<VoiceCommitEvent> = _commitEvents.asSharedFlow()

    fun updateContext(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        preferences: KeyboardPreferences,
    ) {
        var sessionToCancel: Long? = null
        synchronized(stateLock) {
            val tokenChanged = currentInputSessionToken != 0L && currentInputSessionToken != inputSessionToken
            currentInputSessionToken = inputSessionToken
            currentIsSensitiveField = isSensitiveField
            latestPreferences = preferences

            val current = _snapshot.value
            if (current.state.isRecordingActive && (isSensitiveField || tokenChanged)) {
                sessionToCancel = current.sessionId
                _snapshot.value = VoiceSessionSnapshot(
                    inputSessionToken = inputSessionToken,
                    activeLanguage = preferences.voiceLanguagePreference,
                    state = if (isSensitiveField) VoiceInputState.ERROR else VoiceInputState.IDLE,
                    error = if (isSensitiveField) VoiceRecognitionError.sensitiveFieldBlocked() else null,
                )
            } else if (current.state == VoiceInputState.IDLE) {
                _snapshot.update {
                    it.copy(
                        inputSessionToken = inputSessionToken,
                        activeLanguage = preferences.voiceLanguagePreference,
                    )
                }
            }
        }
        sessionToCancel?.let { provider.cancel(it) }
    }

    fun markRequestingPermission(preferences: KeyboardPreferences) {
        synchronized(stateLock) {
            _snapshot.value = VoiceSessionSnapshot(
                sessionId = sessionIdCounter.incrementAndGet(),
                inputSessionToken = currentInputSessionToken,
                state = VoiceInputState.REQUESTING_PERMISSION,
                activeLanguage = preferences.voiceLanguagePreference,
            )
        }
    }

    fun markPermissionDenied(permanentlyDenied: Boolean) {
        synchronized(stateLock) {
            _snapshot.update {
                it.copy(
                    state = VoiceInputState.ERROR,
                    error = VoiceRecognitionError.permissionDenied(permanentlyDenied),
                    awaitingConfirmation = false,
                )
            }
        }
    }

    fun startSession(preferences: KeyboardPreferences, isSensitiveField: Boolean, inputSessionToken: Long) {
        val currentState: VoiceSessionSnapshot
        val newSessionId: Long
        val resolutionTag: String?
        val config: VoiceSessionConfig
        val languageNote: String?
        val onDeviceActive: Boolean

        synchronized(stateLock) {
            currentInputSessionToken = inputSessionToken
            currentIsSensitiveField = isSensitiveField
            latestPreferences = preferences

            privacyGuard.canStartVoiceSession(
                isSensitiveField = isSensitiveField,
                voiceTypingEnabled = preferences.voiceTypingEnabled,
            )?.let { blocked ->
                _snapshot.value = VoiceSessionSnapshot(
                    inputSessionToken = inputSessionToken,
                    state = VoiceInputState.ERROR,
                    activeLanguage = preferences.voiceLanguagePreference,
                    error = blocked,
                )
                return
            }

            currentState = _snapshot.value
            if (currentState.state == VoiceInputState.INITIALIZING) {
                return
            }

            val caps = provider.getCapabilities()
            if (!caps.isRecognitionAvailable) {
                _snapshot.value = VoiceSessionSnapshot(
                    inputSessionToken = inputSessionToken,
                    state = VoiceInputState.ERROR,
                    activeLanguage = preferences.voiceLanguagePreference,
                    error = VoiceRecognitionError.recognitionUnavailable(),
                )
                return
            }
            val resolution = languageResolver.resolve(preferences.voiceLanguagePreference, caps)

            newSessionId = sessionIdCounter.incrementAndGet()
            activeLanguageResolutionTag = resolution.resolvedTag
            resolutionTag = resolution.resolvedTag
            languageNote = resolution.fallbackNote
            val supportsRequestedOnDevice = supportsTag(caps.onDeviceLanguageTags, resolutionTag)
            onDeviceActive = preferences.voicePreferOffline &&
                caps.isOnDeviceAvailable &&
                supportsRequestedOnDevice
            lastFinalCandidateRaw = ""

            config = VoiceSessionConfig(
                languageTag = resolutionTag,
                autoDetectLanguage = preferences.voiceLanguagePreference == VoiceLanguagePreference.AUTO,
                partialResults = preferences.voiceShowPartialResults,
                stopBehavior = preferences.voiceStopBehavior,
                autoCapitalization = preferences.voiceAutoCapitalization,
                autoPunctuation = preferences.voiceAutoPunctuation,
                preferOffline = preferences.voicePreferOffline,
            )

            _snapshot.value = VoiceSessionSnapshot(
                sessionId = newSessionId,
                inputSessionToken = inputSessionToken,
                state = VoiceInputState.INITIALIZING,
                activeLanguage = preferences.voiceLanguagePreference,
                isOnDeviceActive = onDeviceActive,
                languageNote = languageNote,
            )
            logger.debug(TAG, privacyGuard.sanitizeDiagnosticEvent(newSessionId, VoiceInputState.INITIALIZING))
        }

        if (currentState.state.isRecordingActive && currentState.sessionId > 0L) {
            provider.cancel(currentState.sessionId)
        }
        provider.startListening(newSessionId, config, this)
    }

    fun stopSession() {
        val activeId = synchronized(stateLock) {
            val current = _snapshot.value
            if (!current.state.isRecordingActive) return
            _snapshot.update { it.copy(state = VoiceInputState.PROCESSING) }
            current.sessionId
        }
        provider.stopListening(activeId)
    }

    fun cancelSession() {
        val sessionToCancel = synchronized(stateLock) {
            val current = _snapshot.value
            val prevId = if (current.state.isRecordingActive) current.sessionId else null
            sessionIdCounter.incrementAndGet()
            lastFinalCandidateRaw = ""
            _snapshot.value = VoiceSessionSnapshot(
                sessionId = 0L,
                inputSessionToken = currentInputSessionToken,
                state = VoiceInputState.IDLE,
                activeLanguage = latestPreferences.voiceLanguagePreference,
            )
            prevId
        }
        sessionToCancel?.let { provider.cancel(it) }
    }

    fun confirmPendingTranscript() {
        val eventToEmit: VoiceCommitEvent? = synchronized(stateLock) {
            val current = _snapshot.value
            if (!current.awaitingConfirmation || current.finalTranscript.isBlank()) {
                return@synchronized null
            }
            if (current.sessionId == lastCommittedSessionId) {
                return@synchronized null
            }
            lastCommittedSessionId = current.sessionId
            val event = VoiceCommitEvent(
                sessionId = current.sessionId,
                inputSessionToken = current.inputSessionToken,
                rawText = lastFinalCandidateRaw.ifEmpty { current.finalTranscript },
                languageTag = activeLanguageResolutionTag,
                autoCapitalization = latestPreferences.voiceAutoCapitalization,
                autoPunctuation = latestPreferences.voiceAutoPunctuation,
            )
            _snapshot.value = VoiceSessionSnapshot(
                inputSessionToken = currentInputSessionToken,
                state = VoiceInputState.IDLE,
                activeLanguage = latestPreferences.voiceLanguagePreference,
            )
            event
        }
        eventToEmit?.let { _commitEvents.tryEmit(it) }
    }

    fun clearToIdle() {
        cancelSession()
    }

    fun release() {
        cancelSession()
        provider.release()
    }

    override fun onReadyForSpeech(sessionId: Long) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            _snapshot.update { it.copy(state = VoiceInputState.LISTENING, error = null) }
            logger.debug(TAG, privacyGuard.sanitizeDiagnosticEvent(sessionId, VoiceInputState.LISTENING))
        }
    }

    override fun onBeginningOfSpeech(sessionId: Long) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            _snapshot.update { it.copy(state = VoiceInputState.LISTENING) }
        }
    }

    override fun onRmsChanged(sessionId: Long, rmsDb: Float) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            _snapshot.update { it.copy(rmsDb = rmsDb) }
        }
    }

    override fun onEndOfSpeech(sessionId: Long) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            val currentState = _snapshot.value.state
            if (currentState == VoiceInputState.LISTENING || currentState == VoiceInputState.PARTIAL_RESULT) {
                _snapshot.update { it.copy(state = VoiceInputState.PROCESSING) }
            }
        }
    }

    override fun onPartialResult(sessionId: Long, text: String) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId) || !latestPreferences.voiceShowPartialResults) return
            val isSinhala = activeLanguageResolutionTag?.startsWith("si", ignoreCase = true) == true ||
                latestPreferences.voiceLanguagePreference == VoiceLanguagePreference.SINHALA
            val preview = textProcessor.processTranscript(
                rawText = text,
                autoCapitalization = latestPreferences.voiceAutoCapitalization,
                autoPunctuation = latestPreferences.voiceAutoPunctuation,
                isSinhalaContext = isSinhala,
            )
            if (preview.isEmpty()) return
            _snapshot.update {
                if (it.partialTranscript == preview && it.state == VoiceInputState.PARTIAL_RESULT) {
                    it
                } else {
                    it.copy(
                        state = VoiceInputState.PARTIAL_RESULT,
                        partialTranscript = preview,
                    )
                }
            }
        }
    }

    override fun onFinalResult(sessionId: Long, text: String, alternatives: List<String>) {
        val commitEvent: VoiceCommitEvent? = synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            if (sessionId == lastCommittedSessionId) return

            val isSinhala = activeLanguageResolutionTag?.startsWith("si", ignoreCase = true) == true ||
                latestPreferences.voiceLanguagePreference == VoiceLanguagePreference.SINHALA
            val formattedPreview = textProcessor.processTranscript(
                rawText = text,
                autoCapitalization = latestPreferences.voiceAutoCapitalization,
                autoPunctuation = latestPreferences.voiceAutoPunctuation,
                isSinhalaContext = isSinhala,
            )
            if (formattedPreview.isEmpty()) {
                _snapshot.update {
                    it.copy(
                        state = VoiceInputState.ERROR,
                        error = VoiceRecognitionError(
                            code = VoiceErrorCode.INVALID_RESULT,
                            userMessage = "Recognized text was empty.",
                        ),
                    )
                }
                return
            }

            if (latestPreferences.voiceAutoInsertFinal) {
                lastCommittedSessionId = sessionId
                val event = VoiceCommitEvent(
                    sessionId = sessionId,
                    inputSessionToken = _snapshot.value.inputSessionToken,
                    rawText = text,
                    languageTag = activeLanguageResolutionTag,
                    autoCapitalization = latestPreferences.voiceAutoCapitalization,
                    autoPunctuation = latestPreferences.voiceAutoPunctuation,
                )
                _snapshot.value = VoiceSessionSnapshot(
                    sessionId = 0L,
                    inputSessionToken = currentInputSessionToken,
                    state = VoiceInputState.IDLE,
                    activeLanguage = latestPreferences.voiceLanguagePreference,
                    finalTranscript = formattedPreview,
                )
                logger.debug(TAG, privacyGuard.sanitizeDiagnosticEvent(sessionId, VoiceInputState.FINAL_RESULT))
                event
            } else {
                lastFinalCandidateRaw = text
                _snapshot.update {
                    it.copy(
                        state = VoiceInputState.FINAL_RESULT,
                        partialTranscript = formattedPreview,
                        finalTranscript = formattedPreview,
                        awaitingConfirmation = true,
                        error = null,
                    )
                }
                null
            }
        }
        commitEvent?.let { _commitEvents.tryEmit(it) }
    }

    override fun onError(sessionId: Long, error: VoiceRecognitionError) {
        synchronized(stateLock) {
            if (!isActiveSession(sessionId)) return
            logger.warn(
                TAG,
                privacyGuard.sanitizeDiagnosticEvent(sessionId, VoiceInputState.ERROR, error.code),
                null,
            )
            _snapshot.update {
                it.copy(
                    state = VoiceInputState.ERROR,
                    error = error,
                    awaitingConfirmation = false,
                )
            }
        }
    }

    private fun isActiveSession(sessionId: Long): Boolean {
        val current = _snapshot.value
        return sessionId > 0L && current.sessionId == sessionId
    }

    private fun supportsTag(tags: Set<String>, targetTag: String?): Boolean {
        if (targetTag.isNullOrBlank()) return tags.isNotEmpty()
        if (tags.isEmpty()) return false
        val targetLower = targetTag.lowercase()
        val targetPrimary = targetLower.substringBefore('-')
        return tags.any { raw ->
            val candidate = raw.lowercase()
            candidate == targetLower || candidate.substringBefore('-') == targetPrimary
        }
    }
}
