# Tiho 1.0.0 Verification

Date: November 28, 2026. Package: `app.tiho.launcher`. Minimum Android: 8.0 (API 26), target SDK: 36.

## Build and signing

- Release APK built with R8 and resource shrinking, signed with a persistent local RSA key; v2 and v3 signature schemes verified with `apksigner`.
- APK SHA-256: `048ffb58b2db0b5cc5e07ef565ad396a6a83fdfcc37cb9fbcf4d6b81bc3f7208`.
- The APK is not debuggable and does not request internet access. The test widget app is packaged separately and excluded from the APK.
- `testDebugUnitTest`: 7 tests, 0 failures, 0 skipped.
- `lintRelease`: 0 errors, 10 warnings. Warnings are not globally suppressed; they cover dependency/version updates and localizable text formatting.
- `StateChecks` on Android 15: 26 passing checks against real Android storage and JSON. Verified atomic rejection of invalid imports, Unicode handling, favorite ordering and deduplication, preferences, preserving pending widget bindings, keeping local widget IDs on import, and excluding those IDs on export. Instrumentation runs on a debug build with isolated preferences.

## UI verification

On a dedicated Android 8.0 AOSP emulator (720×1280, 280 dpi) with the signed release build, the following passed:

- Onboarding, favorites, search, launching an app, renaming, searching by the previous name, hiding and restoring an app, and state persistence after process death.
- Real App Widgets: Android bind permission, RemoteViews clicks and updates, persistence after restart, home-screen placement, resizing, mandatory configuration, cancellation, and removal.
- Separate pending-configuration check: the launcher process was killed with `SIGKILL` and verified gone; after saving in the provider app, a new launcher process restored the result. This was not simulated with Activity recreation.
- Widget with a real `RemoteViewsService` and 30 rows: the list scrolls inside the widget without the page intercepting its gesture, while dragging outside the widget still scrolls the page.
- External pin requests for shortcuts and widgets; launching and removing a shortcut without uninstalling its app.
- Light and dark themes, Russian and English interfaces, system font scale 1.5, and landscape orientation. Screenshots were visually reviewed.
- JSON export via the system file picker, changing theme afterward, and importing via the system file picker: the saved theme was restored and local widget bindings remained active.
- Installing an updated APK with the same signature preserved settings and widgets.

The final appearance, pinning, and backup checks ran on the APK with the SHA-256 above. The baseline checks and Android 8 widget lifecycle checks ran before two final changes: moving file I/O to a background thread and fixing the selected accent color indicator.

On Android 15 Google APIs (API 35, 720×1280, 280 dpi), the final signed APK re-ran the full basic UI suite: onboarding, favorites, search, app launch, rename, hide/restore, and persistence after process death. System insets and navigation bars were checked on screenshots. Log: `artifacts/smoke-api35-final-basic.log`.

On the same Android 15 emulator, the final APK passed the full widget suite: binding, interactive taps, persistence after process death, home placement, resizing, canceling mandatory configuration, completing configuration after a real `SIGKILL`, and removal. Log: `artifacts/smoke-api35-final-widgets.log`. No app exceptions appear in `artifacts/android-runtime-api35.log`.

Logs in `artifacts/`: `smoke-api26-basic.log`, `smoke-api26-widgets.log`, `smoke-config-process-death.log`, `smoke-scroll.log`, `smoke-appearance.log`, `smoke-pins.log`, `smoke-backup.log`, `state-checks-api35.log`. No app exceptions were found in Android 8 `AndroidRuntime` logs after the runs.

## Verification boundaries

Physical phones, OEM skins (Samsung/Xiaomi/etc.), managed work profiles with corporate policies, TalkBack, and arbitrary third-party widgets were not tested. Emulator runs do not replace testing on a real device with your favorite widgets. Dedicated Android Private Space UI is not implemented. The system recents screen is not replaced.

The app has not been published to app stores. The signing key resides in the local `.keys/` directory; the source archive intentionally excludes keys, passwords, SDKs, build caches, and local paths. Keep the existing key for future in-place APK updates.
