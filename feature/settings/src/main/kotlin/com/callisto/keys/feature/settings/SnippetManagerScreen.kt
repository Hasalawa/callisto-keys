package com.callisto.keys.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoSwitch

@Composable
fun SnippetManagerScreen(
    onBack: () -> Unit,
    viewModel: SnippetManagerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SnippetManagerContent(
        uiState = uiState,
        onBack = onBack,
        onTitleChanged = viewModel::onTitleChanged,
        onContentChanged = viewModel::onContentChanged,
        onCategoryInputSelected = viewModel::onCategoryInputSelected,
        onFavoriteInputToggled = viewModel::onFavoriteInputToggled,
        onSaveSnippet = viewModel::onSaveSnippet,
        onCancelEdit = viewModel::onCancelEdit,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onFilterCategorySelected = viewModel::onFilterCategorySelected,
        onStartEdit = viewModel::onStartEdit,
        onToggleFavorite = viewModel::onToggleFavorite,
        onCopySnippet = viewModel::onCopySnippet,
        onDeleteSnippet = viewModel::onDeleteSnippet,
        onDismissMessage = viewModel::clearMessages,
    )
}

@Composable
fun SnippetManagerContent(
    uiState: SnippetManagerUiState,
    onBack: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onContentChanged: (String) -> Unit,
    onCategoryInputSelected: (SnippetCategory) -> Unit,
    onFavoriteInputToggled: (Boolean) -> Unit,
    onSaveSnippet: () -> Unit,
    onCancelEdit: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onFilterCategorySelected: (SnippetCategory?) -> Unit,
    onStartEdit: (TextSnippet) -> Unit,
    onToggleFavorite: (TextSnippet) -> Unit,
    onCopySnippet: (TextSnippet) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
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
        // Pinned top header outside scroll so Back stays reachable at all times.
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
                text = "Text Snippets",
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
                    title = if (uiState.editingSnippetId != null) "EDIT SNIPPET" else "CREATE TEXT SNIPPET",
                    subtitle = "Store reusable greetings, addresses, signatures, and multiline Sinhala or English templates locally",
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.titleInput,
                    onValueChange = onTitleChanged,
                    label = { Text("Snippet title") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.contentInput,
                    onValueChange = onContentChanged,
                    label = { Text("Snippet text (supports Sinhala & multiple lines)") },
                    minLines = 3,
                    maxLines = 6,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SnippetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = uiState.categoryInput == cat,
                            onClick = { onCategoryInputSelected(cat) },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.background,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                CallistoSwitch(
                    title = "Pin as favorite snippet",
                    subtitle = "Prioritize this snippet at the top of the keyboard Snippets tab",
                    checked = uiState.favoriteInput,
                    onCheckedChange = onFavoriteInputToggled,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CallistoButton(
                        text = if (uiState.editingSnippetId != null) "Update Snippet" else "Save Snippet",
                        onClick = onSaveSnippet,
                        modifier = Modifier.weight(1f),
                    )
                    if (uiState.editingSnippetId != null) {
                        CallistoButton(
                            text = "Cancel",
                            onClick = onCancelEdit,
                            primary = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "SAVED SNIPPETS (${uiState.snippets.size})",
                    subtitle = "Tap Edit to update, ★ to favorite, or insert anytime from the keyboard Clipboard → Snippets tab",
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    label = { Text("Search snippets (English or සිංහල)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = uiState.selectedFilterCategory == null,
                        onClick = { onFilterCategorySelected(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.background,
                        ),
                    )
                    SnippetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedFilterCategory == cat,
                            onClick = { onFilterCategorySelected(cat) },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.background,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.snippets.isEmpty()) {
                    Text(
                        text = if (uiState.searchQuery.isBlank()) {
                            "No snippets saved yet. Add a Sinhala or English template above."
                        } else {
                            "No matching snippets found for \"${uiState.searchQuery}\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.snippets.forEach { snippet ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (snippet.isFavorite) palette.accent else palette.borderSubtle,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = snippet.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = "${snippet.category.displayName} · Used ${snippet.usageCount}×",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.accent,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = snippet.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textSecondary,
                                            maxLines = 4,
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onToggleFavorite(snippet) }) {
                                            Icon(
                                                imageVector = if (snippet.isFavorite) {
                                                    Icons.Outlined.Star
                                                } else {
                                                    Icons.Outlined.StarOutline
                                                },
                                                contentDescription = "Favorite ${snippet.title}",
                                                tint = if (snippet.isFavorite) palette.accent else palette.textSecondary,
                                            )
                                        }
                                        IconButton(onClick = { onCopySnippet(snippet) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy ${snippet.title}",
                                                tint = palette.textSecondary,
                                            )
                                        }
                                        IconButton(onClick = { onStartEdit(snippet) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Edit ${snippet.title}",
                                                tint = palette.textSecondary,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete ${snippet.title}",
                                                tint = palette.warning,
                                            )
                                        }
                                    }
                                }
                            }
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
                        text = "Private Local Storage",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Snippets are stored strictly on-device separately from automatic clipboard history and are never uploaded, backed up to cloud, or sent to AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
    }
}
