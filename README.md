# Helium Orbit

A minimalist, one-tap arcade reflex game for Android built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features
- **Dual-Ring Orbit Controls**: Tap anywhere to snap between the inner and outer orbit rings; long-press (or tap the bottom pill) to reverse orbit direction.
- **Neon Canvas Rendering**: Custom Jetpack Compose `Canvas` with glowing trails, pulsing hazard arcs, particle bursts, and subtle screen shake.
- **Combo & Scaling Difficulty**: Chain golden spark pickups to push your multiplier higher while crimson hazards speed up and tighten.
- **Local High Score & Haptics**: Saves your best score locally with `SharedPreferences` and triggers tactile feedback on dashes, pickups, and collisions.
- **Zero-Binary CI Build**: Includes a GitHub Actions workflow (`.github/workflows/android.yml`) that compiles and uploads a debug APK artifact.

## Building
### GitHub Actions
Open the **Actions** tab, select **Build Android Debug APK**, and download the generated `helium-orbit-debug-apk` artifact after the run finishes.

### Android Studio
1. Open the repository folder in Android Studio.
2. Sync Gradle (`AGP 8.5.2`, `Kotlin 1.9.24`, `compileSdk 34`, `minSdk 24`).
3. Run the `app` configuration on an emulator or Android device.

Built for the `@googlegeminihelium` account.
