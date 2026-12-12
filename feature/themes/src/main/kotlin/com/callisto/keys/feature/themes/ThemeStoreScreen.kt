package com.callisto.keys.feature.themes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoBottomSheet
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoDialog
import com.callisto.keys.core.designsystem.component.CallistoSegmentedControl
import com.callisto.keys.core.designsystem.preview.CallistoThemePreview
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.theme.model.KeyboardTheme

@Composable
fun ThemeStoreScreen(
    onBack: () -> Unit,
    onCreateCustomTheme: () -> Unit,
    onEditCustomTheme: (themeId: String) -> Unit,
    onCustomizeFromTheme: (sourceThemeId: String) -> Unit,
    viewModel: ThemeStoreViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ThemeStoreContent(
        uiState = uiState,
        onBack = onBack,
        onSearchChanged = viewModel::onSearchQueryChanged,
        onCategorySelected = viewModel::onCategorySelected,
        onOpenPreview = viewModel::onOpenPreview,
        onDismissPreview = viewModel::onDismissPreview,
        onApplyTheme = viewModel::onApplyTheme,
        onDuplicateTheme = viewModel::onDuplicateTheme,
        onDeleteCustomTheme = viewModel::onDeleteCustomTheme,
        onRestoreDefault = viewModel::onRestoreBuiltInDefault,
        onCreateCustomTheme = onCreateCustomTheme,
        onEditCustomTheme = onEditCustomTheme,
        onCustomizeFromTheme = onCustomizeFromTheme,
        onClearMessages = viewModel::clearMessages,
    )
}

