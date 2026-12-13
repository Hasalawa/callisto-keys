package com.callisto.keys.core.voice.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class VoicePermissionStatus {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
}

/**
 * Encapsulates runtime `RECORD_AUDIO` status without leaking Activity references into `:keyboard:service`.
 */
interface VoicePermissionManager {
    fun checkStatus(): VoicePermissionStatus
    fun hasMicrophonePermission(): Boolean
    fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean)
    fun resetDenialTracking()
}

@Singleton
class AndroidVoicePermissionManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : VoicePermissionManager {

    private val prefs by lazy(LazyThreadSafetyMode.NONE) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun checkStatus(): VoicePermissionStatus {
        if (hasMicrophonePermission()) {
            if (prefs.getBoolean(KEY_PERMANENTLY_DENIED, false)) {
                prefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, false).apply()
            }
            return VoicePermissionStatus.GRANTED
        }
        return if (prefs.getBoolean(KEY_PERMANENTLY_DENIED, false)) {
            VoicePermissionStatus.PERMANENTLY_DENIED
        } else {
            VoicePermissionStatus.DENIED
        }
    }

    override fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        if (granted) {
            prefs.edit()
                .putBoolean(KEY_HAS_ASKED, true)
                .putBoolean(KEY_PERMANENTLY_DENIED, false)
                .apply()
        } else {
            val previouslyAsked = prefs.getBoolean(KEY_HAS_ASKED, false)
            val permanentlyDenied = previouslyAsked && !shouldShowRationale
            prefs.edit()
                .putBoolean(KEY_HAS_ASKED, true)
                .putBoolean(KEY_PERMANENTLY_DENIED, permanentlyDenied)
                .apply()
        }
    }

    override fun resetDenialTracking() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "callisto_voice_permission_state"
        const val KEY_HAS_ASKED = "has_asked_record_audio"
        const val KEY_PERMANENTLY_DENIED = "permanently_denied_record_audio"
    }
}
