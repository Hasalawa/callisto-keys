package com.callisto.keys.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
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
import com.callisto.keys.core.designsystem.CallistoStatusPill
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.ImeSystemActions
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.domain.model.LanguageMode

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshActivationState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            viewModel.refreshActivationState()
        }
    }

    OnboardingContent(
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
        onContinueClick = { viewModel.markOnboardingComplete(onFinished) },
        onLanguageSelected = viewModel::selectDefaultLanguage,
        onThemeSelected = viewModel::selectStarterTheme,
        onDismissError = viewModel::clearError,
    )
}

@Composable
internal fun OnboardingContent(
    uiState: OnboardingUiState,
    onEnableClick: () -> Unit,
    onSelectClick: () -> Unit,
    onContinueClick: () -> Unit,
    onLanguageSelected: (LanguageMode) -> Unit = {},
    onThemeSelected: (String) -> Unit = {},
    onDismissError: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CallistoLogoMark(size = 48.dp)
            Column {
                Text(
                    text = "Welcome to Callisto Keys",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Precision Android keyboard built for speed and privacy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = palette.accent)
            }
        }

        uiState.errorMessage?.let { error ->
            CallistoSurfaceCard(highlighted = true) {
                Text(
                    text = "Action Unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.warning,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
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

        CallistoSurfaceCard(highlighted = !uiState.activationState.isEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepBadge(number = "1", completed = uiState.activationState.isEnabled)
                CallistoStatusPill(
                    label = if (uiState.activationState.isEnabled) "Enabled" else "Required",
                    active = uiState.activationState.isEnabled,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Enable Callisto Keys in Android Settings",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Android requires you to manually toggle Callisto Keys in Languages & input → On-screen keyboard, then return here.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (uiState.activationState.isEnabled) {
                CallistoSecondaryButton(
                    text = "Open Keyboard Settings",
                    onClick = onEnableClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                CallistoPrimaryButton(
                    text = "Enable in Android Settings",
                    onClick = onEnableClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        CallistoSurfaceCard(
            highlighted = uiState.activationState.isEnabled && !uiState.activationState.isSelected,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepBadge(number = "2", completed = uiState.activationState.isSelected)
                CallistoStatusPill(
                    label = if (uiState.activationState.isSelected) "Selected" else "Pending",
                    active = uiState.activationState.isSelected,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Select Callisto Keys as Active Keyboard",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Open the system keyboard picker and choose Callisto Keys so it appears whenever you tap a text field.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (uiState.activationState.isEnabled && !uiState.activationState.isSelected) {
                CallistoPrimaryButton(
                    text = "Select Callisto Keys",
                    onClick = onSelectClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                CallistoSecondaryButton(
                    text = "Open Keyboard Picker",
                    onClick = onSelectClick,
                    enabled = uiState.activationState.isEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        CallistoSurfaceCard {
            Text(
                text = "Quick Setup (Optional)",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "English & Sinhala typing, custom themes, clipboard snippets, emoji/GIF/stickers, voice & swipe typing.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Default Language",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val languages = listOf(
                    LanguageMode.ENGLISH to "English",
                    LanguageMode.SINHALA_PHONETIC to "Sinhala Phonetic",
                    LanguageMode.SINHALA_DIRECT to "Sinhala Direct",
                )
                languages.forEach { (mode, label) ->
                    FilterChip(
                        selected = uiState.selectedLanguageMode == mode,
                        onClick = { onLanguageSelected(mode) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                            selectedLabelColor = palette.accent,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Starter Theme",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val themes = listOf(
                    "callisto_midnight" to "Midnight",
                    "arctic_blue" to "Arctic Blue",
                    "minimal_light" to "Minimal Light",
                    "aurora" to "Aurora",
                )
                themes.forEach { (id, label) ->
                    FilterChip(
                        selected = uiState.selectedThemeId == id,
                        onClick = { onThemeSelected(id) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                            selectedLabelColor = palette.accent,
                        ),
                    )
                }
            }
        }

        CallistoSurfaceCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = palette.accent,
                )
                Text(
                    text = "Privacy by Architecture",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Core typing, Sinhala/English dictionaries, themes, clipboard, emoji, and stickers run offline on-device. Keystrokes are never logged or sent to analytics. Microphone access is requested only when you tap voice typing, INTERNET is used only for optional GIF search or opt-in remote AI, and password/payment fields automatically disable prediction, learning, and capture.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (uiState.activationState.isFullyReady) {
            CallistoPrimaryButton(
                text = "Open Dashboard",
                onClick = onContinueClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CallistoSecondaryButton(
                text = "Continue to Dashboard",
                onClick = onContinueClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StepBadge(number: String, completed: Boolean) {
    val palette = LocalCallistoPalette.current
    if (completed) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = "Step $number complete",
            tint = palette.success,
            modifier = Modifier.size(28.dp),
        )
    } else {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(palette.accent.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
