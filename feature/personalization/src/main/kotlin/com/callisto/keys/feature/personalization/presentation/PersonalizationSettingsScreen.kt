package com.callisto.keys.feature.personalization.presentation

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
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestartAlt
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
import com.callisto.keys.core.designsystem.component.CallistoDialog
import com.callisto.keys.core.designsystem.component.CallistoSettingsItem
import com.callisto.keys.core.designsystem.component.CallistoSwitch
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.model.ResettablePreference

@Composable
fun PersonalizationSettingsScreen(
    onBack: () -> Unit,
    onOpenPersonalDictionary: () -> Unit,
    viewModel: PersonalizationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PersonalizationSettingsContent(
        state = state,
        onBack = onBack,
        onOpenPersonalDictionary = onOpenPersonalDictionary,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun PersonalizationSettingsContent(
    state: PersonalizationState,
    onBack: () -> Unit,
    onOpenPersonalDictionary: () -> Unit,
    onEvent: (PersonalizationEvent) -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val prefs = state.preferences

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
                text = "Personalization Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
            )
        }

        (state.errorMessage ?: state.statusMessage)?.let { msg ->
            val isError = state.errorMessage != null
            CallistoSurfaceCard(highlighted = !isError) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) palette.warning else palette.accent,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onEvent(PersonalizationEvent.ClearMessages) }) {
                        Text("Dismiss", color = palette.accent)
                    }
                }
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "LEARNING & RANKING",
                subtitle = "Disable personalization completely to stop all local signal collection",
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Enable personalization",
                subtitle = "Master switch controlling all local preference learning",
                checked = prefs.personalizationEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.TogglePersonalization(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Personalized suggestions",
                subtitle = "Use accepted feedback to nudge relevant English and Sinhala candidates higher",
                checked = prefs.personalizedSuggestionsEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.TogglePersonalizedSuggestions(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Learn accepted suggestions",
                subtitle = "Increment local counters when you pick a suggestion or swipe word",
                checked = prefs.learnAcceptedSuggestions,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleLearnAccepted(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Learn from corrections",
                subtitle = "Lower weight for dismissed suggestions and reverted autocorrections",
                checked = prefs.learnFromCorrections,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleLearnCorrections(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Language preference assistance",
                subtitle = "Track session language frequency to recommend your preferred default",
                checked = prefs.languagePreferenceAssistanceEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleLanguageAssistance(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Adaptive recommendations",
                subtitle = "Offer optional, user-approved keyboard adjustments with one-tap Undo",
                checked = prefs.adaptiveRecommendationsEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleAdaptiveRecommendations(it)) },
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Personalized emoji ordering",
                subtitle = "Rank frequently used emojis and reopen your preferred emoji category",
                checked = prefs.personalizedEmojiOrderingEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.TogglePersonalizedEmojiOrdering(it)) },
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "CUSTOM VOCABULARY",
                subtitle = "Manage explicitly saved English and Sinhala words",
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSettingsItem(
                title = "Personal Dictionary",
                subtitle = "${state.profile.personalDictionaryCount} saved entries · Edit, export, import, or delete",
                leadingIcon = Icons.Outlined.Book,
                onClick = onOpenPersonalDictionary,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "RESET INDIVIDUAL PREFERENCES",
                subtitle = "Restore specific settings to Callisto defaults without resetting everything",
            )
            Spacer(modifier = Modifier.height(6.dp))
            listOf(
                ResettablePreference.DEFAULT_LANGUAGE,
                ResettablePreference.KEYBOARD_HEIGHT,
                ResettablePreference.AUTOCORRECTION,
                ResettablePreference.SWIPE_TYPING,
                ResettablePreference.HAPTIC,
                ResettablePreference.SOUND,
            ).forEach { pref ->
                CallistoSettingsItem(
                    title = "Reset ${pref.displayName}",
                    subtitle = "Restores default value immediately",
                    leadingIcon = Icons.Outlined.RestartAlt,
                    onClick = { onEvent(PersonalizationEvent.ResetIndividualPreference(pref)) },
                )
            }
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "CLEAR LEARNING DATA",
                subtitle = "All deletions are local and immediate",
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSettingsItem(
                title = "Clear all learning data",
                subtitle = "Removes learned ranking, stats & recommendation history (keeps personal dictionary)",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = { onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.ALL_PERSONALIZATION)) },
            )
        }
    }

    state.pendingResetScope?.let {
        CallistoDialog(
            title = "Clear all learning data?",
            message = "This resets learned suggestion weights, typing statistics, and adaptive recommendation history. Your personal dictionary and themes are preserved.",
            confirmText = "Clear",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = { onEvent(PersonalizationEvent.ConfirmResetScope) },
            onDismiss = { onEvent(PersonalizationEvent.DismissResetDialog) },
        )
    }
}
