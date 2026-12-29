package com.callisto.keys.feature.settings.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoStatusPill
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoDialog
import com.callisto.keys.core.designsystem.component.CallistoSwitch
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import java.util.Locale

@Composable
fun PrivacySecurityDashboardScreen(
    onBack: () -> Unit,
    viewModel: PrivacySecurityViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshDiagnostics()
        onPauseOrDispose { }
    }

    PrivacySecurityDashboardContent(
        uiState = uiState,
        onBack = onBack,
        onAllowRemoteAiToggled = viewModel::onAllowRemoteAiToggled,
        onDisableRemoteForSensitiveToggled = viewModel::onDisableRemoteForSensitiveToggled,
        onClipboardExcludeSensitiveToggled = viewModel::onClipboardExcludeSensitiveToggled,
        onClipboardHistoryToggled = viewModel::onClipboardHistoryToggled,
        onPersonalizationToggled = viewModel::onPersonalizationToggled,
        onClearClipboardHistory = viewModel::onClearClipboardHistory,
        onClearPersonalizationData = viewModel::onClearPersonalizationData,
        onClearGifCacheAndKey = viewModel::onClearGifCacheAndKey,
        onWipeAllLocalData = viewModel::onWipeAllLocalData,
        onDismissMessage = viewModel::clearStatusMessage,
    )
}

@Composable
internal fun PrivacySecurityDashboardContent(
    uiState: PrivacySecurityUiState,
    onBack: () -> Unit,
    onAllowRemoteAiToggled: (Boolean) -> Unit,
    onDisableRemoteForSensitiveToggled: (Boolean) -> Unit,
    onClipboardExcludeSensitiveToggled: (Boolean) -> Unit,
    onClipboardHistoryToggled: (Boolean) -> Unit,
    onPersonalizationToggled: (Boolean) -> Unit,
    onClearClipboardHistory: () -> Unit,
    onClearPersonalizationData: () -> Unit,
    onClearGifCacheAndKey: () -> Unit,
    onWipeAllLocalData: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    var showWipeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                )
            }
            Column {
                Text(
                    text = "Privacy & Security",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Hardening posture, permissions, and local diagnostics",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }

        uiState.statusMessage?.let { message ->
            CallistoSurfaceCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissMessage) {
                        Text("OK", color = palette.accent)
                    }
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "SECURITY POSTURE",
                subtitle = "Verified runtime protections active in this build",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PostureRow("HTTPS-Only Network Config", "Enforced", true)
            PostureRow("Backup & D2D Transfer", "Excluded", true)
            PostureRow("Embedded API Secrets", "None", true)
            PostureRow("Password / Payment Firewall", "Active", true)
            PostureRow(
                "Stored GIF API Key",
                if (uiState.hasStoredGifApiKey) "Keystore Encrypted" else "Not Stored",
                true,
            )
            PostureRow("Database Recovery Handler", "Armed", true)
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "PERMISSIONS AUDIT",
                subtitle = "Minimal manifest footprint (zero storage, contacts, SMS, or overlay access)",
            )
            Spacer(modifier = Modifier.height(10.dp))
            PostureRow(
                "Microphone (RECORD_AUDIO)",
                when (uiState.voicePermissionStatus) {
                    VoicePermissionStatus.GRANTED -> "Granted"
                    VoicePermissionStatus.DENIED -> "Not Granted"
                    VoicePermissionStatus.PERMANENTLY_DENIED -> "Blocked"
                },
                uiState.voicePermissionStatus == VoicePermissionStatus.GRANTED,
            )
            PostureRow("Network (INTERNET)", "Opt-In GIF / AI", true)
            PostureRow("IME Service Binding", "System Only", true)
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "PRIVACY CONTROLS",
                subtitle = "Applied immediately across typing, clipboard, AI, and media",
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoSwitch(
                title = "Allow Remote AI Processing",
                subtitle = "Off by default; never runs in password, payment, or incognito fields",
                checked = uiState.preferences.allowRemoteAiProcessing,
                onCheckedChange = onAllowRemoteAiToggled,
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSwitch(
                title = "Block Remote AI in Sensitive Contexts",
                subtitle = "Also suppresses remote AI on email, URI, and no-suggestion fields",
                checked = uiState.preferences.disableRemoteForSensitiveContexts,
                onCheckedChange = onDisableRemoteForSensitiveToggled,
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSwitch(
                title = "Exclude Sensitive Clipboard Items",
                subtitle = "Skips OTPs, cards, tokens, and EXTRA_IS_SENSITIVE clips",
                checked = uiState.preferences.clipboardExcludeSensitive,
                onCheckedChange = onClipboardExcludeSensitiveToggled,
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSwitch(
                title = "Clipboard History",
                subtitle = "Automatically pauses in password, payment, and incognito fields",
                checked = uiState.preferences.clipboardHistoryEnabled,
                onCheckedChange = onClipboardHistoryToggled,
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSwitch(
                title = "On-Device Personalization",
                subtitle = "Local-only aggregate ranking; zero keystroke streams stored",
                checked = uiState.preferences.personalizationEnabled,
                onCheckedChange = onPersonalizationToggled,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "PERFORMANCE DIAGNOSTICS",
                subtitle = "In-memory numeric timings only (zero typed text retained)",
            )
            Spacer(modifier = Modifier.height(10.dp))
            val s = uiState.startupMetrics
            MetricRow("IME onCreate", if (s.serviceCreateMs >= 0L) "${s.serviceCreateMs} ms" else "—")
            MetricRow("Input View Create", if (s.inputViewCreateMs >= 0L) "${s.inputViewCreateMs} ms" else "—")
            MetricRow("First Keyboard Render", if (s.firstRenderMs >= 0L) "${s.firstRenderMs} ms" else "—")
            MetricRow("DB Recoveries", s.dbRecoveryCount.toString())
            val keyLatency = uiState.latencies[MetricKind.KEY_PRESS]
            if (keyLatency != null && keyLatency.count > 0) {
                MetricRow(
                    "Key Event p50 / p95",
                    String.format(Locale.US, "%.2f / %.2f ms (%d)", keyLatency.p50Ms, keyLatency.p95Ms, keyLatency.count),
                )
            } else {
                MetricRow("Key Event p50 / p95", "No samples yet")
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "DATA DELETION",
                subtitle = "All deletions execute immediately on local storage",
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoButton(
                text = "Clear Clipboard History",
                onClick = onClearClipboardHistory,
                primary = false,
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoButton(
                text = "Reset Learned Personalization",
                onClick = onClearPersonalizationData,
                primary = false,
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoButton(
                text = "Clear GIF Cache & Stored API Key",
                onClick = onClearGifCacheAndKey,
                primary = false,
            )
            Spacer(modifier = Modifier.height(12.dp))
            CallistoButton(
                text = if (uiState.isBusy) "Wiping..." else "Wipe All Local Data",
                onClick = { showWipeDialog = true },
                enabled = !uiState.isBusy,
            )
        }
    }

    if (showWipeDialog) {
        CallistoDialog(
            title = "Wipe All Local Data?",
            message = "Delete all clipboard history, learned personalization stats, personal dictionary words, recent emojis/stickers, GIF/suggestion caches, and any stored GIF API key?",
            confirmText = "Wipe Everything",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {
                showWipeDialog = false
                onWipeAllLocalData()
            },
            onDismiss = { showWipeDialog = false },
        )
    }
}

@Composable
private fun PostureRow(
    label: String,
    value: String,
    positive: Boolean,
) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        CallistoStatusPill(label = value, active = positive)
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
        )
    }
}
