# AGENTS.md

## Project Overview
- **Project**: `BMS Monitor` (Android app, single-module Gradle project: `:app`)
- **Language/Stack**: Kotlin, Jetpack Compose, AndroidX Lifecycle, Coroutines, Kotlin Serialization
- **Primary domain**: Bluetooth LE battery-management-system (BMS) monitoring, recording, and visualization

## Module & Code Layout
- `app/src/main/java/de/drick/bmsmonitor/`
  - `ui/` — Compose screens, navigation/state switching (`MainActivity`, `MainViewModel`, detail/recordings views)
  - `bluetooth/` — BLE scanner/service integration
  - `bms_adapter/` — protocol adapters and decoders (`jk_bms`, `yy_bms`, shared abstractions)
  - `repository/` — persistence/repository layer for devices and recordings
  - root package files (`location_monitor.kt`, `recording_service.kt`) — background/location recording workflows
- `app/src/main/java/de/drick/compose/permission/` — reusable Compose permission/Bluetooth state wrappers
- `app/src/main/assets/` — BLE/GATT metadata JSON assets
- `app/src/test/` and `app/src/androidTest/` — unit and instrumentation tests

## Build & Test Commands
Run from project root:
- Build debug app: `./gradlew :app:assembleDebug`
- Unit tests: `./gradlew :app:testDebugUnitTest`
- Instrumentation tests (connected device/emulator required): `./gradlew :app:connectedDebugAndroidTest`
- Lint: `./gradlew :app:lintDebug`

## Environment & Secrets
The project expects Mapbox tokens via environment variables or `local.properties`:
- Runtime token (`app/build.gradle.kts` -> `BuildConfig.MAPBOX_TOKEN`):
  - env: `MAPBOX_TOKEN`
  - fallback: `local.properties` key `MAPBOX_TOKEN`

If tokens are missing runtime map functionality may be unavailable.

## Android-Specific Notes
- SDK config (`app/build.gradle.kts`): `minSdk=21`, `targetSdk=35`, Java/Kotlin target `17`
- Main runtime flow starts in `ui/MainActivity.kt` and routes through `MainViewModel` screen state
- BLE and location permissions are split by API level in `AndroidManifest.xml` and mirrored in Compose permission logic
- Background recording uses a foreground service (`BackgroundRecordingService`) with location/connected-device service types

## Contribution Guidelines for Agents
- Keep changes minimal and localized to the relevant package/layer
- Preserve existing file naming and style conventions (snake_case Kotlin filenames are used in this repo)
- Prefer extending existing repository/service/viewmodel patterns over introducing new architectural layers
- When changing behavior in protocol decoding, scanner logic, repositories, or viewmodel transitions, add/update focused tests where practical
- Do not commit secrets; keep tokens only in environment variables or local untracked config
