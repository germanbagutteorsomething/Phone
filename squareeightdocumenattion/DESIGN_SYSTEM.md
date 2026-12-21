# SquareEight Documentation - Fossify Phone UI System

## Material 3 Expressive + Frosted Glass System

### 1. Vision & Overview
The app integrates **Material 3 Expressive** with **Frosted Glass Blur**:
- **Frosted Blur (No Liquid Distortions)**:
  Liquid refraction, chromatic aberration (RGB dispersion), and artificial dome lens highlights have been scrapped. In their place is a pristine, real-time Gaussian backdrop blur (`RenderEffect.createBlurEffect`) backed by an off-screen graphics layer.
- **Material 3 Expressive**:
  - Expressive pill shapes (`28.dp` - `36.dp` radiuses and `CircleShape`).
  - Tactile spring physics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMediumLow`).
  - Rich tonal container fills (`surfaceContainerHighest`, `surfaceContainerHigh`, `primaryContainer`, `secondaryContainer`).
  - Subtle specular rim highlights and razor-thin M3 outline borders.

### 2. Component Guidelines
- **`LiquidGlassSurface`**:
  Floating frosted glass container with real-time backdrop blur. Used for top bars, bottom tab docks, and floating dialog sheets.
- **`LiquidGlassCard`**:
  Expressive frosted card for list rows, settings items, and grids. Features spring press scale (`0.972f`), M3 ripple, and rounded corners (`22.dp`).
- **`LiquidGlassCircleButton`**:
  Tactile circular or pill action button with spring bounce and high tonal contrast. Used for Call, Dialpad FAB, and Conference actions.
- **`LiquidDialpadGrid`**:
  Expressive dialpad with `24.dp` squircle keys, Plus Jakarta Sans display numbers, Inter secondary letters, and haptic feedback.
- **`FloatingSearchGlassBar`**:
  Floating pill search bar (`29.dp` corner radius, `58.dp` height) with frosted blur backing and M3 action buttons.
- **`FloatingBottomTabDock`**:
  Floating pill tab bar (`34.dp` corner radius, `68.dp` height) with animated active pill indicator in `primaryContainer` tonal color.

### 3. Typography
- **Display**: Plus Jakarta Sans (`R.font.plus_jakarta_sans`)
- **Body & Labels**: Inter (`R.font.inter`)

### 4. Color Tokens
| Token | Role |
| --- | --- |
| `primary` | Brand accent and primary actions |
| `primaryContainer` | Active tab pill, active call control button |
| `onPrimaryContainer` | Text/icons inside primary container |
| `surfaceContainer` | Base cards and resting surfaces |
| `surfaceContainerHigh` | Floating frosted surfaces |
| `surfaceContainerHighest` | Elevated frosted cards and dialpad keys |
| `outlineVariant` | Hairline translucent borders |
| `glassBorderHighlight` | Subtle top specular rim highlight |
| `glassBorderSubtle` | Hairline bottom rim |

### 5. Performance Invariants
- `animateOrbs = false` on all list and utility screens (`MainScreen`, `DialpadScreen`, `SettingsScreen`, `ManageSpeedDialScreen`, `ConferenceScreen`).
- `animateOrbs = true` reserved for `CallScreen` during active calls.
- Geocoder lookups and T9 contact normalization run in background coroutines with LRU caching.
