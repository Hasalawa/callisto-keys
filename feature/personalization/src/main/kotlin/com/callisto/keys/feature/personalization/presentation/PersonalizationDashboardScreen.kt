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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Tune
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
import com.callisto.keys.domain.model.LanguageMode

@Composable
fun PersonalizationDashboardScreen(
    onBack: () -> Unit,
    onOpenPersonalizationSettings: () -> Unit,
    onOpenPersonalDictionary: () -> Unit,
    onOpenThemes: () -> Unit,
    viewModel: PersonalizationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PersonalizationDashboardContent(
        state = state,
        onBack = onBack,
        onOpenPersonalizationSettings = onOpenPersonalizationSettings,
        onOpenPersonalDictionary = onOpenPersonalDictionary,
        onOpenThemes = onOpenThemes,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun PersonalizationDashboardContent(
    state: PersonalizationState,
    onBack: () -> Unit,
    onOpenPersonalizationSettings: () -> Unit,
    onOpenPersonalDictionary: () -> Unit,
    onOpenThemes: () -> Unit,
    onEvent: (PersonalizationEvent) -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val profile = state.profile
    val prefs = state.preferences
    val stats = profile.stats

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
                text = "Personalization Hub",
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

        // Adaptive Recommendations (strictly user-approved & reversible)
        if (profile.recommendations.isNotEmpty()) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "ADAPTIVE RECOMMENDATIONS",
                    subtitle = "Changes only apply after you approve them, and can be undone anytime",
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    profile.recommendations.forEach { rec ->
                        AdaptiveRecommendationCard(
                            recommendation = rec,
                            onApprove = { onEvent(PersonalizationEvent.ApproveRecommendation(rec)) },
                            onDismiss = { onEvent(PersonalizationEvent.DismissRecommendation(rec)) },
                            onRevert = { onEvent(PersonalizationEvent.RevertRecommendation(rec)) },
                        )
                    }
                }
            }
        }

        // A. My Keyboard
        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "MY KEYBOARD",
                subtitle = "Your current explicit preferences",
            )
            Spacer(modifier = Modifier.height(8.dp))
            SummaryRow("Preferred language", profile.userPreference.preferredLanguage.displayName)
            SummaryRow("Active theme", state.activeThemeName)
            SummaryRow(
                "Keyboard height",
                "${profile.userPreference.heightPreset.displayName} (${profile.userPreference.effectiveHeightDp}dp)",
            )
            SummaryRow("Key size & spacing", "${profile.userPreference.keySizePreset.displayName} · ${profile.userPreference.keySpacingPreset.displayName}")
            SummaryRow("Haptics & sound", "${if (prefs.hapticEnabled) "Haptics on" else "Haptics off"} · ${if (prefs.soundEnabled) "Sound on" else "Sound off"}")
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSettingsItem(
                title = "Customize Themes",
                subtitle = "Switch built-in or custom Callisto themes",
                leadingIcon = Icons.Outlined.Tune,
                onClick = onOpenThemes,
            )
        }

        // B. Typing Preferences
        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "TYPING PREFERENCES",
                subtitle = "Controls active across English, Sinhala, and mixed typing",
            )
            Spacer(modifier = Modifier.height(8.dp))
            SummaryRow("Suggestion bar", if (prefs.suggestionsEnabled) "Enabled" else "Disabled")
            SummaryRow("Personalized ranking", if (prefs.personalizationEnabled && prefs.personalizedSuggestionsEnabled) "Active" else "Off")
            SummaryRow("Autocorrection", prefs.autocorrectionLevel.displayName)
            SummaryRow("Swipe typing", if (prefs.swipeTypingEnabled) "Enabled" else "Disabled")
        }

        // C. Learning Preferences
        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "LEARNING PREFERENCES",
                subtitle = "Choose what stays personalized on this device",
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoSwitch(
                title = "Enable personalization",
                subtitle = "Master switch for all local preference learning",
                checked = prefs.personalizationEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.TogglePersonalization(it)) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoSwitch(
                title = "Personalized suggestions",
                subtitle = "Boost frequently accepted English & Sinhala candidates",
                checked = prefs.personalizedSuggestionsEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.TogglePersonalizedSuggestions(it)) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoSwitch(
                title = "Learn accepted suggestions",
                subtitle = "Track aggregate counts when you tap suggestions or swipe words",
                checked = prefs.learnAcceptedSuggestions,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleLearnAccepted(it)) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoSwitch(
                title = "Adaptive recommendations",
                subtitle = "Surface optional suggestions without changing settings silently",
                checked = prefs.adaptiveRecommendationsEnabled,
                onCheckedChange = { onEvent(PersonalizationEvent.ToggleAdaptiveRecommendations(it)) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            CallistoSettingsItem(
                title = "All Personalization Settings",
                subtitle = "Configure correction learning, language assistance, emoji ordering & resets",
                leadingIcon = Icons.Outlined.Tune,
                onClick = onOpenPersonalizationSettings,
            )
            CallistoSettingsItem(
                title = "Personal Dictionary",
                subtitle = "${profile.personalDictionaryCount} saved custom words",
                leadingIcon = Icons.Outlined.Book,
                onClick = onOpenPersonalDictionary,
            )
        }

        // D. Personalization Insights (privacy-safe aggregates only)
        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "PRIVACY-SAFE INSIGHTS",
                subtitle = "Aggregate local counters only — zero messages or keystroke logs",
            )
            Spacer(modifier = Modifier.height(8.dp))
            val topLangLabel = stats.mostUsedLanguage?.let { LanguageMode.fromName(it).displayName } ?: "Not recorded yet"
            SummaryRow("Most-used language", topLangLabel)
            SummaryRow("Most-used layout", stats.mostUsedLayout ?: "ALPHABET")
            SummaryRow("Favorite emojis", "${profile.mediaSummary.favoriteEmojiCount}")
            SummaryRow("Recent emojis", "${profile.mediaSummary.recentEmojiCount}")
            SummaryRow("Favorite stickers", "${profile.mediaSummary.favoriteStickerCount}")
            SummaryRow("Personal dictionary words", "${profile.personalDictionaryCount}")
            SummaryRow("Tracked suggestion tokens", "${profile.trackedFeedbackEntryCount}")
            SummaryRow("Accepted suggestions", "${stats.totalAcceptedSuggestions}")
            SummaryRow("Swipe words selected", "${stats.totalSwipeSelections}")
        }

        // E. Reset Controls
        CallistoSurfaceCard {
            CallistoSectionHeader(
                title = "RESET CONTROLS",
                subtitle = "Clear specific personalization data without affecting unrelated settings",
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallistoSettingsItem(
                title = "Reset learned suggestion ranking",
                subtitle = "Clears accepted/rejected token counters only",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = { onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.RANKING_ONLY)) },
            )
            CallistoSettingsItem(
                title = "Reset typing statistics",
                subtitle = "Clears language, layout, symbol & emoji category counters",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = { onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.TYPING_STATS_ONLY)) },
            )
            CallistoSettingsItem(
                title = "Reset adaptive recommendations",
                subtitle = "Clears dismissed and approved recommendation history",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = { onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.RECOMMENDATIONS_ONLY)) },
            )
            CallistoSettingsItem(
                title = "Clear personal dictionary",
                subtitle = "Permanently deletes your ${profile.personalDictionaryCount} custom words",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = {
                    onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.PERSONAL_DICTIONARY_ONLY))
                },
            )
            CallistoSettingsItem(
                title = "Reset all personalization data",
                subtitle = "Clears ranking, stats, recommendations & restores learning defaults (keeps personal dictionary)",
                leadingIcon = Icons.Outlined.DeleteOutline,
                onClick = { onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.ALL_PERSONALIZATION)) },
            )
        }

        CallistoSurfaceCard {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Local-first privacy",
                    tint = palette.accent,
                )
                Text(
                    text = "Callisto Keys never uploads typing behavior, never logs keystrokes, and never learns inside password, PIN, or incognito fields.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
    }

    state.pendingResetScope?.let { scope ->
        val (title, message) = when (scope) {
            PersonalizationResetScope.RANKING_ONLY ->
                "Reset suggestion ranking?" to "This clears learned candidate weights. Your personal dictionary and settings stay intact."
            PersonalizationResetScope.TYPING_STATS_ONLY ->
                "Reset typing statistics?" to "This clears local language, layout, and symbol counters."
            PersonalizationResetScope.RECOMMENDATIONS_ONLY ->
                "Reset recommendations?" to "Previously dismissed or approved recommendations may reappear once enough local data exists."
            PersonalizationResetScope.PERSONAL_DICTIONARY_ONLY ->
                "Clear personal dictionary?" to "This permanently deletes all ${profile.personalDictionaryCount} saved custom words."
            PersonalizationResetScope.ALL_PERSONALIZATION ->
                "Reset all personalization?" to "This clears ranking weights, statistics, and recommendation history and restores default learning toggles. Your personal dictionary and themes remain unchanged."
        }
        CallistoDialog(
            title = title,
            message = message,
            confirmText = "Reset",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = { onEvent(PersonalizationEvent.ConfirmResetScope) },
            onDismiss = { onEvent(PersonalizationEvent.DismissResetDialog) },
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    }
}