@Composable
internal fun ThemeStoreContent(
    uiState: ThemeStoreUiState,
    onBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (ThemeFilterCategory) -> Unit,
    onOpenPreview: (KeyboardTheme) -> Unit,
    onDismissPreview: () -> Unit,
    onApplyTheme: (String) -> Unit,
    onDuplicateTheme: (KeyboardTheme) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onRestoreDefault: () -> Unit,
    onCreateCustomTheme: () -> Unit,
    onEditCustomTheme: (String) -> Unit,
    onCustomizeFromTheme: (String) -> Unit,
    onClearMessages: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()
    var pendingDeleteTheme by remember { mutableStateOf<KeyboardTheme?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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
                Column {
                    Text(
                        text = "Theme Store",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "${uiState.allThemes.size} themes · Instant live apply",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            Row {
                IconButton(onClick = onRestoreDefault) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = "Restore default theme",
                        tint = palette.textSecondary,
                    )
                }
                IconButton(onClick = onCreateCustomTheme) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Create Custom Theme",
                        tint = palette.accent,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        AnimatedVisibility(visible = uiState.statusMessage != null || uiState.errorMessage != null) {
            val msg = uiState.errorMessage ?: uiState.statusMessage.orEmpty()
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
                        color = if (isError) palette.error else palette.accent,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearMessages) {
                        Text("OK", color = palette.accent)
                    }
                }
            }
        }

        CallistoButton(
            text = "Open Custom Theme Studio",
            onClick = onCreateCustomTheme,
            primary = true,
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text("Search themes...", color = palette.textSecondary) },
            leadingIcon = {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.textSecondary)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.borderSubtle,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                cursorColor = palette.accent,
            ),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(ThemeFilterCategory.entries) { category ->
                val selected = uiState.selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = Color.White,
                        containerColor = palette.surface,
                        labelColor = palette.textSecondary,
                    ),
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

        val customThemes = uiState.filteredCustomThemes
        if (customThemes.isNotEmpty()) {
            CallistoSectionHeader(
                title = "CUSTOM THEMES",
                subtitle = "Your Studio creations (${customThemes.size})",
            )
            ThemeGridSection(
                themes = customThemes,
                activeThemeId = uiState.activeThemeId,
                uiState = uiState,
                onThemeClick = onOpenPreview,
                onQuickApply = onApplyTheme,
            )
        }

        val builtInThemes = uiState.filteredBuiltInThemes
        if (builtInThemes.isNotEmpty()) {
            CallistoSectionHeader(
                title = "BUILT-IN COLLECTION",
                subtitle = "Verified contrast across English & Sinhala layouts",
            )
            ThemeGridSection(
                themes = builtInThemes,
                activeThemeId = uiState.activeThemeId,
                uiState = uiState,
                onThemeClick = onOpenPreview,
                onQuickApply = onApplyTheme,
            )
        }

        if (customThemes.isEmpty() && builtInThemes.isEmpty()) {
            CallistoSurfaceCard {
                Text(
                    text = "No themes match '${uiState.searchQuery}'.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Try clearing the filter or create a new theme in the Custom Theme Studio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
        }
    }

    val previewTheme = uiState.previewedTheme
    if (previewTheme != null) {
        var previewLang by remember(previewTheme.id) { mutableStateOf(LanguageMode.ENGLISH) }
        CallistoBottomSheet(onDismissRequest = onDismissPreview) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewTheme.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${previewTheme.category.displayName} · ${previewTheme.description}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    if (previewTheme.id == uiState.activeThemeId) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Active theme",
                            tint = palette.accent,
                        )
                    }
                }

                CallistoSegmentedControl(
                    options = listOf(LanguageMode.ENGLISH, LanguageMode.SINHALA_DIRECT, LanguageMode.SINHALA_PHONETIC),
                    selected = previewLang,
                    labelProvider = { it.displayName },
                    onSelect = { previewLang = it },
                )

                CallistoThemePreview(
                    theme = previewTheme,
                    preferences = uiState.preferences,
                    previewLanguage = previewLang,
                    compact = false,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CallistoButton(
                        text = if (previewTheme.id == uiState.activeThemeId) "Active" else "Apply Theme",
                        onClick = { onApplyTheme(previewTheme.id) },
                        enabled = previewTheme.id != uiState.activeThemeId,
                        primary = true,
                        modifier = Modifier.weight(1f),
                    )
                    CallistoButton(
                        text = "Customize",
                        onClick = {
                            onDismissPreview()
                            if (previewTheme.isCustom) {
                                onEditCustomTheme(previewTheme.id)
                            } else {
                                onCustomizeFromTheme(previewTheme.id)
                            }
                        },
                        primary = false,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { onDuplicateTheme(previewTheme) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Duplicate", color = palette.accent)
                    }
                    if (previewTheme.isCustom) {
                        TextButton(onClick = {
                            pendingDeleteTheme = previewTheme
                        }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Delete", color = palette.error)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteTheme?.let { target ->
        CallistoDialog(
            title = "Delete Custom Theme?",
            message = "Delete '${target.name}' permanently? Built-in themes are never affected.",
            confirmText = "Delete",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {
                pendingDeleteTheme = null
                onDeleteCustomTheme(target.id)
            },
            onDismiss = { pendingDeleteTheme = null },
        )
    }
}

@Composable
private fun ThemeGridSection(
    themes: List<KeyboardTheme>,
    activeThemeId: String,
    uiState: ThemeStoreUiState,
    onThemeClick: (KeyboardTheme) -> Unit,
    onQuickApply: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        themes.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { theme ->
                    ThemeStoreGridCard(
                        theme = theme,
                        isActive = theme.id == activeThemeId,
                        uiState = uiState,
                        onPreview = { onThemeClick(theme) },
                        onApply = { onQuickApply(theme.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeStoreGridCard(
    theme: KeyboardTheme,
    isActive: Boolean,
    uiState: ThemeStoreUiState,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCallistoPalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPreview),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) palette.accent else palette.borderSubtle,
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CallistoThemePreview(
                theme = theme,
                preferences = uiState.preferences,
                compact = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isActive) "Active" else theme.category.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) palette.accent else palette.textSecondary,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
                if (isActive) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "${theme.name} active",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    TextButton(
                        onClick = onApply,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("Apply", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    }
                }
            }
        }
    }
}
