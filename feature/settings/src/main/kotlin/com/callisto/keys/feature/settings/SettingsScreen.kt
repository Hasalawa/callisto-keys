package com.callisto.keys.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.model.VoiceStopBehavior
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.designsystem.component.CallistoButton
import com.callisto.keys.core.designsystem.component.CallistoDialog
import com.callisto.keys.core.designsystem.component.CallistoSegmentedControl
import com.callisto.keys.core.designsystem.component.CallistoSettingsItem
import com.callisto.keys.core.designsystem.component.CallistoSlider
import com.callisto.keys.core.designsystem.component.CallistoSwitch
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.model.SoundLevel

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenThemeStore: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenPersonalDictionary: () -> Unit = {},
    onOpenSnippetManager: () -> Unit = {},
    onOpenSwipeSettings: () -> Unit = {},
    onOpenPersonalizationSettings: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.refreshVoiceStatus()
        onPauseOrDispose { }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onGlobalBackgroundImagePicked(uri.toString())
        }
    }

    val stickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onCustomStickerPicked(uri.toString())
        }
    }

    SettingsContent(
        uiState = uiState,
        onBack = onBack,
        onOpenThemeStore = onOpenThemeStore,
        onOpenThemeStudio = onOpenThemeStudio,
        onOpenPersonalDictionary = onOpenPersonalDictionary,
        onOpenSnippetManager = onOpenSnippetManager,
        onOpenSwipeSettings = onOpenSwipeSettings,
        onOpenPersonalizationSettings = onOpenPersonalizationSettings,
        onOpenPrivacySecurity = onOpenPrivacySecurity,
        onOpenAbout = onOpenAbout,
        onCategorySelected = viewModel::onCategorySelected,
        onSoundToggled = viewModel::onSoundToggled,
        onHapticToggled = viewModel::onHapticToggled,
        onSoundLevelSelected = viewModel::onSoundLevelSelected,
        onHapticStrengthSelected = viewModel::onHapticStrengthSelected,
        onHeightSelected = viewModel::onHeightSelected,
        onCustomHeightChanged = viewModel::onCustomHeightChanged,
        onKeySizeSelected = viewModel::onKeySizeSelected,
        onKeySpacingSelected = viewModel::onKeySpacingSelected,
        onKeyboardWidthChanged = viewModel::onKeyboardWidthChanged,
        onKeyShapeSelected = viewModel::onKeyShapeSelected,
        onFontScaleSelected = viewModel::onFontScaleSelected,
        onKeyPressPreviewToggled = viewModel::onKeyPressPreviewToggled,
        onFallingFlowersToggled = viewModel::onFallingFlowersToggled,
        onFallingHeartsToggled = viewModel::onFallingHeartsToggled,
        onDefaultLanguageSelected = viewModel::onDefaultLanguageSelected,
        onDefaultSinhalaMethodSelected = viewModel::onDefaultSinhalaInputMethodSelected,
        onSinhalaPhoneticToggled = viewModel::onSinhalaPhoneticToggled,
        onSuggestionsToggled = viewModel::onSuggestionsToggled,
        onRememberLastLanguageToggled = viewModel::onRememberLastLanguageToggled,
        onPhoneticCommitTopSuggestionToggled = viewModel::onPhoneticCommitTopSuggestionToggled,
        onRememberSelectedThemeToggled = viewModel::onRememberSelectedThemeToggled,
        onPickBackgroundPhoto = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        onBackgroundOverlayAlphaChanged = viewModel::onBackgroundOverlayAlphaChanged,
        onClearBackgroundPhoto = viewModel::onClearGlobalBackgroundImage,
        onAiSuggestionsToggled = viewModel::onAiSuggestionsToggled,
        onNextWordPredictionToggled = viewModel::onNextWordPredictionToggled,
        onGrammarAssistanceToggled = viewModel::onGrammarAssistanceToggled,
        onSentenceImprovementToggled = viewModel::onSentenceImprovementToggled,
        onAiAutocorrectionToggled = viewModel::onAiAutocorrectionToggled,
        onAutocorrectionLevelSelected = viewModel::onAutocorrectionLevelSelected,
        onSuggestionCountChanged = viewModel::onSuggestionCountChanged,
        onAllowRemoteAiProcessingToggled = viewModel::onAllowRemoteAiProcessingToggled,
        onDisableRemoteForSensitiveContextsToggled = viewModel::onDisableRemoteForSensitiveContextsToggled,
        onClearSuggestionCache = viewModel::onClearSuggestionCache,
        onVoiceTypingToggled = viewModel::onVoiceTypingToggled,
        onVoiceLanguageSelected = viewModel::onVoiceLanguageSelected,
        onVoicePartialResultsToggled = viewModel::onVoicePartialResultsToggled,
        onVoiceAutoInsertToggled = viewModel::onVoiceAutoInsertToggled,
        onVoiceStopBehaviorSelected = viewModel::onVoiceStopBehaviorSelected,
        onVoiceAutoCapitalizationToggled = viewModel::onVoiceAutoCapitalizationToggled,
        onVoiceAutoPunctuationToggled = viewModel::onVoiceAutoPunctuationToggled,
        onVoicePreferOfflineToggled = viewModel::onVoicePreferOfflineToggled,
        onRequestMicrophoneAccess = {
            val intent = Intent("com.callisto.keys.action.REQUEST_VOICE_PERMISSION")
                .setPackage(context.packageName)
            runCatching { context.startActivity(intent) }
        },
        onClipboardHistoryToggled = viewModel::onClipboardHistoryToggled,
        onClipboardCapturePausedToggled = viewModel::onClipboardCapturePausedToggled,
        onClipboardMaxHistorySelected = viewModel::onClipboardMaxHistorySelected,
        onClipboardAutoCleanupDaysSelected = viewModel::onClipboardAutoCleanupDaysSelected,
        onClipboardExcludeSensitiveToggled = viewModel::onClipboardExcludeSensitiveToggled,
        onClipboardClearOnDisableToggled = viewModel::onClipboardClearOnDisableToggled,
        onClipboardViewDensitySelected = viewModel::onClipboardViewDensitySelected,
        onClipboardShowTimestampsToggled = viewModel::onClipboardShowTimestampsToggled,
        onClipboardShowPinnedFirstToggled = viewModel::onClipboardShowPinnedFirstToggled,
        onClearClipboardHistory = viewModel::onClearClipboardHistory,
        onDefaultEmojiSkinToneSelected = viewModel::onDefaultEmojiSkinToneSelected,
        onMediaShowRecentEmojisToggled = viewModel::onMediaShowRecentEmojisToggled,
        onClearRecentEmojis = viewModel::onClearRecentEmojis,
        onMediaGifSearchToggled = viewModel::onMediaGifSearchToggled,
        onMediaGifProviderSelected = viewModel::onMediaGifProviderSelected,
        onMediaGifApiKeySaved = viewModel::onMediaGifApiKeySaved,
        onMediaGifProxyBaseUrlSaved = viewModel::onMediaGifProxyBaseUrlSaved,
        onClearGifCache = viewModel::onClearGifCache,
        onToggleStickerPackEnabled = viewModel::onToggleStickerPackEnabled,
        onPickCustomSticker = {
            stickerPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        onRemoveCustomSticker = viewModel::onRemoveCustomSticker,
        onClearRecentStickers = viewModel::onClearRecentStickers,
        onRestoreAllDefaults = viewModel::onRestoreAllDefaults,
        onDismissMessage = viewModel::clearError,
    )
}

