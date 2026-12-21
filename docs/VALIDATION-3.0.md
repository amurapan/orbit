# Tiho 3.0.0 · Orbit Verification

Package `app.tiho.launcher`, version code 7 (`versionName 3.0.0`). Min API 26, target API 36.

## Build and signing

- On JDK 17, `:app:assembleRelease`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:widget-fixture:assembleDebug`, `:app:testDebugUnitTest`, and `:app:lintRelease` (0 errors) succeeded. The release APK enables R8 (`minifyEnabled true`) and resource shrinking (`shrinkResources true`).
- `zipalign` and `apksigner` completed for [tiho-3.0.0.apk](../artifacts/tiho-3.0.0.apk). The SHA-256 certificate fingerprint matches versions 1.4.0 and 2.0.0. The APK checksum is recorded in [SHA256SUMS](../artifacts/SHA256SUMS).
- On the `Tiho_API35` emulator (Android 15), upgrading `tiho-3.0.0.apk` (version code 7) over `2.0.0` (version code 6) without clearing data and launching `MainActivity` were verified.

Certificate SHA-256 fingerprint:

```text
5b2fc871bec0ce5abadd88a85f5d1199e9bedb691f1b89dd7c6335678a4706f2
```

`artifacts/tiho-3.0.0.apk` checksum:

```text
986dfab53d250cacc39542fae6588daa27c03fa03148d46c3a004f6968d55858
```

## Automated checks

- 18 JUnit unit tests (`:app:testDebugUnitTest`):
  - 11 search tests ([SearchTest](../app/src/test/java/app/tiho/launcher/SearchTest.java)): exact match, prefix, original name after rename, diacritics, Cyrillic, transliteration, and keyboard layout mapping.
  - 7 orbit tests ([OrbitTest](../app/src/test/java/app/tiho/launcher/OrbitTest.java)): 6-direction detection, cancel in center, hysteresis near sector boundaries, preserving slots across add/remove, collapsing empty pages, swapping slots, and randomized invariant checks.
- All 69 instrumented checks in [StateChecks](../app/src/androidTest/java/app/tiho/launcher/StateChecks.java) passed on an Android 15 emulator (`Tiho_API35`) using isolated preferences: initial favorite seeding, empty favorites, ordering, work profile handling, JSON migration and restore (including `orbitSlots`), rejecting corrupted backups without partial writes, widget bindings, EXIF photo rotation, deferred refresh, and label typography checks.

## How to reproduce

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" :app:testDebugUnitTest :app:lintRelease :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.tiho.launcher.test/app.tiho.launcher.StateChecks
```

To build the signed release APK:

```bash
JAVA_HOME=/path/to/jdk-17 bash scripts/build-release.sh
```

## Verification boundaries

- Build 3.0.0 was not run on a physical device, under managed work-profile policies, or on Android 8.0 (`Tiho_API26`) in this session.
- Dedicated automated UI scripts for Orbit (`scripts/orbit-*.py`) were not created; earlier 3.0.0 screenshots are saved in `artifacts/orbit-*.png`.
