package com.callisto.keys.feature.settings.swipe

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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoSegmentedControl
import com.callisto.keys.core.designsystem.component.CallistoSlider
import com.callisto.keys.core.designsystem.component.CallistoSwitch
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel

@Composable
fun SwipeSettingsScreen(
    onBack: () -> Unit,
    viewModel: SwipeSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SwipeSettingsContent(
        uiState = uiState,
        onBack = onBack,
        onSwipeTypingToggled = viewModel::onSwipeTypingToggled,
        onSwipeTrailToggled = viewModel::onSwipeTrailToggled,
        onAutoInsertToggled = viewModel::onAutoInsertToggled,
        onSensitivitySelected = viewModel::onSensitivitySelected,
        onMinDistanceChanged = viewModel::onMinDistanceChanged,
        onSmoothingLevelSelected = viewModel::onSmoothingLevelSelected,
        onCandidateCountChanged = viewModel::onCandidateCountChanged,
        onEnglishSwipeToggled = viewModel::onEnglishSwipeToggled,
        onSinhalaExperimentalToggled = viewModel::onSinhalaExperimentalToggled,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
fun SwipeSettingsContent(
    uiState: SwipeSettingsUiState,
    onBack: () -> Unit,
    onSwipeTypingToggled: (Boolean) -> Unit,
    onSwipeTrailToggled: (Boolean) -> Unit,
    onAutoInsertToggled: (Boolean) -> Unit,
    onSensitivitySelected: (SwipeSensitivity) -> Unit,
    onMinDistanceChanged: (Int) -> Unit,
    onSmoothingLevelSelected: (SwipeSmoothingLevel) -> Unit,
    onCandidateCountChanged: (Int) -> Unit,
    onEnglishSwipeToggled: (Boolean) -> Unit,
    onSinhalaExperimentalToggled: (Boolean) -> Unit,
    onDismissError: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val prefs = uiState.preferences

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                )
            }
            Text(
                text = "Swipe Typing",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
            )
        }

        if (uiState.errorMessage != null) {
            CallistoSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissError) {
                        Text("Dismiss", color = palette.accent)
                    }
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "GESTURE TYPING",
                subtitle = "Slide across letters without lifting your finger; tap typing always stays active",
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Enable swipe typing",
                subtitle = "Decode continuous finger slides into words on alphabet layouts",
                checked = prefs.swipeTypingEnabled,
                onCheckedChange = onSwipeTypingToggled,
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Show gesture trail",
                subtitle = "Render a lightweight accent trail and key highlight while swiping",
                checked = prefs.swipeTrailEnabled,
                onCheckedChange = onSwipeTrailToggled,
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Automatic word insertion",
                subtitle = "Insert the top confident word automatically; turn off to pick from suggestions first",
                checked = prefs.swipeAutoInsertEnabled,
                onCheckedChange = onAutoInsertToggled,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "FEEL & CANDIDATES",
                subtitle = "Tune swipe activation distance, path smoothing, and alternative suggestions",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Gesture sensitivity",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            CallistoSegmentedControl(
                options = SwipeSensitivity.entries,
                selected = prefs.swipeSensitivity,
                labelProvider = { it.displayName },
                onSelect = onSensitivitySelected,
            )
            Spacer(modifier = Modifier.height(12.dp))
            CallistoSlider(
                title = "Minimum swipe distance",
                valueLabel = "${prefs.swipeMinDistanceDp}dp",
                value = prefs.swipeMinDistanceDp.toFloat(),
                valueRange = 20f..64f,
                onValueChange = { onMinDistanceChanged(it.toInt()) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Path smoothing",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            CallistoSegmentedControl(
                options = SwipeSmoothingLevel.entries,
                selected = prefs.swipeSmoothingLevel,
                labelProvider = { it.displayName },
                onSelect = onSmoothingLevelSelected,
            )
            Spacer(modifier = Modifier.height(12.dp))
            CallistoSlider(
                title = "Candidate count",
                valueLabel = "${prefs.swipeCandidateCount}",
                value = prefs.swipeCandidateCount.toFloat(),
                valueRange = 1f..5f,
                steps = 3,
                onValueChange = { onCandidateCountChanged(it.toInt()) },
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "SWIPE LANGUAGES",
                subtitle = "All swipe recognition runs offline using local Callisto Keys dictionaries",
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "English swipe typing",
                subtitle = "Offline curated English vocabulary, contractions, and personal dictionary words",
                checked = prefs.swipeEnglishEnabled,
                onCheckedChange = onEnglishSwipeToggled,
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Sinhala swipe typing (Experimental)",
                subtitle = "Enables Sinhala Phonetic & Sinhala Direct swipe using the local seed vocabulary. Accuracy is limited compared to English; normal Sinhala typing always works.",
                checked = prefs.swipeSinhalaExperimentalEnabled,
                onCheckedChange = onSinhalaExperimentalToggled,
            )
        }

        CallistoSurfaceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "On-device privacy",
                    tint = palette.accent,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Private & On-Device",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Swipe gestures are decoded entirely on your device. Callisto Keys never uploads gesture paths, never logs typed words, and disables swipe decoding automatically in password and sensitive fields.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}
