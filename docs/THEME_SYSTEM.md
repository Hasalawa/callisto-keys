# Callisto Keys Theme & Customization System

## 1. Pure-Kotlin Theme Engine (`:keyboard:theme`)

The keyboard theme engine lives in `:keyboard:theme` with zero dependency on Android Views or Compose UI:

- **`KeyboardTheme`**: Immutable model holding theme metadata (`id`, `name`, `description`, `category`, `isPremium`, `isCustom`, `isLightTheme`, `createdAt`), color tokens (`keyboardBackground`, `keyBackground`, `keyBackgroundPressed`, `keyTextColor`, `secondaryTextColor`, `accentColor`, `specialKeyBackground`, `specialKeyTextColor`, `borderColor`), geometry/typography parameters (`keyCornerRadius`, `keySpacing`, `keyboardOpacity`, `keyElevation`, `fontScale`), and `ThemeBackgroundConfig`.
- **`ThemeBackgroundConfig`**: Supports `SOLID`, `GRADIENT` (`gradientStartArgb` → `gradientEndArgb`), `PATTERN` (`DOT_GRID`, `DIAGONAL_LINES`, `CARBON_WEAVE`), and `IMAGE` (`imagePath` + dark scrim `overlayAlpha` clamped to `0.10..0.90`).
- **`ThemeContrastValidator`**: Computes WCAG 2.1 relative luminance and contrast ratios (`minimumRatio`) across primary key text vs. keycap background and special-key text vs. special-key background, emitting warnings and auto-fix color suggestions (`suggestReadableTextColor`, `suggestReadableSecondaryColor`).
- **`ThemeManager`**: `@Singleton` domain orchestrator enforcing:
  - Built-in theme immutability (customizing a built-in theme generates a fresh `custom_*` ID instead of mutating defaults).
  - Range validation (`KeyboardTheme.validate()`).
  - Strict contrast checks on custom-theme creation (`saveCustomTheme`).
  - Safe duplication, deletion, and fallback reset to `BuiltInThemes.CallistoMidnight`.

## 2. Built-In Curated Themes (`BuiltInThemes`)

10 WCAG-verified built-in themes ship out of the box across `DARK`, `LIGHT`, `MINIMAL`, and `COLORFUL` categories:

1. **Callisto Midnight** (`callisto_midnight`) — Deep graphite charcoal with electric blue accent
2. **Arctic Blue** (`arctic_blue`) — Glacier slate surfaces with ice-blue highlights
3. **Nebula Purple** (`nebula_purple`) — Cosmic plum with soft violet accents
4. **Obsidian** (`obsidian`) — Deep black & slate minimalist high-contrast surface
5. **Aurora** (`aurora`) — Deep teal-navy gradient aesthetic with aurora cyan accent
6. **Minimal Light** (`minimal_light`) — Clean daylight crisp white and cool grey keycaps (`isLightTheme = true`)
7. **Ocean** (`ocean`) — Deep maritime navy with cyan accent
8. **Emerald** (`emerald`) — Forest charcoal with emerald green accents
9. **Rose Gold** (`rose_gold`) — Warm plum-espresso surfaces with rose-gold accents
10. **Classic** (`classic`) — Clean neutral slate with crisp high-contrast labels

## 3. Persistence & Live Reactive Propagation (`:data` → `:keyboard:service`)

- **Selected Theme & Layout Settings (`DataStore<Preferences>`)**: `CallistoPreferencesDataSource` persists `selectedThemeId`, `rememberSelectedTheme`, `heightPreset`, `customHeightDp`, `keySizePreset`, `keySpacingPreset`, `keyboardWidthPercent`, `keyShapePreset`, `fontScalePreset`, `keyPressPreviewEnabled`, `hapticStrength`, `soundLevel`, `customBackgroundImagePath`, and `customBackgroundOverlayAlpha`.
- **Custom Themes (`Room v2 — CallistoDatabase`)**: `CustomThemeEntity` & `CustomThemeDao` store user-created themes in SQLite (`MIGRATION_1_2` preserves existing v1 Sinhala dictionary tables cleanly). Corrupted rows are safely filtered/logged without breaking app or IME startup.
- **Photo Picker Local Background Import**: `KeyboardBackgroundImageStorage` implements `BackgroundImageImporter`, opening zero-permission system Photo Picker URIs via `ContentResolver`, downsampling safely via `BitmapFactory.inSampleSize` (`maxDimensionPx = 1440`) on `Dispatchers.IO`, and writing JPEG assets to private `files/backgrounds/`.
- **Live Zero-Restart IME Updates**: `CallistoKeyboardService` combines `ObserveKeyboardPreferencesUseCase()` and `ThemeRepository.observeActiveTheme()` on `serviceScope`. Selecting or editing a theme in the app immediately updates `CallistoKeyboardView.applyKeyboardTheme(theme, prefs)` on the bound IME instance without restarting `CallistoKeyboardService`.

## 4. Theme Store & Custom Theme Studio (`:feature:themes`)

- **Theme Store (`ThemeStoreScreen`)**: Search bar, category filter chips (`All`, `Dark`, `Light`, `Minimal`, `Colorful`, `Custom`), separated Custom vs. Built-In theme grid using live `CallistoThemePreview` cards, sticky top navigation bar, preview bottom sheet with EN / සිං layout switcher, duplicate/edit/delete controls, and one-tap **Restore Default**.
- **Custom Theme Studio (`CustomThemeStudioScreen`)**: Real-time `CallistoThemePreview` at the top, full color pickers, solid/gradient/pattern/Photo Picker background selector with dark overlay scrim slider, corner-radius/spacing/opacity/elevation/font-scale sliders, live WCAG contrast report banner with **Auto-Fix Contrast**, reset draft, delete confirmation dialog, and Save & Apply.
