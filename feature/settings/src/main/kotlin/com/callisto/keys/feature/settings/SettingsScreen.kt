package com.callisto.keys.feature.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        uiState = uiState,
        onBack = onBack,
        onSoundToggled = viewModel::onSoundToggled,
        onHapticToggled = viewModel::onHapticToggled,
        onHeightSelected = viewModel::onHeightSelected,
        onDefaultLayoutSelected = viewModel::onDefaultLayoutSelected,
        onThemeSelected = viewModel::onThemeSelected,
        onDismissError = viewModel::clearError,
    )
}

@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onSoundToggled: (Boolean) -> Unit,
    onHapticToggled: (Boolean) -> Unit,
    onHeightSelected: (KeyboardHeightPreset) -> Unit,
    onDefaultLayoutSelected: (DefaultKeyboardLayout) -> Unit,
    onThemeSelected: (KeyboardThemeMode) -> Unit,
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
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
            Text(
                text = "Keyboard Settings",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )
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

        CallistoSurfaceCard {
            CallistoSectionHeader(title = "FEEDBACK")
            Spacer(modifier = Modifier.height(10.dp))
            TogglePreferenceRow(
                title = "Sound on keypress",
                subtitle = "Play subtle system key click sounds",
                checked = uiState.preferences.soundEnabled,
                onCheckedChange = onSoundToggled,
            )
            Spacer(modifier = Modifier.height(10.dp))
            TogglePreferenceRow(
                title = "Haptic feedback",
                subtitle = "Tactile vibration pulse when keys are tapped",
                checked = uiState.preferences.hapticEnabled,
                onCheckedChange = onHapticToggled,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "KEYBOARD HEIGHT",
                subtitle = "Adjust portrait keyboard height for comfort",
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KeyboardHeightPreset.entries.forEach { preset ->
                    val selected = uiState.preferences.heightPreset == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onHeightSelected(preset) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.surfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) palette.accent else palette.borderSubtle,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textPrimary,
                            )
                            Text(
                                text = "${preset.keyboardBodyHeightDp}dp",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "DEFAULT LAYOUT",
                subtitle = "Active Phase 1 base character layout",
            )
            Spacer(modifier = Modifier.height(8.dp))
            DefaultKeyboardLayout.entries.forEach { layout ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDefaultLayoutSelected(layout) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = uiState.preferences.defaultLayout == layout,
                        onClick = { onDefaultLayoutSelected(layout) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = palette.accent,
                            unselectedColor = palette.textSecondary,
                        ),
                    )
                    Text(
                        text = layout.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                    )
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "THEME FOUNDATION",
                subtitle = "Applied to both the companion app and system IME",
            )
            Spacer(modifier = Modifier.height(8.dp))
            KeyboardThemeMode.entries.forEach { mode ->
                val selected = uiState.preferences.themeMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onThemeSelected(mode) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onThemeSelected(mode) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = palette.accent,
                            unselectedColor = palette.textSecondary,
                        ),
                    )
                    Column {
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = mode.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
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
                    text = "Local-Only Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "All preferences are saved locally in Jetpack DataStore. Callisto Keys collects zero keystroke analytics, never accesses the network, and never stores typed text.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun TogglePreferenceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.textPrimary,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceElevated,
            ),
        )
    }
}
