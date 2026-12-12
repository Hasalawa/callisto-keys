package com.callisto.keys.feature.themes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoColorPicker
import com.callisto.keys.core.designsystem.component.CallistoDialog
import com.callisto.keys.core.designsystem.component.CallistoSegmentedControl
import com.callisto.keys.core.designsystem.component.CallistoSlider
import com.callisto.keys.core.designsystem.preview.CallistoThemePreview
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType

@Composable
fun CustomThemeStudioScreen(
    onBack: () -> Unit,
    viewModel: CustomThemeStudioViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.savedSuccessfully, uiState.deletedSuccessfully) {
        if (uiState.savedSuccessfully || uiState.deletedSuccessfully) {
            onBack()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onBackgroundPhotoPicked(uri.toString())
        }
    }

    CustomThemeStudioContent(
        uiState = uiState,
        onBack = onBack,
        onPickPhoto = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        viewModel = viewModel,
    )
}

@Composable
private fun CustomThemeStudioContent(
    uiState: CustomThemeStudioUiState,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
    viewModel: CustomThemeStudioViewModel,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                Text(
                    text = "Custom Theme Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
            }
            Row {
                IconButton(onClick = viewModel::onResetDraft) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = "Reset draft",
                        tint = palette.textSecondary,
                    )
                }
                if (uiState.isEditingExisting) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete custom theme",
                            tint = palette.error,
                        )
                    }
                }
            }
        }

        // Pinned Real-Time Preview
        CallistoSurfaceCard {
            CallistoSegmentedControl(
                options = listOf(LanguageMode.ENGLISH, LanguageMode.SINHALA_DIRECT, LanguageMode.SINHALA_PHONETIC),
                selected = uiState.previewLanguage,
                labelProvider = { it.compactLabel },
                onSelect = viewModel::onPreviewLanguageSelected,
            )
            Spacer(modifier = Modifier.height(10.dp))
            CallistoThemePreview(
                theme = uiState.draft,
                previewLanguage = uiState.previewLanguage,
                compact = false,
            )
        }

        // Scrollable Studio Controls
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!uiState.contrastReport.isReadable) {
                CallistoSurfaceCard(highlighted = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = palette.warning)
                        Text(
                            text = "Low Contrast Detected",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.warning,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.contrastReport.warnings.joinToString("\n"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    TextButton(onClick = viewModel::onAutoFixContrast) {
                        Text("Auto-Fix Contrast", color = palette.accent)
                    }
                }
            }

            uiState.errorMessage?.let { error ->
                CallistoSurfaceCard(highlighted = true) {
                    Text(text = error, style = MaterialTheme.typography.bodyMedium, color = palette.error)
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(title = "THEME NAME")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = uiState.draft.name,
                    onValueChange = viewModel::onNameChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("Theme name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                    ),
                )
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "KEYBOARD BACKGROUND",
                    subtitle = "Solid, gradient, canvas pattern, or local Photo Picker image",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSegmentedControl(
                    options = BackgroundStyleType.entries,
                    selected = uiState.draft.backgroundConfig.type,
                    labelProvider = { it.displayName },
                    onSelect = viewModel::onBackgroundStyleChanged,
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (uiState.draft.backgroundConfig.type) {
                    BackgroundStyleType.SOLID -> {
                        CallistoColorPicker(
                            title = "Background Color",
                            selectedColorArgb = uiState.draft.keyboardBackground,
                            onColorSelected = viewModel::onKeyboardBackgroundColor,
                        )
                    }
                    BackgroundStyleType.GRADIENT -> {
                        CallistoColorPicker(
                            title = "Gradient Top Color",
                            selectedColorArgb = uiState.draft.backgroundConfig.gradientStartArgb,
                            onColorSelected = viewModel::onGradientStartColor,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CallistoColorPicker(
                            title = "Gradient Bottom Color",
                            selectedColorArgb = uiState.draft.backgroundConfig.gradientEndArgb,
                            onColorSelected = viewModel::onGradientEndColor,
                        )
                    }
                    BackgroundStyleType.PATTERN -> {
                        CallistoColorPicker(
                            title = "Base Surface Color",
                            selectedColorArgb = uiState.draft.keyboardBackground,
                            onColorSelected = viewModel::onKeyboardBackgroundColor,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CallistoSegmentedControl(
                            options = BackgroundPatternType.entries,
                            selected = uiState.draft.backgroundConfig.patternType,
                            labelProvider = { it.displayName },
                            onSelect = viewModel::onPatternChanged,
                        )
                    }
                    BackgroundStyleType.IMAGE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CallistoButton(
                                text = "Choose Photo",
                                onClick = onPickPhoto,
                                primary = true,
                                modifier = Modifier.weight(1f),
                            )
                            if (!uiState.draft.backgroundConfig.imagePath.isNullOrBlank()) {
                                CallistoButton(
                                    text = "Clear Photo",
                                    onClick = viewModel::onClearBackgroundPhoto,
                                    primary = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        CallistoSlider(
                            title = "Dark Scrim Overlay",
                            valueLabel = "${(uiState.draft.backgroundConfig.overlayAlpha * 100).toInt()}%",
                            value = uiState.draft.backgroundConfig.overlayAlpha,
                            valueRange = 0.15f..0.85f,
                            onValueChange = viewModel::onOverlayAlphaChanged,
                        )
                    }
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(title = "KEY & TEXT COLORS")
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Key Surface", uiState.draft.keyBackground, viewModel::onKeyBackgroundColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Pressed Key", uiState.draft.keyBackgroundPressed, viewModel::onPressedKeyColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Primary Text", uiState.draft.keyTextColor, viewModel::onKeyTextColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Secondary Label", uiState.draft.secondaryTextColor, viewModel::onSecondaryTextColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Special Key Surface", uiState.draft.specialKeyBackground, viewModel::onSpecialKeyBackgroundColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Special Key Text", uiState.draft.specialKeyTextColor, viewModel::onSpecialKeyTextColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Accent Color", uiState.draft.accentColor, viewModel::onAccentColor)
                Spacer(modifier = Modifier.height(10.dp))
                CallistoColorPicker("Key Border", uiState.draft.borderColor, viewModel::onBorderColor)
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(title = "SHAPE, SPACING & TYPOGRAPHY")
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSlider(
                    title = "Corner Radius",
                    valueLabel = "${uiState.draft.keyCornerRadius.toInt()}dp",
                    value = uiState.draft.keyCornerRadius,
                    valueRange = 0f..18f,
                    onValueChange = viewModel::onCornerRadiusChanged,
                )
                CallistoSlider(
                    title = "Key Spacing",
                    valueLabel = "${uiState.draft.keySpacing.toInt()}dp",
                    value = uiState.draft.keySpacing,
                    valueRange = 2f..10f,
                    onValueChange = viewModel::onKeySpacingChanged,
                )
                CallistoSlider(
                    title = "Keyboard Opacity",
                    valueLabel = "${(uiState.draft.keyboardOpacity * 100).toInt()}%",
                    value = uiState.draft.keyboardOpacity,
                    valueRange = 0.65f..1.0f,
                    onValueChange = viewModel::onOpacityChanged,
                )
                CallistoSlider(
                    title = "Key Elevation Shadow",
                    valueLabel = "%.1fdp".format(uiState.draft.keyElevation),
                    value = uiState.draft.keyElevation,
                    valueRange = 0f..5f,
                    onValueChange = viewModel::onElevationChanged,
                )
                CallistoSlider(
                    title = "Font Scale",
                    valueLabel = "${(uiState.draft.fontScale * 100).toInt()}%",
                    value = uiState.draft.fontScale,
                    valueRange = 0.85f..1.30f,
                    onValueChange = viewModel::onFontScaleChanged,
                )
            }
        }

        CallistoButton(
            text = if (uiState.isSaving) "Saving..." else "Save & Apply Theme",
            onClick = viewModel::onSaveAndApply,
            enabled = !uiState.isSaving,
            primary = true,
        )
    }

    if (showDeleteDialog) {
        CallistoDialog(
            title = "Delete Custom Theme?",
            message = "Delete '${uiState.draft.name}' permanently?",
            confirmText = "Delete",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {
                showDeleteDialog = false
                viewModel.onDeleteTheme()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}
