# Callisto Keys Dynamic Layout System

## 1. Layout Modes

`KeyboardLayoutEngine` generates immutable `KeyboardLayout` instances for five modes:

| Mode | Trigger | Purpose |
| --- | --- | --- |
| `KeyboardMode.ALPHABET` | Default text, email, URI, password, multiline editors | 3 QWERTY rows + Shift + Backspace + bottom utility row (`?123`, context key, Spacebar, `.`, Enter/Action) |
| `KeyboardMode.NUMBER` | `?123` key | Digits `0`–`9`, common symbols & arithmetic operators (`@ # $ _ & - + ( ) / * " ' : ; ! ?`), `=\<` symbol switch, `ABC` |
| `KeyboardMode.SYMBOL` | `=\<` key from `NUMBER` | Brackets (`{ } [ ] < >`), currency (`$ € £ ¥ ₹`), math/special symbols (`~ ` \| \ ^ ± × ÷ ° • √ π`), `123`, `ABC` |
| `KeyboardMode.NUMBER_PAD` | `TYPE_CLASS_NUMBER` / `TYPE_CLASS_DATETIME` | Clean 4×4 numeric keypad free of unrelated text punctuation |
| `KeyboardMode.PHONE_PAD` | `TYPE_CLASS_PHONE` | Clean 4×4 dialpad (`1`–`9`, `*`, `0` with `+` long-press, `#`, `-`, Space, Backspace, Action) |

## 2. Dynamic Sizing & Screen Adaptation

- Each `KeyDefinition` specifies a validated `KeySize` (`Standard = 1.0f`, `Medium = 1.25f`, `Wide = 1.5f`, `Spacebar = 4.0f`, or `Custom(weight > 0f)`).
- Each `KeyboardRow` computes exact pixel widths via `KeyboardRow.computeKeyWidthsPx(containerWidthPx, sidePaddingPx, horizontalGapPx)` so character keys share equal width within a row while special keys scale proportionally across phone, foldable, and tablet widths.
- Middle QWERTY row (`a..l`) uses `horizontalInsetRatio = 0.05f` for balanced thumb reach.
- `KeyboardGridView` honors portrait height presets (`Compact` 200dp, `Normal` 228dp, `Comfortable` 256dp, `Tall` 284dp) and caps height at 44% of screen height in landscape.
- `CallistoKeyboardView` applies `WindowInsetsCompat.Type.navigationBars()` bottom padding so edge-to-edge Android 15 devices never obscure the bottom row.

## 3. Editor-Aware Adaptations

- **Email (`EditorFieldType.EMAIL`)**: Left bottom key switches from `,` to `@` with long-press domain/email options (`@`, `.com`, `_`, `-`, `+`).
- **URI (`EditorFieldType.URI`)**: Left bottom key switches to `/` with long-press URL helpers (`/`, `https://`, `www.`, `.com`, `:`).
- **Password / Visible Password / Numeric Password (`isSensitive = true`)**: Forces `ShiftState.OFF`, disables auto-capitalization, sets Spacebar label to `Callisto · Secure`, and marks `KeyboardToolbarView` with `CALLISTO · SECURE INPUT`.
- **Action Key**: Dynamically switches icon/label/accessibility between `Search`, `Send`, `Go`, `Next`, `Done`, `Prev`, and `Enter` (`\n`) while respecting `IME_FLAG_NO_ENTER_ACTION` on multiline editors.
