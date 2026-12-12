package com.callisto.keys.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.ai.model.PersonalDictionaryEntry
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoSegmentedControl

@Composable
fun PersonalDictionaryScreen(
    onBack: () -> Unit,
    viewModel: PersonalDictionaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PersonalDictionaryContent(
        uiState = uiState,
        onBack = onBack,
        onNewWordChanged = viewModel::onNewWordChanged,
        onLanguageSelected = viewModel::onLanguageSelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onAddWord = viewModel::onAddWord,
        onRemoveWord = viewModel::onRemoveWord,
        onDismissMessage = viewModel::clearMessages,
    )
}

@Composable
fun PersonalDictionaryContent(
    uiState: PersonalDictionaryUiState,
    onBack: () -> Unit,
    onNewWordChanged: (String) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAddWord: () -> Unit,
    onRemoveWord: (Long) -> Unit,
    onDismissMessage: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.textSecondary,
        cursorColor = palette.accent,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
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
                text = "Personal Dictionary",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            (uiState.errorMessage ?: uiState.statusMessage)?.let { msg ->
                val isError = uiState.errorMessage != null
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
                        TextButton(onClick = onDismissMessage) {
                            Text("Dismiss", color = palette.accent)
                        }
                    }
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "ADD CUSTOM VOCABULARY",
                    subtitle = "Save names, technical terms, or Sinhala words to protect them from autocorrection",
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.newWordInput,
                    onValueChange = onNewWordChanged,
                    label = { Text("Custom word or name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSegmentedControl(
                    options = listOf("en", "si"),
                    selected = uiState.selectedLanguage,
                    labelProvider = { if (it == "si") "සිංහල" else "English" },
                    onSelect = onLanguageSelected,
                )
                Spacer(modifier = Modifier.height(12.dp))
                CallistoButton(
                    text = "Add Word",
                    onClick = onAddWord,
                )
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "SAVED ENTRIES (${uiState.entries.size})",
                    subtitle = "All personal dictionary words remain private on this device",
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    label = { Text("Search personal dictionary") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (uiState.filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (uiState.searchQuery.isBlank()) {
                                "No custom words saved yet."
                            } else {
                                "No saved words match \"${uiState.searchQuery}\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.filteredEntries.forEach { entry ->
                            PersonalDictionaryEntryRow(
                                entry = entry,
                                onRemove = { onRemoveWord(entry.id) },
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
                        text = "Personal dictionary words are stored locally in on-device storage, never uploaded, and automatically skipped in password fields.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalDictionaryEntryRow(
    entry: PersonalDictionaryEntry,
    onRemove: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.word,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = if (entry.language == "si") "සිං" else "EN",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "Used ${entry.usageCount}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${entry.word}",
                    tint = palette.warning,
                )
            }
        }
    }
}
