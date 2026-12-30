# PD Depth Effect

Official source code for the **PD Depth Effect** Android application — a custom Android lock screen featuring on-device 3D depth effect segmentation, layered clock typography, parallax motion, real SIM carrier status, charging animation, live notification previews, and optional Open-Meteo city weather.

- **Developer:** Philipo Dickson
- **Application ID:** `com.aistudio.pdlockscreen.kqvzrm`
- **Namespace:** `com.example`
- **Version:** `1.0` (`versionCode = 1`)
- **Language:** Kotlin (Jetpack Compose, Material 3)
- **Original Repository:** `philipo618/LOCK` (migrated to a separate repository)

## Key Features

- **On-device Depth Segmentation:** Isolates foreground subjects using Google ML Kit Selfie Segmentation with a saliency fallback and manual mask touch-up editor.
- **Layered Lock Screen Studio:** Customize clock fonts (13 bundled open-source fonts), colors, overlap placement, scene parallax effects, blur, and lock screen shortcuts (torch and camera).
- **Real System Status:** Displays battery charging state, optional SIM carrier names (read-only via `READ_PHONE_STATE`), and in-memory notification previews via `NotificationListenerService`.
- **Optional Weather:** Manual city search powered by HTTPS requests to Open-Meteo (no GPS/location permissions).
- **Wake Listener Service:** Foreground service (`specialUse`) with `LockScreenActivity` (`showWhenLocked="true"`) that preserves the device's secure system Keyguard.
- **Adaptive UI:** Supports handheld and wider screens using Material 3 `NavigationBar` / `NavigationRail`, light/dark themes, and edge-to-edge layout.

## Project Configuration

| Setting | Value |
| --- | --- |
| `compileSdk` | `37` (minor `0`) |
| `targetSdk` | `37` |
| `minSdk` | `24` |
| Java / JVM target | `11` (JDK 21 toolchain) |
| AGP | `9.1.1` |
| Gradle Wrapper | `9.3.1` |
| Kotlin | `2.4.21` |
| KSP | `2.3.14` |
| Compose BOM | `2026.06.01` |

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App shell, tabs, sub-screen navigation
├── PDDepthApplication.kt            # Manual AppContainer DI wiring
├── data/                            # Depth segmentation, models, preferences, wallpaper, weather
├── lockscreen/                      # LockScreenActivity, LockScreenService, overlay UI, boot receiver
├── notifications/                   # In-memory repository & NotificationListenerService
├── system/                          # Battery, carrier, parallax sensor, permissions, torch/camera actions
├── ui/                              # Compose screens, components, theme, ViewModel
└── wallpaper/                       # DepthCompositionEngine (shared preview & lock-screen layout math)
```

## Local Build & Verification

Prerequisites: JDK 21 and Android SDK with API 37 platform and build-tools `37.0.0`.

> Do not commit `local.properties`, `.env`, `*.jks`, or `*.keystore` files.

```bash
# Run local unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Run Android lint checks
./gradlew :app:lintDebug

# Build debug APK
./gradlew :app:assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

## CI/CD (GitHub Actions)

Workflow: `.github/workflows/android-debug.yml`

- Runs on pushes to `main` / `master`, pull requests, and manual `workflow_dispatch` on `ubuntu-latest`.
- Validates Gradle wrapper files, runs `clean`, `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug`.
- Stages `app-debug.apk` with `SHA256SUMS.txt` and uploads it as artifact `PD-DEPTH-EFFECT-DEBUG`.
- **Optional Signed Release Builds:** Triggered manually via `workflow_dispatch` with `build_release = true`. Never falls back to debug signing, rejects `CN=Android Debug` certificates, verifies both APK (`apksigner`) and AAB (`jarsigner -verify -strict`) signatures, generates `SHA256SUMS.txt`, and deletes temporary signing material in an `if: always()` cleanup step.

### Required GitHub Actions Secrets (Release Builds Only)

| Secret Name | Description |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded official upload keystore (`.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |
| `EXPECTED_UPLOAD_CERT_SHA256` *(optional)* | Expected SHA-256 fingerprint of the official upload certificate for strict pinning |

## Privacy & Security

- Photos, depth masks, saved projects, and preferences remain on-device.
- Notifications are read only if the user grants Notification Access, kept strictly in memory, and never stored or transmitted.
- Optional `READ_PHONE_STATE` reads active SIM carrier name and slot index only (never phone numbers, IMEI, or call logs).
- Optional weather lookup sends only the searched city name and selected coordinates over HTTPS to Open-Meteo. No location/GPS permission is declared.
- On-device Google ML Kit Selfie Segmentation does not upload images, though the ML Kit SDK transmits encrypted diagnostic/performance telemetry.
- Secrets Gradle Plugin reads `.env` / `.env.example` (no API keys are required by default).
- Note: The public hosted privacy policy URL placeholder in `SettingsScreen.kt` should be updated prior to Play Store publication.

## Physical-Device Testing Checklist

Instrumented tests (`androidTest/`) and the following capabilities require a physical Android device to validate end-to-end:

- Screen off/on wake behavior and `LockScreenActivity` presentation over secure Keyguard.
- `SYSTEM_ALERT_WINDOW`, Notification Access, Battery Optimization exemptions, and boot restart behavior.
- Real ML Kit selfie segmentation accuracy, accelerometer parallax smoothness, flashlight toggle, camera shortcut launch, and dual-SIM carrier display.
