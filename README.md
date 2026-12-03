# ByteTelly

**Know every byte your TV uses.**

ByteTelly is an open-source, privacy-first network usage monitor for Android TV and Google TV. It
shows how much data each app uses and how fast the TV is downloading right now. It runs entirely on
the device with no accounts, ads, analytics or servers.

![ByteTelly dashboard on a TCL Google TV](docs/screenshots/dashboard.png)

## Status

**Phase 1: Passive Mode MVP.** Builds and passes unit tests and lint. Tested on a TCL Google TV (Android 14).

What works:

- Live download and upload speed for the whole device, with a 60-second activity graph.
- Per-app data use for today, 7 days, this month, 30 days and 90 days (as far back as Android keeps it), sortable and filterable, with icons.
- App details with daily usage for 90 days.
- History: today, yesterday, 7 days, this month, last month and 90 days, with a daily chart.
- Usage Access onboarding, including an adb fallback for TVs without the settings screen.
- Full D-pad navigation with focus that survives data refreshes.

What Passive Mode cannot do (Android limits, explained in [docs/monitoring.md](docs/monitoring.md)):

- **Per-app live speed.** That needs Live Mode (local VPN), planned for Phase 2–3.
- **Ethernet per-app history.** Android's public statistics API only reports Wi-Fi and mobile. On
  Ethernet, ByteTelly shows live device speed and says per-app history is not exposed.
- Per-app numbers are delayed and recorded in 2-hour blocks.

## Install on Android TV or Google TV

ByteTelly is not on Google Play yet, so you install it from a computer with `adb`. You need Android TV 7.0
or newer, the [Android platform tools](https://developer.android.com/tools/releases/platform-tools)
(`adb`) on your computer, and the TV and computer on the same network.

If you installed Android Studio, `adb` is already on your computer but may not be on your PATH. On macOS:

```bash
echo 'export PATH="$HOME/Library/Android/sdk/platform-tools:$PATH"' >> ~/.zshrc && source ~/.zshrc
```

### 1. Get the APK

Either build it:

```bash
cd android && ./gradlew assembleDebug
```

The APK is `android/app/build/outputs/apk/debug/app-debug.apk`.

Or download the `bytetelly-debug` artifact from the latest successful run on the repository's
**Actions** tab and unzip it.

### 2. Turn on debugging on the TV

1. Open **Settings → System → About** (on older Android TV: **Settings → Device Preferences → About**).
2. Select **Android TV OS build** (or **Build**) seven times, until it says you are a developer.
3. Go back to **System** (or **Device Preferences**) → **Developer options** and turn on **USB debugging**.
   Some TVs instead call it **Network debugging** or **Wireless debugging**.
4. Find the TV's IP address under **Settings → Network & Internet →** your network.

### 3. Connect and install

```bash
adb connect 192.168.1.50:5555
```

Use your TV's IP address. "Connection refused" means debugging is not turned on yet. The first time, the TV asks **Allow USB debugging?**: choose **Always allow
from this computer**, then run the command again. If your TV uses **Wireless debugging** with a pairing
code instead, run `adb pair <ip>:<pairing port>` with the code shown on the TV, then `adb connect`
to the address shown on that screen.

```bash
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

### 4. Open it and allow Usage Access

ByteTelly appears in the TV's app list (on Google TV: **Apps → See all apps**). Open it. Live speed
works straight away. For per-app data, select **Open Usage Access settings** and turn ByteTelly on.
If your TV has no such screen, run this instead and reopen the app:

```bash
adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS allow
```

Optional: Android compiles a sideloaded app during its first idle maintenance, so ByteTelly can feel
slower for the first day. To compile it straight away:

```bash
adb shell cmd package compile -m speed-profile -f com.yeshandev.bytetelly
```

To check that everything works, follow the [TV test checklist](docs/testing-on-tv.md).

### Uninstall

Uninstall it from the TV's app settings, or run:

```bash
adb uninstall com.yeshandev.bytetelly
```

## Build from source

See [CONTRIBUTING.md](CONTRIBUTING.md) for tests and lint.

## Documentation

- [Architecture](docs/architecture.md): components, data flow, phase plan
- [Monitoring](docs/monitoring.md): data sources, accuracy and limits
- [Live Mode networking engine](docs/networking-engine.md): research and spike plan
- [Performance](docs/performance.md): targets, method, measurements
- [Privacy policy and threat model](docs/privacy.md)
- [TV test checklist](docs/testing-on-tv.md)
- [Architecture decision records](docs/adr/)

## License

[Apache License 2.0](LICENSE)
