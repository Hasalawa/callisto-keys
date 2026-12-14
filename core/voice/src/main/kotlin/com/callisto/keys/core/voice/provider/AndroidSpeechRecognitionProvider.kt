package com.callisto.keys.core.voice.provider

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.domain.model.VoiceStopBehavior
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AndroidSpeechProvider"

/**
 * Production Android [SpeechRecognizer] implementation respecting main-thread lifecycle,
 * optional on-device recognizer routing on API 31+, and zero transcript logging.
 */
@Singleton
class AndroidSpeechRecognitionProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: CallistoLogger,
) : SpeechRecognitionProvider {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val supportExecutor by lazy(LazyThreadSafetyMode.NONE) { Executors.newSingleThreadExecutor() }

    @Volatile
    private var cachedSupportedLanguages: Set<String> = emptySet()

    @Volatile
    private var cachedOnDeviceLanguages: Set<String> = emptySet()

    private var recognizer: SpeechRecognizer? = null
    private var activeSessionId: Long = 0L
    private var activeCallback: SpeechRecognitionCallback? = null
    private var activeConfig: VoiceSessionConfig? = null
    private var usedOnDeviceForActiveSession: Boolean = false
    private var retriedOnlineSessionId: Long = 0L

    override fun isAvailable(): Boolean = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context) || isOnDeviceAvailable()
    }.getOrDefault(false)

    override fun isOnDeviceAvailable(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
    } else {
        false
    }

    override fun getSupportedLanguages(): Set<String> = cachedSupportedLanguages

    override fun getCapabilities(): VoiceProviderCapabilities {
        val available = isAvailable()
        val onDevice = isOnDeviceAvailable()
        val summary = when {
            onDevice -> "Device speech recognition + offline capable"
            available -> "Android system speech recognition service"
            else -> "No compatible speech recognition service detected"
        }
        return VoiceProviderCapabilities(
            isRecognitionAvailable = available,
            isOnDeviceAvailable = onDevice,
            supportedLanguageTags = cachedSupportedLanguages,
            onDeviceLanguageTags = cachedOnDeviceLanguages,
            providerSummary = summary,
        )
    }

    override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isAvailable()) {
            queryApi33RecognitionSupport(onUpdated)
        } else {
            onUpdated(getCapabilities())
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun queryApi33RecognitionSupport(onUpdated: (VoiceProviderCapabilities) -> Unit) {
        runOnMain {
            val probeIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            // 1. Query general/online recognizer so cloud languages such as si-LK are discovered
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                var cloudProbe: SpeechRecognizer? = null
                runCatching {
                    cloudProbe = SpeechRecognizer.createSpeechRecognizer(context)
                    cloudProbe?.checkRecognitionSupport(
                        probeIntent,
                        supportExecutor,
                        object : RecognitionSupportCallback {
                            override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                                val tags = (
                                    recognitionSupport.installedOnDeviceLanguages +
                                        recognitionSupport.supportedOnDeviceLanguages +
                                        recognitionSupport.onlineLanguages
                                    ).toSet()
                                if (tags.isNotEmpty()) {
                                    cachedSupportedLanguages = tags
                                }
                                runOnMain { cloudProbe?.destroy() }
                                onUpdated(getCapabilities())
                            }

                            override fun onError(error: Int) {
                                runOnMain { cloudProbe?.destroy() }
                                onUpdated(getCapabilities())
                            }
                        },
                    )
                }.onFailure {
                    cloudProbe?.destroy()
                }
            }

            // 2. Separately query on-device recognizer strictly for installed offline packs
            if (isOnDeviceAvailable()) {
                var offlineProbe: SpeechRecognizer? = null
                runCatching {
                    offlineProbe = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                    offlineProbe?.checkRecognitionSupport(
                        probeIntent,
                        supportExecutor,
                        object : RecognitionSupportCallback {
                            override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                                val installed = recognitionSupport.installedOnDeviceLanguages.toSet()
                                cachedOnDeviceLanguages = installed
                                if (cachedSupportedLanguages.isEmpty()) {
                                    val fallbackTags = (
                                        installed +
                                            recognitionSupport.supportedOnDeviceLanguages +
                                            recognitionSupport.onlineLanguages
                                        ).toSet()
                                    if (fallbackTags.isNotEmpty()) {
                                        cachedSupportedLanguages = fallbackTags
                                    }
                                }
                                runOnMain { offlineProbe?.destroy() }
                                onUpdated(getCapabilities())
                            }

                            override fun onError(error: Int) {
                                runOnMain { offlineProbe?.destroy() }
                                onUpdated(getCapabilities())
                            }
                        },
                    )
                }.onFailure {
                    offlineProbe?.destroy()
                    onUpdated(getCapabilities())
                }
            }
        }
    }

    override fun startListening(
        sessionId: Long,
        config: VoiceSessionConfig,
        callback: SpeechRecognitionCallback,
    ) {
        if (!isAvailable()) {
            callback.onError(sessionId, VoiceRecognitionError.recognitionUnavailable())
            return
        }
        startListeningInternal(
            sessionId = sessionId,
            config = config,
            callback = callback,
            forceOnline = false,
        )
    }

    private fun startListeningInternal(
        sessionId: Long,
        config: VoiceSessionConfig,
        callback: SpeechRecognitionCallback,
        forceOnline: Boolean,
    ) {
        runOnMain {
            destroyActiveRecognizerLocked()
            activeSessionId = sessionId
            activeCallback = callback
            activeConfig = config

            val supportsRequestedOnDevice = if (config.languageTag.isNullOrBlank()) {
                true
            } else {
                matchesLanguageTag(cachedOnDeviceLanguages, config.languageTag)
            }
            val useOnDevice = !forceOnline &&
                config.preferOffline &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                isOnDeviceAvailable() &&
                supportsRequestedOnDevice &&
                SpeechRecognizer.isRecognitionAvailable(context).let { cloudOk ->
                    // If offline pack is not explicitly confirmed, only force on-device if no cloud service exists
                    cachedOnDeviceLanguages.isNotEmpty() || !cloudOk
                }
            usedOnDeviceForActiveSession = useOnDevice

            val created = runCatching {
                if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
            }.getOrNull()

            if (created == null) {
                activeCallback = null
                activeConfig = null
                usedOnDeviceForActiveSession = false
                callback.onError(sessionId, VoiceRecognitionError.recognitionUnavailable())
                return@runOnMain
            }

            created.setRecognitionListener(SessionRecognitionListener(sessionId))
            recognizer = created

            val intent = buildRecognizerIntent(config, forceOnline = !useOnDevice)
            runCatching {
                created.startListening(intent)
                logger.debug(
                    TAG,
                    "Started voice session=$sessionId lang=${config.languageTag ?: "sys"} onDevice=$useOnDevice forceOnline=$forceOnline",
                )
            }.onFailure { error ->
                logger.warn(TAG, "Failed to start SpeechRecognizer for session=$sessionId", error)
                destroyActiveRecognizerLocked()
                activeCallback = null
                activeConfig = null
                usedOnDeviceForActiveSession = false
                callback.onError(
                    sessionId,
                    VoiceRecognitionError(
                        code = VoiceErrorCode.MICROPHONE_UNAVAILABLE,
                        userMessage = "Could not start the microphone right now.",
                    ),
                )
            }
        }
    }

    override fun stopListening(sessionId: Long) {
        runOnMain {
            if (activeSessionId == sessionId) {
                runCatching { recognizer?.stopListening() }
            }
        }
    }

    override fun cancel(sessionId: Long) {
        runOnMain {
            if (activeSessionId == sessionId) {
                activeCallback = null
                activeConfig = null
                usedOnDeviceForActiveSession = false
                destroyActiveRecognizerLocked()
                logger.debug(TAG, "Cancelled voice session=$sessionId")
            }
        }
    }

    override fun release() {
        runOnMain {
            activeCallback = null
            activeConfig = null
            usedOnDeviceForActiveSession = false
            activeSessionId = 0L
            destroyActiveRecognizerLocked()
        }
    }

    private fun destroyActiveRecognizerLocked() {
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun matchesLanguageTag(tags: Set<String>, targetTag: String): Boolean {
        if (tags.isEmpty()) return false
        val targetLower = targetTag.lowercase()
        val targetPrimary = targetLower.substringBefore('-')
        return tags.any { raw ->
            val candidate = raw.lowercase()
            candidate == targetLower || candidate.substringBefore('-') == targetPrimary
        }
    }

    private fun buildRecognizerIntent(
        config: VoiceSessionConfig,
        forceOnline: Boolean,
    ): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, config.partialResults)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)

        if (!config.languageTag.isNullOrBlank()) {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, config.languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, config.languageTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
        }
        if (config.preferOffline && !forceOnline) {
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        if (config.stopBehavior == VoiceStopBehavior.MANUAL_STOP) {
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 8_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 8_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 20_000L)
        }
    }

    private inner class SessionRecognitionListener(
        private val boundSessionId: Long,
    ) : RecognitionListener {

        private fun activeCb(): SpeechRecognitionCallback? =
            if (activeSessionId == boundSessionId) activeCallback else null

        override fun onReadyForSpeech(params: Bundle?) {
            activeCb()?.onReadyForSpeech(boundSessionId)
        }

        override fun onBeginningOfSpeech() {
            activeCb()?.onBeginningOfSpeech(boundSessionId)
        }

        override fun onRmsChanged(rmsdB: Float) {
            activeCb()?.onRmsChanged(boundSessionId, rmsdB)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            activeCb()?.onEndOfSpeech(boundSessionId)
        }

        override fun onError(error: Int) {
            val cb = activeCb() ?: return
            val currentCfg = activeConfig
            if (
                (error == 12 || error == 13) &&
                usedOnDeviceForActiveSession &&
                retriedOnlineSessionId != boundSessionId &&
                currentCfg != null &&
                SpeechRecognizer.isRecognitionAvailable(context)
            ) {
                retriedOnlineSessionId = boundSessionId
                usedOnDeviceForActiveSession = false
                logger.warn(TAG, "On-device speech unavailable (code=$error) for ${currentCfg.languageTag}; falling back to online recognizer")
                startListeningInternal(
                    sessionId = boundSessionId,
                    config = currentCfg.copy(preferOffline = false),
                    callback = cb,
                    forceOnline = true,
                )
                return
            }
            val failedLang = currentCfg?.languageTag
            destroyActiveRecognizerLocked()
            activeCallback = null
            activeConfig = null
            usedOnDeviceForActiveSession = false
            cb.onError(boundSessionId, mapAndroidError(error, failedLang))
        }

        override fun onResults(results: Bundle?) {
            val cb = activeCb() ?: return
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = matches.firstOrNull().orEmpty()
            destroyActiveRecognizerLocked()
            activeCallback = null
            if (best.isBlank()) {
                cb.onError(
                    boundSessionId,
                    VoiceRecognitionError(
                        code = VoiceErrorCode.NO_SPEECH,
                        userMessage = "No clear speech was detected. Try speaking again.",
                    ),
                )
            } else {
                cb.onFinalResult(boundSessionId, best, matches.drop(1))
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val cb = activeCb() ?: return
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (partial.isNotBlank()) {
                cb.onPartialResult(boundSessionId, partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun mapAndroidError(errorCode: Int, languageTag: String?): VoiceRecognitionError = when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> VoiceRecognitionError(
            code = VoiceErrorCode.AUDIO_ERROR,
            userMessage = "Microphone audio error occurred. Please try again.",
        )

        SpeechRecognizer.ERROR_CLIENT -> VoiceRecognitionError(
            code = VoiceErrorCode.CANCELLED,
            userMessage = "Voice input stopped.",
        )

        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceRecognitionError.permissionDenied()

        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        -> VoiceRecognitionError(
            code = VoiceErrorCode.NETWORK_UNAVAILABLE,
            userMessage = "Speech service requires a network connection when offline packs are unavailable.",
        )

        SpeechRecognizer.ERROR_NO_MATCH -> VoiceRecognitionError(
            code = VoiceErrorCode.NO_SPEECH,
            userMessage = "Could not catch that. Please try speaking again.",
        )

        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceRecognitionError(
            code = VoiceErrorCode.SESSION_INTERRUPTED,
            userMessage = "Speech recognizer is busy. Tap the mic to retry.",
        )

        SpeechRecognizer.ERROR_SERVER,
        11, // ERROR_SERVER_DISCONNECTED
        -> VoiceRecognitionError(
            code = VoiceErrorCode.SERVICE_DISCONNECTED,
            userMessage = "Speech recognition service disconnected.",
        )

        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceRecognitionError(
            code = VoiceErrorCode.TIMEOUT,
            userMessage = "No speech heard before timeout.",
        )

        12, // ERROR_LANGUAGE_NOT_SUPPORTED
        13, // ERROR_LANGUAGE_UNAVAILABLE
        -> if (languageTag?.startsWith("si", ignoreCase = true) == true) {
            VoiceRecognitionError(
                code = VoiceErrorCode.LANGUAGE_UNAVAILABLE,
                userMessage = "Sinhala voice typing requires Google Speech Services & internet.",
            )
        } else {
            VoiceRecognitionError.languageUnavailable("Selected")
        }

        10 -> VoiceRecognitionError(
            code = VoiceErrorCode.SPEECH_TOO_LONG,
            userMessage = "Recording reached the provider time limit.",
        )

        else -> VoiceRecognitionError(
            code = VoiceErrorCode.UNKNOWN,
            userMessage = "Voice typing encountered an unexpected issue.",
        )
    }
}
