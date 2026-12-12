# Callisto Keys Design System

## 1. Visual Philosophy — "Premium Futuristic Minimalism"

Callisto Keys pairs a clean, restrained graphite-and-electric-blue product aesthetic with support for both dark and light companion surfaces and full live keyboard theme derivation.

- **Single Token Source (`:core:designsystem`)**: All companion Compose UI screens (`:app`, `:feature:onboarding`, `:feature:dashboard`, `:feature:themes`, `:feature:settings`) and the custom View IME surface (`:keyboard:presentation`) derive colors, spacing, corner radii, elevation, typography, and motion tokens from a shared design system.
- **Zero Hardcoded Arbitrary Screen Colors**: Screens read `LocalCallistoPalette.current` and `MaterialTheme` semantic roles (`background`, `surface`, `surfaceVariant`, `primary`, `onBackground`, `onSurface`, `error`).
- **Dual Mode Support**: `CallistoTheme` automatically switches between dark and light `CallistoPalette` + Material 3 `ColorScheme` based on the active `KeyboardTheme.isLightTheme` state in `MainViewModel`, synchronizing edge-to-edge system bar icon appearance in `MainActivity`.

## 2. Design Tokens & Scale Systems

| Token Group | Object / Type | Values & Purpose |
| --- | --- | --- |
| Color Tokens | `CallistoColorTokens` / `CallistoPalette` | Layered background, elevated surface, hairline border, accent, primary/secondary text, success/warning/error states |
| IME Tokens | `KeyboardVisualTokens` | Derives `fromKeyboardTheme(theme, preferences)` for key face, pressed, functional, accent, shadow, border, stroke, corner radius, spacing, font scale, opacity, and background style |
| Spacing | `CallistoSpacing` | `xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 20.dp`, `xxl = 28.dp` |
| Shapes | `CallistoShapes` | Consistent rounded card, pill, sheet, and key geometry tokens |
| Motion | `CallistoMotion` | Restrained duration tokens (`fast = 120ms`, `standard = 200ms`) honoring reduced-motion ergonomics |
| Typography | `CallistoTypography` | Clear hierarchy (`headlineLarge`, `titleLarge`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelLarge`, `labelMedium`) with tabular legibility |

## 3. Reusable Component Library

Located under `core/designsystem/src/main/kotlin/com/callisto/keys/core/designsystem/component/` and `preview/`:

- **`CallistoButton` / `CallistoPrimaryButton` / `CallistoSecondaryButton`**: High-contrast rounded action controls with disabled styling.
- **`CallistoIconButton`**: Semantic toolbar/app-bar icon button enforcing explicit `contentDescription` labels.
- **`CallistoCard` / `CallistoSurfaceCard`**: Elevated container surface with subtle hairline stroke and active highlight state.
- **`CallistoSwitch`**: Material 3 toggle with accessible contrast track/thumb tokens.
- **`CallistoSlider`**: Label + live tabular value badge slider used across keyboard height (`180dp`–`320dp`), width (`85%`–`100%`), corner radius, spacing, opacity, elevation, dark scrim alpha, and font scale.
- **`CallistoColorPicker`**: Curated palette swatches + custom hex ARGB color editor dialog with live validation.
- **`CallistoSegmentedControl`**: Equal-width segmented selector for presets (`KeyShapePreset`, `KeySizePreset`, `KeySpacingPreset`, `FontScalePreset`, `HapticStrength`, `SoundLevel`, `SettingsCategory`).
- **`CallistoBottomSheet`**: Theme preview sheet wrapper supporting dynamic EN / සිං layout preview toggling.
- **`CallistoDialog`**: Confirmation modal for destructive custom-theme deletion and settings reset.
- **`CallistoSettingsItem`**: Clickable settings navigation row with leading icon, title, subtitle, and chevron.
- **`CallistoThemePreview`**: Live Compose preview renderer consuming `KeyboardTheme`, `KeyboardPreferences`, and `LanguageMode` directly (no static mockups or bitmaps).
