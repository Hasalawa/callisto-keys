package com.callisto.keys.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.designsystem.CallistoLogoMark
import com.callisto.keys.core.designsystem.CallistoPrimaryButton
import com.callisto.keys.core.designsystem.CallistoSecondaryButton
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoStatusPill
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.ImeSystemActions
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.keyboard.presentation.CallistoKeyboardPreview

@Composable
fun DashboardScreen(
    onOpenOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemeStore: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenPersonalization: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit = {},
    onOpenAbout: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            viewModel.refreshStatus()
        }
    }

    DashboardContent(
        uiState = uiState,
        onEnableClick = {
            when (val res = ImeSystemActions.openInputMethodSettings(context)) {
                is AppResult.Success -> viewModel.clearError()
                is AppResult.Failure -> viewModel.reportActionError(res.message)
            }
        },
        onSelectClick = {
            when (val res = ImeSystemActions.showInputMethodPicker(context)) {
                is AppResult.Success -> viewModel.clearError()
                is AppResult.Failure -> viewModel.reportActionError(res.message)
            }
        },
        onOpenOnboarding = onOpenOnboarding,
        onOpenSettings = onOpenSettings,
        onOpenThemeStore = onOpenThemeStore,
        onOpenThemeStudio = onOpenThemeStudio,
        onOpenPersonalization = onOpenPersonalization,
        onOpenPrivacySecurity = onOpenPrivacySecurity,
        onOpenAbout = onOpenAbout,
        onDismissError = viewModel::clearError,
    )
}

@Composable
internal fun DashboardContent(
    uiState: DashboardUiState,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemeStore: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenPersonalization: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onDismissError: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()
    var testInputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CallistoLogoMark(size = 44.dp)
                Column {
                    Text(
                        text = "Callisto Keys",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Multilingual · Offline-First IME",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            CallistoStatusPill(
                label = if (uiState.activationState.isFullyReady) "Ready" else "Setup Needed",
                active = uiState.activationState.isFullyReady,
            )
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = palette.accent)
            }
        }

        uiState.errorMessage?.let { error ->
            CallistoSurfaceCard(highlighted = true) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.warning,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissError) {
                        Text("Dismiss", color = palette.accent)
                    }
                }
            }
        }

        CallistoSurfaceCard(highlighted = !uiState.activationState.isFullyReady) {
            CallistoSectionHeader(
                title = "KEYBOARD STATUS",
                subtitle = if (uiState.activationState.isFullyReady) {
                    "Callisto Keys is enabled and selected as your active keyboard."
                } else {
                    "Complete both steps below to type with Callisto Keys across Android apps."
                },
            )
            Spacer(modifier = Modifier.height(14.dp))

            StatusRow(
                title = "System Keyboard Enabled",
                statusText = if (uiState.activationState.isEnabled) "Enabled" else "Not Enabled",
                active = uiState.activationState.isEnabled,
            )
            Spacer(modifier = Modifier.height(10.dp))
            StatusRow(
                title = "Current Active Keyboard",
                statusText = if (uiState.activationState.isSelected) "Callisto Keys" else "Other Keyboard",
                active = uiState.activationState.isSelected,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!uiState.activationState.isEnabled) {
                    CallistoPrimaryButton(
                        text = "Enable Keyboard",
                        onClick = onEnableClick,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CallistoSecondaryButton(
                        text = "Enable Settings",
                        onClick = onEnableClick,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (uiState.activationState.isEnabled && !uiState.activationState.isSelected) {
                    CallistoPrimaryButton(
                        text = "Select Keyboard",
                        onClick = onSelectClick,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CallistoSecondaryButton(
                        text = "Select Keyboard",
                        onClick = onSelectClick,
                        enabled = uiState.activationState.isEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "TYPING SANDBOX",
                subtitle = "Test real input with the selected system keyboard. Text is kept ephemeral in memory.",
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = testInputText,
                onValueChange = { testInputText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Tap here to test typing with Callisto Keys...",
                        color = palette.textSecondary,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent,
                ),
                singleLine = false,
                minLines = 2,
                maxLines = 4,
            )
            if (testInputText.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { testInputText = "" }) {
                        Text("Clear", color = palette.accent)
                    }
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "LIVE KEYBOARD PREVIEW",
                subtitle = "${uiState.activeTheme.name} · ${uiState.preferences.heightPreset.displayName} (${uiState.preferences.effectiveHeightDp}dp)",
            )
            Spacer(modifier = Modifier.height(12.dp))
            CallistoKeyboardPreview(
                themeMode = uiState.preferences.themeMode,
                heightPreset = uiState.preferences.heightPreset,
                soundEnabled = uiState.preferences.soundEnabled,
                hapticEnabled = uiState.preferences.hapticEnabled,
                keyboardTheme = uiState.activeTheme,
                preferences = uiState.preferences,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(title = "THEMES & CONTROLS")
            Spacer(modifier = Modifier.height(8.dp))
            NavigationRow(
                icon = Icons.Outlined.Palette,
                title = "Theme Store",
                subtitle = "Active: ${uiState.activeTheme.name} · 10 built-in + custom",
                onClick = onOpenThemeStore,
            )
            NavigationRow(
                icon = Icons.Outlined.Brush,
                title = "Custom Theme Studio",
                subtitle = "Design custom palettes, backgrounds & key shapes",
                onClick = onOpenThemeStudio,
            )
            NavigationRow(
                icon = Icons.Outlined.PersonOutline,
                title = "Personalization Hub",
                subtitle = "Adaptive recommendations, learning controls & privacy-safe insights",
                onClick = onOpenPersonalization,
            )
            NavigationRow(
                icon = Icons.Outlined.Settings,
                title = "Keyboard Settings",
                subtitle = "Appearance, haptics, sound, height & Sinhala preferences",
                onClick = onOpenSettings,
            )
            NavigationRow(
                icon = Icons.Outlined.Tune,
                title = "Activation Guide",
                subtitle = "Review system setup instructions",
                onClick = onOpenOnboarding,
            )
            NavigationRow(
                icon = Icons.Outlined.Lock,
                title = "Privacy & Security",
                subtitle = "Hardening posture, permissions, diagnostics & data wipe",
                onClick = onOpenPrivacySecurity,
            )
            NavigationRow(
                icon = Icons.Outlined.Info,
                title = "About & Privacy",
                subtitle = "Version details and zero-telemetry guarantees",
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    statusText: String,
    active: Boolean,
) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary,
        )
        CallistoStatusPill(label = statusText, active = active)
    }
}

@Composable
private fun NavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary,
        )
    }
}
