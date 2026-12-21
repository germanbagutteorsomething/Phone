# Fossify Phone - Agent Guide & Architecture Notes

## Overview
Fossify Phone (`germanbagutteorsomething/Phone`) is rewritten into pure **Jetpack Compose** with a unified **Material 3 Expressive + Frosted Glass Blur** design system.

---

## Design System: Material 3 Expressive + Frosted Glass
The UI combines Google's Material 3 Expressive design language with real-time frosted backdrop blur.

### Key Principles
1. **Gaussian Backdrop Blur (No Distorted Refraction)**:
   - Uses real-time GPU backdrop blur (`RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR)`) on Android 12+ (API 31+).
   - PrismalAGSL liquid lens warping, chromatic dispersion, and dome highlights have been removed in favor of clean, velvety frosted blur with zero visual distortion.
2. **Material 3 Expressive Shapes**:
   - Floating search bar: Pill shape (`RoundedCornerShape(29.dp)` / `CircleShape`).
   - Floating bottom tab dock: Expressive pill container (`RoundedCornerShape(34.dp)`).
   - Active navigation indicator: Expressive filled tonal pill (`RoundedCornerShape(26.dp)`) with smooth spring animation.
   - Cards and rows: Expressive rounded containers (`RoundedCornerShape(22.dp)` to `24.dp`).
   - Dialpad keys: Tactile squircles (`RoundedCornerShape(24.dp)`) with tactile spring bounce.
   - Call controls dock: Floating frosted glass container (`RoundedCornerShape(32.dp)`).
   - Dialog shells: Expressive rounded surface (`RoundedCornerShape(32.dp)`).
3. **Tonal Surface Hierarchy**:
   - `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`
   - `primaryContainer`, `onPrimaryContainer`, `secondaryContainer`, `onSecondaryContainer`
   - Frosted glass surfaces are tinted with semi-translucent M3 tonal containers and framed by subtle luminous rims (`outlineVariant` / `glassBorderHighlight`).
4. **Bundled Typography**:
   - Display/Headings: `Plus Jakarta Sans` (bundled locally in `app/src/main/res/font/plus_jakarta_sans.ttf`).
   - Body/Labels: `Inter` (bundled locally in `app/src/main/res/font/inter.ttf`).

---

## File Organization
```
app/src/main/kotlin/org/fossify/phone/
├── activities/
│   ├── MainActivity.kt        # Hosts MainScreen; implements MainScreenActions
│   ├── CallActivity.kt        # Hosts CallScreen; implements CallScreenActions
│   ├── DialpadActivity.kt     # Hosts DialpadScreen; pre-indexed T9 search
│   ├── SettingsActivity.kt    # Hosts SettingsScreen
│   ├── ManageSpeedDialActivity.kt
│   ├── ConferenceActivity.kt
│   └── SimpleActivity.kt
├── compose/
│   ├── glass/
│   │   └── LiquidGlassEngine.kt  # LiquidGlassBackdropContainer, LiquidGlassSurface, LiquidGlassCard, LiquidGlassCircleButton
│   ├── theme/
│   │   └── PhoneLiquidTheme.kt   # PhoneThemeColors, M3 colorScheme, typography, shapes
│   ├── components/
│   │   ├── ContactAvatar.kt      # Cached avatar rendering & color initials
│   │   ├── LiquidDialpadGrid.kt  # Expressive dialpad keys with haptics & spring physics
│   │   ├── LiquidGlassDialogs.kt # M3 Expressive dialogs (sort, filter, tabs, confirm, export)
│   │   └── LiquidTopBar.kt       # Expressive floating frosted glass top bar
│   └── screens/
│       ├── MainScreen.kt         # Floating search bar, floating bottom tab dock, pager
│       ├── MainTabItems.kt       # ContactsTab, FavoritesTab, RecentsTab, fast scroller
│       ├── DialpadScreen.kt      # T9 matching list, adaptive dialed number display, call button
│       ├── CallScreen.kt         # Caller hero, status pill, control dock, in-call dialpad, swipe/button answer
│       ├── SettingsScreen.kt     # M3 Expressive setting action & switch cards
│       ├── ManageSpeedDialScreen.kt
│       └── ConferenceScreen.kt
```

---

## CI & Build System
- **Keystore / Signing in CI**:
  - `debug.keystore` is validated by Gradle `validateSigningDebug`.
  - In GitHub Actions (`.github/workflows/release.yml`), `keytool -genkeypair` automatically generates `debug.keystore` if absent or empty, guaranteeing reliable release builds.
- **Verification**:
  - Run `compile_applet` to verify compilation.
  - Never run `adb` or instrumented tests (the environment has no emulator).
