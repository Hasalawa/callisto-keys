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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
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
import com.callisto.keys.core.designsystem.component.CallistoDialog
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
        onStartEdit = viewModel::onStartEdit,
        onEditWordChanged = viewModel::onEditWordChanged,
        onEditLanguageChanged = viewModel::onEditLanguageChanged,
        onSaveEdit = viewModel::onSaveEdit,
        onCancelEdit = viewModel::onCancelEdit,
        onImportExportTextChanged = viewModel::onImportExportTextChanged,
        onExport = { viewModel.exportToPortableText() },
        onImport = { viewModel.onImportFromText() },
        onRequestClearAll = viewModel::onRequestClearAll,
        onDismissClearAll = viewModel::onDismissClearAll,
        onConfirmClearAll = viewModel::onClearAllConfirmed,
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
    onStartEdit: (PersonalDictionaryEntry) -> Unit = {},
    onEditWordChanged: (String) -> Unit = {},
    onEditLanguageChanged: (String) -> Unit = {},
    onSaveEdit: () -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onImportExportTextChanged: (String) -> Unit = {},
    onExport: () -> Unit = {},
    onImport: () -> Unit = {},
    onRequestClearAll: () -> Unit = {},
    onDismissClearAll: () -> Unit = {},
    onConfirmClearAll: () -> Unit = {},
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
                                onEdit = { onStartEdit(entry) },
                                onRemove = { onRemoveWord(entry.id) },
                            )
                        }
                    }
                }
                if (uiState.entries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onRequestClearAll) {
                            Text("Clear All Entries", color = palette.warning)
                        }
                    }
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "EXPORT / IMPORT (LOCAL)",
                    subtitle = "Explicitly export or import entries as TSV (language<TAB>word)",
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.importExportText,
                    onValueChange = onImportExportTextChanged,
                    label = { Text("Portable vocabulary text") },
                    minLines = 2,
                    maxLines = 5,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                        Text("Export Current", color = palette.accent)
                    }
                    CallistoButton(
                        text = "Import",
                        onClick = onImport,
                        modifier = Modifier.weight(1f),
                    )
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

    if (uiState.editingEntryId != null) {
        AlertDialog(
            onDismissRequest = onCancelEdit,
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Edit Dictionary Entry", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Update the spelling or language tag for this local word.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = uiState.editWordInput,
                        onValueChange = onEditWordChanged,
                        label = { Text("Word") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CallistoSegmentedControl(
                        options = listOf("en", "si"),
                        selected = uiState.editLanguage,
                        labelProvider = { if (it == "si") "සිංහල" else "English" },
                        onSelect = onEditLanguageChanged,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onSaveEdit) {
                    Text("Save", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelEdit) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }

    if (uiState.showClearConfirmation) {
        CallistoDialog(
            title = "Clear Personal Dictionary?",
            message = "This permanently removes all ${uiState.entries.size} saved custom words from this device.",
            confirmText = "Clear All",
            dismissText = "Cancel",
            onConfirm = onConfirmClearAll,
            onDismiss = onDismissClearAll,
        )
    }
}

@Composable
private fun PersonalDictionaryEntryRow(
    entry: PersonalDictionaryEntry,
    onEdit: () -> Unit,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit ${entry.word}",
                        tint = palette.accent,
                    )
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
}