@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onOpenThemeStore: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenPersonalDictionary: () -> Unit,
    onOpenSnippetManager: () -> Unit,
    onOpenSwipeSettings: () -> Unit = {},
    onOpenPersonalizationSettings: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onCategorySelected: (SettingsCategory) -> Unit,
    onSoundToggled: (Boolean) -> Unit,
    onHapticToggled: (Boolean) -> Unit,
    onSoundLevelSelected: (SoundLevel) -> Unit,
    onHapticStrengthSelected: (HapticStrength) -> Unit,
    onHeightSelected: (KeyboardHeightPreset) -> Unit,
    onCustomHeightChanged: (Int) -> Unit,
    onKeySizeSelected: (KeySizePreset) -> Unit,
    onKeySpacingSelected: (KeySpacingPreset) -> Unit,
    onKeyboardWidthChanged: (Int) -> Unit,
    onKeyShapeSelected: (KeyShapePreset) -> Unit,
    onFontScaleSelected: (FontScalePreset) -> Unit,
    onKeyPressPreviewToggled: (Boolean) -> Unit,
    onFallingFlowersToggled: (Boolean) -> Unit,
    onFallingHeartsToggled: (Boolean) -> Unit,
    onDefaultLanguageSelected: (LanguageMode) -> Unit,
    onDefaultSinhalaMethodSelected: (SinhalaInputMethod) -> Unit,
    onSinhalaPhoneticToggled: (Boolean) -> Unit,
    onSuggestionsToggled: (Boolean) -> Unit,
    onRememberLastLanguageToggled: (Boolean) -> Unit,
    onPhoneticCommitTopSuggestionToggled: (Boolean) -> Unit,
    onRememberSelectedThemeToggled: (Boolean) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onBackgroundOverlayAlphaChanged: (Float) -> Unit,
    onClearBackgroundPhoto: () -> Unit,
    onAiSuggestionsToggled: (Boolean) -> Unit,
    onNextWordPredictionToggled: (Boolean) -> Unit,
    onGrammarAssistanceToggled: (Boolean) -> Unit,
    onSentenceImprovementToggled: (Boolean) -> Unit,
    onAiAutocorrectionToggled: (Boolean) -> Unit,
    onAutocorrectionLevelSelected: (AutocorrectionLevel) -> Unit,
    onSuggestionCountChanged: (Int) -> Unit,
    onAllowRemoteAiProcessingToggled: (Boolean) -> Unit,
    onDisableRemoteForSensitiveContextsToggled: (Boolean) -> Unit,
    onClearSuggestionCache: () -> Unit,
    onVoiceTypingToggled: (Boolean) -> Unit,
    onVoiceLanguageSelected: (VoiceLanguagePreference) -> Unit,
    onVoicePartialResultsToggled: (Boolean) -> Unit,
    onVoiceAutoInsertToggled: (Boolean) -> Unit,
    onVoiceStopBehaviorSelected: (VoiceStopBehavior) -> Unit,
    onVoiceAutoCapitalizationToggled: (Boolean) -> Unit,
    onVoiceAutoPunctuationToggled: (Boolean) -> Unit,
    onVoicePreferOfflineToggled: (Boolean) -> Unit,
    onRequestMicrophoneAccess: () -> Unit,
    onClipboardHistoryToggled: (Boolean) -> Unit,
    onClipboardCapturePausedToggled: (Boolean) -> Unit,
    onClipboardMaxHistorySelected: (Int) -> Unit,
    onClipboardAutoCleanupDaysSelected: (Int) -> Unit,
    onClipboardExcludeSensitiveToggled: (Boolean) -> Unit,
    onClipboardClearOnDisableToggled: (Boolean) -> Unit,
    onClipboardViewDensitySelected: (ClipboardViewDensity) -> Unit,
    onClipboardShowTimestampsToggled: (Boolean) -> Unit,
    onClipboardShowPinnedFirstToggled: (Boolean) -> Unit,
    onClearClipboardHistory: (Boolean) -> Unit,
    onDefaultEmojiSkinToneSelected: (EmojiSkinTonePreference) -> Unit,
    onMediaShowRecentEmojisToggled: (Boolean) -> Unit,
    onClearRecentEmojis: () -> Unit,
    onMediaGifSearchToggled: (Boolean) -> Unit,
    onMediaGifProviderSelected: (GifProviderOption) -> Unit,
    onMediaGifApiKeySaved: (String) -> Unit,
    onMediaGifProxyBaseUrlSaved: (String) -> Unit,
    onClearGifCache: () -> Unit,
    onToggleStickerPackEnabled: (String, Boolean) -> Unit,
    onPickCustomSticker: () -> Unit,
    onRemoveCustomSticker: (Sticker) -> Unit,
    onClearRecentStickers: () -> Unit,
    onRestoreAllDefaults: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearClipboardDialog by remember { mutableStateOf(false) }

    val showAppearance = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.APPEARANCE
    val showTyping = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.TYPING
    val showAi = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.AI
    val showVoice = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.VOICE
    val showClipboard = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.CLIPBOARD
    val showMedia = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.MEDIA
    val showLanguages = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.LANGUAGES
    val showPersonalization = uiState.selectedCategory == SettingsCategory.ALL ||
        uiState.selectedCategory == SettingsCategory.PERSONALIZATION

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
                text = "Keyboard Settings",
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsCategory.entries.forEach { category ->
                val selected = uiState.selectedCategory == category
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.accent.copy(alpha = 0.18f) else palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.borderSubtle),
                    modifier = Modifier.clickable { onCategorySelected(category) },
                ) {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.accent else palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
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

        if (showAppearance) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "APPEARANCE & THEMES",
                    subtitle = "Built-in themes, Custom Studio, and wallpaper background",
                )
                Spacer(modifier = Modifier.height(8.dp))
                CallistoSettingsItem(
                    title = "Theme Store",
                    subtitle = "Browse 10 built-in dark, light, minimal & colorful themes",
                    leadingIcon = Icons.Outlined.Palette,
                    trailingBadge = uiState.activeTheme.name,
                    onClick = onOpenThemeStore,
                )
                CallistoSettingsItem(
                    title = "Custom Theme Studio",
                    subtitle = "Customize colors, gradients, patterns & key geometry",
                    leadingIcon = Icons.Outlined.Brush,
                    onClick = onOpenThemeStudio,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CallistoButton(
                        text = "Keyboard Background",
                        onClick = onPickBackgroundPhoto,
                        primary = false,
                        modifier = Modifier.weight(1f),
                    )
                    if (!uiState.preferences.customBackgroundImagePath.isNullOrBlank()) {
                        CallistoButton(
                            text = "Remove Photo",
                            onClick = onClearBackgroundPhoto,
                            primary = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (!uiState.preferences.customBackgroundImagePath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CallistoSlider(
                        title = "Background Dark Overlay",
                        valueLabel = "${(uiState.preferences.customBackgroundOverlayAlpha * 100).toInt()}%",
                        value = uiState.preferences.customBackgroundOverlayAlpha,
                        valueRange = 0.15f..0.85f,
                        onValueChange = onBackgroundOverlayAlphaChanged,
                    )
                }
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "KEYBOARD HEIGHT & GEOMETRY",
                    subtitle = "Adjust height, width, key shape, spacing, and font scale",
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KeyboardHeightPreset.entries.forEach { preset ->
                        val selected = uiState.preferences.customHeightDp == null &&
                            uiState.preferences.heightPreset == preset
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
                Spacer(modifier = Modifier.height(12.dp))
                CallistoSlider(
                    title = "Custom Height",
                    valueLabel = "${uiState.preferences.effectiveHeightDp}dp",
                    value = uiState.preferences.effectiveHeightDp.toFloat(),
                    valueRange = 180f..320f,
                    onValueChange = { onCustomHeightChanged(it.toInt()) },
                )
                CallistoSlider(
                    title = "Keyboard Width",
                    valueLabel = "${uiState.preferences.keyboardWidthPercent}%",
                    value = uiState.preferences.keyboardWidthPercent.toFloat(),
                    valueRange = 85f..100f,
                    steps = 2,
                    onValueChange = { onKeyboardWidthChanged(it.toInt()) },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Key Shape", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = KeyShapePreset.entries,
                    selected = uiState.preferences.keyShapePreset,
                    labelProvider = { it.displayName },
                    onSelect = onKeyShapeSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Key Size", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = KeySizePreset.entries,
                    selected = uiState.preferences.keySizePreset,
                    labelProvider = { it.displayName },
                    onSelect = onKeySizeSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Key Spacing", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = KeySpacingPreset.entries,
                    selected = uiState.preferences.keySpacingPreset,
                    labelProvider = { it.displayName },
                    onSelect = onKeySpacingSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Font Size", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = FontScalePreset.entries,
                    selected = uiState.preferences.fontScalePreset,
                    labelProvider = { it.displayName },
                    onSelect = onFontScaleSelected,
                )
            }
        }

        if (showTyping) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "TYPING & FEEDBACK",
                    subtitle = "Key-press pop-up bubble, haptics, and keypress audio",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Key press preview",
                    subtitle = "Display enlarged floating key bubble while tapping characters",
                    checked = uiState.preferences.keyPressPreviewEnabled,
                    onCheckedChange = onKeyPressPreviewToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Falling flower effect",
                    subtitle = "Animate falling flowers from the top of the screen while typing",
                    checked = uiState.preferences.fallingFlowersEnabled,
                    onCheckedChange = onFallingFlowersToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Falling hearts effect",
                    subtitle = "Animate falling hearts from the top of the screen while typing",
                    checked = uiState.preferences.fallingHeartsEnabled,
                    onCheckedChange = onFallingHeartsToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Sound on keypress",
                    subtitle = "Play subtle system key click sounds",
                    checked = uiState.preferences.soundEnabled,
                    onCheckedChange = onSoundToggled,
                )
                Spacer(modifier = Modifier.height(6.dp))
                CallistoSegmentedControl(
                    options = SoundLevel.entries,
                    selected = uiState.preferences.soundLevel,
                    labelProvider = { it.displayName },
                    onSelect = onSoundLevelSelected,
                )
                Spacer(modifier = Modifier.height(12.dp))
                CallistoSwitch(
                    title = "Haptic feedback",
                    subtitle = "Tactile vibration pulse when keys are tapped",
                    checked = uiState.preferences.hapticEnabled,
                    onCheckedChange = onHapticToggled,
                )
                Spacer(modifier = Modifier.height(6.dp))
                CallistoSegmentedControl(
                    options = HapticStrength.entries,
                    selected = uiState.preferences.hapticStrength,
                    labelProvider = { it.displayName },
                    onSelect = onHapticStrengthSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Show suggestion bar",
                    subtitle = "Display ranked English, Sinhala & mixed-language candidates in the toolbar",
                    checked = uiState.preferences.suggestionsEnabled,
                    onCheckedChange = onSuggestionsToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Autocorrection", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = AutocorrectionLevel.entries,
                    selected = uiState.preferences.autocorrectionLevel,
                    labelProvider = { it.displayName },
                    onSelect = onAutocorrectionLevelSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSlider(
                    title = "Suggestion count",
                    valueLabel = "${uiState.preferences.suggestionCount}",
                    value = uiState.preferences.suggestionCount.toFloat(),
                    valueRange = 1f..5f,
                    steps = 3,
                    onValueChange = { onSuggestionCountChanged(it.toInt().coerceIn(1, 5)) },
                )
                Spacer(modifier = Modifier.height(8.dp))
                val swipeSummary = if (uiState.preferences.swipeTypingEnabled) {
                    val trailLabel = if (uiState.preferences.swipeTrailEnabled) "Trail on" else "Trail off"
                    val langLabel = if (uiState.preferences.swipeSinhalaExperimentalEnabled) {
                        "EN + SI (Exp)"
                    } else if (uiState.preferences.swipeEnglishEnabled) {
                        "English"
                    } else {
                        "No language"
                    }
                    "On • $trailLabel • $langLabel"
                } else {
                    "Off • Tap typing only"
                }
                CallistoSettingsItem(
                    title = "Swipe Typing",
                    subtitle = swipeSummary,
                    leadingIcon = Icons.Outlined.Gesture,
                    onClick = onOpenSwipeSettings,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val personalizationSummary = if (uiState.preferences.personalizationEnabled) {
                    if (uiState.preferences.personalizedSuggestionsEnabled) {
                        "On • Personalized ranking active"
                    } else {
                        "On • Ranking paused"
                    }
                } else {
                    "Off • No local learning"
                }
                CallistoSettingsItem(
                    title = "Personalization & Learning",
                    subtitle = personalizationSummary,
                    leadingIcon = Icons.Outlined.PersonOutline,
                    onClick = onOpenPersonalizationSettings,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CallistoSettingsItem(
                    title = "Personal Dictionary",
                    subtitle = "Manage saved custom words, names, and technical terms",
                    leadingIcon = Icons.Outlined.Book,
                    onClick = onOpenPersonalDictionary,
                )
            }
        }

        if (showAi) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "AI ASSISTANCE",
                    subtitle = "On-device smart predictions, grammar fixes, and optional cloud assist",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Enable AI suggestions",
                    subtitle = "Combine local intelligence with an optional configured AI provider",
                    checked = uiState.preferences.aiSuggestionsEnabled,
                    onCheckedChange = onAiSuggestionsToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Next-word prediction",
                    subtitle = "Predict likely next English, Sinhala, and mixed-language words",
                    checked = uiState.preferences.nextWordPredictionEnabled,
                    onCheckedChange = onNextWordPredictionToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Grammar assistance",
                    subtitle = "Offer quick grammar and spelling fixes for selected or typed English text",
                    checked = uiState.preferences.grammarAssistanceEnabled,
                    onCheckedChange = onGrammarAssistanceToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Sentence improvement",
                    subtitle = "Rewrite English sentences into shorter, professional, or friendly styles",
                    checked = uiState.preferences.sentenceImprovementEnabled,
                    onCheckedChange = onSentenceImprovementToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "AI-assisted autocorrection",
                    subtitle = "Allow AI suggestions to refine typo corrections when enabled",
                    checked = uiState.preferences.aiAutocorrectionEnabled,
                    onCheckedChange = onAiAutocorrectionToggled,
                )
            }

            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "AI PRIVACY & CACHE",
                    subtitle = "Remote AI defaults to off; passwords and PIN fields are never processed remotely",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Allow remote AI processing",
                    subtitle = "Opt-in only; disabled by default and inactive unless a backend endpoint is configured",
                    checked = uiState.preferences.allowRemoteAiProcessing,
                    onCheckedChange = onAllowRemoteAiProcessingToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Block remote AI in sensitive contexts",
                    subtitle = "Never send passwords, PINs, payment fields, or incognito input off-device",
                    checked = uiState.preferences.disableRemoteForSensitiveContexts,
                    onCheckedChange = onDisableRemoteForSensitiveContextsToggled,
                )
                Spacer(modifier = Modifier.height(12.dp))
                CallistoButton(
                    text = "Clear Suggestion Cache",
                    onClick = onClearSuggestionCache,
                    primary = false,
                )
            }
        }

        if (showVoice) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "VOICE TYPING",
                    subtitle = "Multilingual Sinhala & English speech-to-text powered by your device speech service",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Enable voice typing",
                    subtitle = "Show the microphone button in the keyboard toolbar for non-sensitive fields",
                    checked = uiState.preferences.voiceTypingEnabled,
                    onCheckedChange = onVoiceTypingToggled,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val permLabel = when (uiState.voicePermissionStatus) {
                    VoicePermissionStatus.GRANTED -> "Granted (active only while recording)"
                    VoicePermissionStatus.DENIED -> "Not granted (tap to allow)"
                    VoicePermissionStatus.PERMANENTLY_DENIED -> "Blocked (open App Settings)"
                }
                CallistoSettingsItem(
                    title = "Microphone permission",
                    subtitle = permLabel,
                    leadingIcon = Icons.Outlined.Mic,
                    trailingBadge = if (uiState.voicePermissionStatus == VoicePermissionStatus.GRANTED) "Ready" else "Grant",
                    onClick = onRequestMicrophoneAccess,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Recognition language",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                VoiceLanguagePreference.entries.forEach { langPref ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onVoiceLanguageSelected(langPref) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.preferences.voiceLanguagePreference == langPref,
                            onClick = { onVoiceLanguageSelected(langPref) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.textSecondary,
                            ),
                        )
                        Text(
                            text = langPref.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                    }
                }
                uiState.voiceLanguageResolution.fallbackNote?.let { note ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warning,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Show partial transcription",
                    subtitle = "Preview spoken words live in the toolbar before committing",
                    checked = uiState.preferences.voiceShowPartialResults,
                    onCheckedChange = onVoicePartialResultsToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Automatically insert final transcript",
                    subtitle = "Turn off to review and tap Insert before text enters the active field",
                    checked = uiState.preferences.voiceAutoInsertFinal,
                    onCheckedChange = onVoiceAutoInsertToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Recording stop behavior",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = VoiceStopBehavior.entries,
                    selected = uiState.preferences.voiceStopBehavior,
                    labelProvider = { it.displayName },
                    onSelect = onVoiceStopBehaviorSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Auto capitalization",
                    subtitle = "Capitalize English sentence starts in transcribed speech",
                    checked = uiState.preferences.voiceAutoCapitalization,
                    onCheckedChange = onVoiceAutoCapitalizationToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Basic punctuation formatting",
                    subtitle = "Preserve spoken punctuation and clean spacing safely across scripts",
                    checked = uiState.preferences.voiceAutoPunctuation,
                    onCheckedChange = onVoiceAutoPunctuationToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Prefer on-device recognition",
                    subtitle = if (uiState.voiceCapabilities.isOnDeviceAvailable) {
                        "Use Android's on-device speech recognizer when the selected language pack is installed"
                    } else {
                        "On-device recognizer unavailable on this system; Android's provider may use cloud recognition"
                    },
                    checked = uiState.preferences.voicePreferOffline,
                    onCheckedChange = onVoicePreferOfflineToggled,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Provider: ${uiState.voiceCapabilities.providerSummary}. Speech is never captured when idle or in passwords, and audio may be processed by Android's configured recognition service when offline packs are unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        if (showClipboard) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "SMART CLIPBOARD & SNIPPETS",
                    subtitle = "Local-only clipboard history, privacy guards, and reusable Sinhala & English snippets",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Enable clipboard history",
                    subtitle = "Save copied text while Callisto Keys is open in an active non-password field",
                    checked = uiState.preferences.clipboardHistoryEnabled,
                    onCheckedChange = onClipboardHistoryToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Pause clipboard capture",
                    subtitle = "Temporarily stop recording new copies while keeping pinned & saved clips accessible",
                    checked = uiState.preferences.clipboardCapturePaused,
                    onCheckedChange = onClipboardCapturePausedToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Maximum history items",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = listOf(50, 100, 150, 200),
                    selected = listOf(50, 100, 150, 200).minByOrNull {
                        kotlin.math.abs(it - uiState.preferences.clipboardMaxHistoryItems)
                    } ?: 100,
                    labelProvider = { "$it" },
                    onSelect = onClipboardMaxHistorySelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Auto-clean unpinned items after",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val cleanupOptions = listOf(1, 3, 7, 14, 30, 0)
                CallistoSegmentedControl(
                    options = cleanupOptions,
                    selected = cleanupOptions.minByOrNull {
                        kotlin.math.abs(it - uiState.preferences.clipboardAutoCleanupDays)
                    } ?: 7,
                    labelProvider = { if (it == 0) "Off" else "${it}d" },
                    onSelect = onClipboardAutoCleanupDaysSelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Exclude sensitive & password-like clips",
                    subtitle = "Skip Android EXTRA_IS_SENSITIVE clips, OTP codes, payment cards, API keys, and tokens",
                    checked = uiState.preferences.clipboardExcludeSensitive,
                    onCheckedChange = onClipboardExcludeSensitiveToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Clear history when disabled",
                    subtitle = "Automatically wipe saved clipboard entries if you turn off clipboard history",
                    checked = uiState.preferences.clipboardClearOnDisable,
                    onCheckedChange = onClipboardClearOnDisableToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Clipboard panel density",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSegmentedControl(
                    options = ClipboardViewDensity.entries,
                    selected = uiState.preferences.clipboardViewDensity,
                    labelProvider = { it.displayName },
                    onSelect = onClipboardViewDensitySelected,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Show timestamps",
                    subtitle = "Display relative copy time next to clipboard entries",
                    checked = uiState.preferences.clipboardShowTimestamps,
                    onCheckedChange = onClipboardShowTimestampsToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Show pinned items first",
                    subtitle = "Keep pinned items anchored at the top of the Recent tab",
                    checked = uiState.preferences.clipboardShowPinnedFirst,
                    onCheckedChange = onClipboardShowPinnedFirstToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSettingsItem(
                    title = "Manage Text Snippets",
                    subtitle = "Create, edit, search, and categorize reusable Sinhala & English phrases",
                    leadingIcon = Icons.Outlined.ContentPaste,
                    trailingBadge = "Snippets",
                    onClick = onOpenSnippetManager,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoButton(
                    text = "Clear Clipboard History",
                    onClick = { showClearClipboardDialog = true },
                    primary = false,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Clipboard items and snippets stay strictly local in private app storage with system backup disabled and are never sent to AI or logs. On Android 10+, the OS allows clipboard reads only when Callisto Keys holds active IME/app focus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        if (showMedia) {
            var proxyUrlDraft by remember(uiState.preferences.mediaGifProxyBaseUrl) {
                mutableStateOf(uiState.preferences.mediaGifProxyBaseUrl)
            }
            var gifApiKeyDraft by remember(uiState.preferences.mediaGifApiKey) {
                mutableStateOf(uiState.preferences.mediaGifApiKey)
            }
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "EMOJI, GIF & STICKERS",
                    subtitle = "Configure Unicode skin tone, opt-in GIF discovery, and offline sticker packs",
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Default Emoji Skin Tone",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EmojiSkinTonePreference.entries.forEach { tone ->
                        val selected = uiState.preferences.defaultEmojiSkinTone == tone
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.accent.copy(alpha = 0.18f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.borderSubtle),
                            modifier = Modifier.clickable { onDefaultEmojiSkinToneSelected(tone) },
                        ) {
                            Text(
                                text = "${tone.swatch} ${tone.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Show recently used emojis",
                    subtitle = "Track frequently inserted emojis in the 🕒 Frequently Used category",
                    checked = uiState.preferences.mediaShowRecentEmojis,
                    onCheckedChange = onMediaShowRecentEmojisToggled,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CallistoButton(
                    text = "Clear Recent Emojis",
                    onClick = onClearRecentEmojis,
                    primary = false,
                )

                Spacer(modifier = Modifier.height(12.dp))
                CallistoSwitch(
                    title = "Enable GIF search & previews",
                    subtitle = "Network requests run only when you actively open GIF search or select a category",
                    checked = uiState.preferences.mediaGifSearchEnabled,
                    onCheckedChange = onMediaGifSearchToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "GIF Search Provider",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                GifProviderOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onMediaGifProviderSelected(option) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.preferences.mediaGifProvider == option,
                            onClick = { onMediaGifProviderSelected(option) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.textSecondary,
                            ),
                        )
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                    }
                }

                if (uiState.preferences.mediaGifProvider == GifProviderOption.TENOR ||
                    uiState.preferences.mediaGifProvider == GifProviderOption.GIPHY
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = gifApiKeyDraft,
                        onValueChange = { gifApiKeyDraft = it },
                        label = { Text("${uiState.preferences.mediaGifProvider.displayName} API Key (Optional)") },
                        placeholder = { Text("Paste optional Tenor/GIPHY API key") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CallistoButton(
                        text = "Save API Key",
                        onClick = { onMediaGifApiKeySaved(gifApiKeyDraft) },
                    )
                }

                if (uiState.preferences.mediaGifProvider == GifProviderOption.CUSTOM_PROXY) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = proxyUrlDraft,
                        onValueChange = { proxyUrlDraft = it },
                        label = { Text("HTTPS Proxy Base URL") },
                        placeholder = { Text("https://your-gif-proxy.example.com") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CallistoButton(
                        text = "Save Proxy Endpoint",
                        onClick = { onMediaGifProxyBaseUrlSaved(proxyUrlDraft) },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                CallistoButton(
                    text = "Clear GIF Cache",
                    onClick = onClearGifCache,
                    primary = false,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Callisto Keys bundles zero hardcoded API keys. Built-in animated reaction GIFs load offline out of the box, and entering an optional Tenor/GIPHY key or HTTPS proxy unlocks live online GIF search.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sticker Packs",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                uiState.stickerPacks.forEach { pack ->
                    CallistoSwitch(
                        title = "${pack.badgeEmoji} ${pack.name}",
                        subtitle = "${pack.description} (${pack.stickers.size} stickers)",
                        checked = pack.isEnabled,
                        onCheckedChange = { enabled -> onToggleStickerPackEnabled(pack.id, enabled) },
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Spacer(modifier = Modifier.height(4.dp))
                CallistoSettingsItem(
                    title = "Import Custom Sticker",
                    subtitle = "Choose any image via Android Photo Picker (stored privately, max 1 MB PNG)",
                    leadingIcon = Icons.Outlined.EmojiEmotions,
                    trailingBadge = "Import",
                    onClick = onPickCustomSticker,
                )

                val customPack = uiState.stickerPacks.firstOrNull {
                    it.id == BuiltInStickerCatalog.CUSTOM_PACK_ID
                }
                if (customPack != null && customPack.stickers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    customPack.stickers.forEach { customSticker ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "🖼️ ${customSticker.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onRemoveCustomSticker(customSticker) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove ${customSticker.displayName}",
                                    tint = palette.warning,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                CallistoButton(
                    text = "Clear Recent Stickers",
                    onClick = onClearRecentStickers,
                    primary = false,
                )
            }
        }

        if (showLanguages) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "LANGUAGE & SINHALA TYPING",
                    subtitle = "Configure English, Sinhala Direct, and Singlish phonetic preferences",
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Default Keyboard Language",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                LanguageMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onDefaultLanguageSelected(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.preferences.defaultLanguageMode == mode,
                            onClick = { onDefaultLanguageSelected(mode) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.textSecondary,
                            ),
                        )
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Default Sinhala Input Method",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                SinhalaInputMethod.entries.forEach { method ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onDefaultSinhalaMethodSelected(method) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.preferences.defaultSinhalaInputMethod == method,
                            onClick = { onDefaultSinhalaMethodSelected(method) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.textSecondary,
                            ),
                        )
                        Text(
                            text = method.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Enable Sinhala phonetic mode",
                    subtitle = "Allow live Singlish-to-Sinhala transliteration via QWERTY keys",
                    checked = uiState.preferences.sinhalaPhoneticEnabled,
                    onCheckedChange = onSinhalaPhoneticToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Remember last-used language",
                    subtitle = "Start non-password fields with your most recently active mode",
                    checked = uiState.preferences.rememberLastLanguage,
                    onCheckedChange = onRememberLastLanguageToggled,
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Commit top suggestion on Space",
                    subtitle = "Use the highest-ranked dictionary candidate when pressing Space in Phonetic mode",
                    checked = uiState.preferences.phoneticCommitTopSuggestionOnSpace,
                    onCheckedChange = onPhoneticCommitTopSuggestionToggled,
                )
            }
        }

        if (showPersonalization) {
            CallistoSurfaceCard {
                CallistoSectionHeader(
                    title = "PERSONALIZATION & DEFAULTS",
                    subtitle = "Manage theme persistence and reset layout preferences",
                )
                Spacer(modifier = Modifier.height(10.dp))
                CallistoSwitch(
                    title = "Remember selected theme",
                    subtitle = "Keep your active built-in or Studio theme across device restarts",
                    checked = uiState.preferences.rememberSelectedTheme,
                    onCheckedChange = onRememberSelectedThemeToggled,
                )
                Spacer(modifier = Modifier.height(12.dp))
                CallistoButton(
                    text = "Restore Default Preferences",
                    onClick = { showResetDialog = true },
                    primary = false,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CallistoSettingsItem(
                    title = "Privacy & Security Center",
                    subtitle = "Security posture, permissions, latency diagnostics & local data wipe",
                    leadingIcon = Icons.Outlined.Lock,
                    onClick = onOpenPrivacySecurity,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CallistoSettingsItem(
                    title = "About & Privacy",
                    subtitle = "Version, open-source licenses, and contact information",
                    leadingIcon = Icons.Outlined.Info,
                    onClick = onOpenAbout,
                )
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
                    text = "All preferences, themes, clipboard items, and imported stickers stay local in private app storage. Callisto Keys collects zero keystroke analytics; network access is strictly opt-in for optional AI or GIF search.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }
        }
    }

    if (showResetDialog) {
        CallistoDialog(
            title = "Restore Defaults?",
            message = "Reset keyboard height, key sizing, sound, haptics, background photo, and active theme back to Callisto Midnight defaults?",
            confirmText = "Restore",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {
                showResetDialog = false
                onRestoreAllDefaults()
            },
            onDismiss = { showResetDialog = false },
        )
    }

    if (showClearClipboardDialog) {
        CallistoDialog(
            title = "Clear Clipboard History?",
            message = "Delete all saved clipboard history items, including pinned clips? Saved Text Snippets will not be deleted.",
            confirmText = "Clear All",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {
                showClearClipboardDialog = false
                onClearClipboardHistory(true)
            },
            onDismiss = { showClearClipboardDialog = false },
        )
    }
}
