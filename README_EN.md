# Wishlist

> **44.75 KB** · Zero dependencies · Zero permissions · Pure Material Design 3 Wishlist app for Android

[简体中文](README.md)

Wishlist is a minimal, modern, offline wishlist app written purely in Java against the Android Framework APIs—with no AppCompat, Material Components, Kotlin stdlib, Compose, or third-party dependencies. After R8 shrinking and `aapt2 optimize`, the signed APK is only **45,820 bytes (44.75 KB)**.

## Features

- **Faithful Material Design 3**
  - **Dynamic Color**: Uses Android 14+ semantic roles (`system_primary_*`, `system_surface_container_*`, etc.), derives tonal palettes on Android 12–13, and falls back to the MD3 Baseline palette (`#6750A4`) on Android 8–11.
  - **Light & Dark Theme**: Automatically follows system theme with flash-free cold-start window backgrounds.
  - **Edge-to-Edge**: Transparent system bars with automatic icon contrast, cutout handling, and IME inset adjustments.
  - **Crafted MD3 Components**: Scroll-under tinting top app bar, tabular numerals (`tnum`), notched floating-label Outlined Text Fields, drag-to-dismiss Modal Bottom Sheet, filter chips, ripples, Emphasized motion curves, and monochrome themed adaptive icons.
- **Simple & Practical**
  - Centered bottom `+ Add wish` Extended FAB to add items with custom **name** and **price** (stored in integer cents to avoid floating-point errors).
  - Tap the top summary card (when pending items exist) to toggle between **To buy total** and **Bought total** with live count badges and complementary captions.
  - Filter by `All` / `To buy` / `Bought`, check items off with haptic feedback, tap to edit or delete.
  - Swipe left or right to delete with an `Undo` MD3 Snackbar.
  - Overflow menu for sorting (newest, price high→low, price low→high) and clearing bought items with a confirmation dialog.
- **Ultra-Tiny & Privacy-First**
  - **Zero permissions requested**. All data stays locally in `SharedPreferences` (JSON).
  - Vector-only icons and drawables (no PNG assets).
  - Built-in Simplified Chinese (default) and English (`values-en`) strings.

## Build (Windows PowerShell)

No Gradle required—builds directly with JDK 17+ and Android SDK tools (`platforms;android-35`, `build-tools;35.0.0`, `cmdline-tools;latest`).

Set `JAVA_HOME` and `ANDROID_HOME`, then run:

```powershell
# Builds with a local debug keystore into dist/Wishlist.apk
.\build.ps1

# Or supply your own release keystore via environment variables
$env:KEYSTORE_PATH = "C:\path\to\your-release.keystore"
$env:KEYSTORE_PASS = "your-store-password"
$env:KEY_ALIAS     = "your-key-alias"
$env:KEY_PASS      = "your-key-password"
.\build.ps1
```

Never commit `.keystore` or `.jks` files (already ignored by `.gitignore`).

## License

[MIT License](LICENSE)
