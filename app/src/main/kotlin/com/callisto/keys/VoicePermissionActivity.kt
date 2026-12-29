package com.callisto.keys

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.CallistoTheme
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Focused runtime permission activity launched only when the user explicitly activates
 * keyboard voice typing without [Manifest.permission.RECORD_AUDIO].
 */
@AndroidEntryPoint
class VoicePermissionActivity : ComponentActivity() {

    @Inject
    lateinit var voiceInputManager: VoiceInputManager

    private var permissionStatus by mutableStateOf(VoicePermissionStatus.DENIED)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val showRationale = shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
        voiceInputManager.permissionManager.recordPermissionResult(
            granted = granted,
            shouldShowRationale = showRationale,
        )
        permissionStatus = voiceInputManager.permissionManager.checkStatus()
        if (granted) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action != ACTION_REQUEST_VOICE_PERMISSION) {
            finish()
            return
        }
        permissionStatus = voiceInputManager.permissionManager.checkStatus()
        if (permissionStatus == VoicePermissionStatus.GRANTED) {
            finish()
            return
        }

        setContent {
            CallistoTheme {
                val palette = LocalCallistoPalette.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background.copy(alpha = 0.92f))
                        .safeDrawingPadding()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CallistoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CallistoSectionHeader(
                                title = "MICROPHONE ACCESS",
                                subtitle = "Required only while actively dictating Sinhala or English voice input",
                            )
                            Text(
                                text = "Callisto Keys activates the microphone only when you tap the Mic button and stops capture immediately on release, cancel, or field switch. Audio is never saved locally or sent when voice typing is idle. Android's active speech recognition provider may process speech remotely when offline speech packs are unavailable.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (permissionStatus == VoicePermissionStatus.PERMANENTLY_DENIED) {
                                CallistoButton(
                                    text = "Open App Settings",
                                    onClick = { openAppPermissionSettings() },
                                )
                            } else {
                                CallistoButton(
                                    text = "Allow Microphone Access",
                                    onClick = {
                                        requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                )
                            }
                            CallistoButton(
                                text = "Not Now",
                                onClick = {
                                    voiceInputManager.cancel()
                                    finish()
                                },
                                primary = false,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val updated = voiceInputManager.permissionManager.checkStatus()
        permissionStatus = updated
        if (updated == VoicePermissionStatus.GRANTED) {
            finish()
        }
    }

    private fun openAppPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        )
        runCatching { startActivity(intent) }
    }

    companion object {
        const val ACTION_REQUEST_VOICE_PERMISSION = "com.callisto.keys.action.REQUEST_VOICE_PERMISSION"
    }
}
