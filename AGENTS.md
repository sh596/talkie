# Repository Guidelines

## Project Structure & Module Organization
- Android app module under `app/` with sources in `app/src/main/java`, resources in `app/src/main/res`, and JNI/native bits in `app/src/main/jni` and `app/src/main/jniLibs`.
- Top-level Gradle build files at `build.gradle`, `settings.gradle`; module-level configs in `app/build.gradle` and `gradle.properties`.
- Third-party libraries and native artifacts live in `libs/` and `app/libs/`; keep new binaries versioned and documented.

## Build, Test, and Development Commands
- `./gradlew assembleRelease` — build release APK (signing configured via existing keystore files).
- `./gradlew assembleDebug` — build debug APK for local installs.
- `./gradlew test` — run unit tests (module-level JVM tests).
- `./gradlew connectedAndroidTest` — run instrumented tests on a device/emulator.

## Coding Style & Naming Conventions
- Java sources use 4-space indentation, brace-on-same-line style as seen in `MainActivity.java` and `TalkieService.java`.
- Class names are PascalCase; methods/fields are camelCase; constants are `UPPER_SNAKE_CASE`.
- Keep resources prefixed by feature (e.g., `tk_*` for talkie UI). Keep strings in `res/values/strings.xml`.
- For native/CMake scripts, mirror existing layout in `app/src/main/java/net/sourceforge/lame/CMakeLists.txt`.

## Testing Guidelines
- Prefer JVM tests for pure logic; instrumented tests for platform-dependent flows (Bluetooth, audio, or services).
- Name tests with descriptive methods (e.g., `shouldStartBleClientWhenAddressMatches`). Place unit tests under `app/src/test/java` and instrumented under `app/src/androidTest/java`.
- Run `./gradlew test` before submitting; add device/emulator coverage for Bluetooth/audio changes when feasible.

## Commit & Pull Request Guidelines
- Use concise commit subjects in imperative mood (e.g., "Fix BLE scan resume on resume").
- In PRs, include: summary of changes, testing evidence (`./gradlew test` output, emulator/device steps), and screenshots/GIFs for UI tweaks.
- Link related issues or tickets; call out risk areas (audio routing, wake locks, BLE permissions) and rollback plan if applicable.

## Security & Configuration Tips
- Do not commit secret keys or keystores; `newKeyStore.jks` is already present—avoid rotating without updating CI signing configs.
- Bluetooth and overlay permissions vary by API level; test flows on Android 12+ for `BLUETOOTH_SCAN/CONNECT` and on Android 14 broadcast registration rules.
