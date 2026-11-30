# Contributing

## Build

Requirements: JDK 17 and the Android SDK (platform 36). Rust is not needed until Phase 2.

```bash
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Install on a TV or emulator with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. To grant
Usage Access without the Settings screen:

```bash
adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS allow
```

## Rules

- Put logic that does not need Android in `core` and cover it with JVM unit tests.
- Every number shown to users needs a `DataSource`. Never present Android history as live data, never
  add totals from different sources, and show unsupported transports instead of hiding them.
- No new dependency without a note on its size, runtime cost and license (see ADR 0005).
- Update `docs/` in the same change as the behavior it describes. Record significant decisions as an ADR.
- Performance claims need measurements in `docs/performance.md`.
- Test D-pad navigation for any UI change: every action reachable, focus visible, focus not lost on refresh.
