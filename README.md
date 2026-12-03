# ByteTelly: data usage monitor for Android TV and Google TV

[![Build](https://github.com/PasinduYeshan/bytetelly/actions/workflows/android.yml/badge.svg)](https://github.com/PasinduYeshan/bytetelly/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/PasinduYeshan/bytetelly)](https://github.com/PasinduYeshan/bytetelly/releases/latest)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Know every byte your TV uses.** Website: [bytetelly.yeshandev.com](https://bytetelly.yeshandev.com)

ByteTelly is a free, open-source **network usage monitor for Android TV and Google TV**. See how much
internet data each app uses (Netflix, YouTube, Prime Video and the rest), watch your TV's live download and
upload speed, and look back over 90 days of daily history. Useful on capped broadband, mobile hotspots and
metered connections, or just to find out what your TV is doing.

It is privacy-first: ByteTelly has no internet permission, no accounts, no ads and no tracking. Everything
stays on the TV. No root and no VPN needed.

![ByteTelly dashboard on Google TV: live download and upload speed, today's total, and Netflix and Apple TV as the top apps](docs/screenshots/dashboard.png)

| Applications | History |
|---|---|
| ![Per-app data usage on Android TV: Netflix, Apple TV, Crunchyroll and YouTube, with a 7-day chart for Netflix](docs/screenshots/applications.png) | ![90 days of TV data usage split by month, with daily averages](docs/screenshots/history.png) |

## Features

- **Live speed:** download and upload speed for the whole TV, with a 60-second graph.
- **Data usage per app:** today, 7 days, this month, 30 days or 90 days. Sort by total, download, upload or
  name. A preview panel shows the selected app's split and its last 7 days.
- **History:** today, yesterday, 7 and 30 days, this month and last month, plus a 90-day chart split by
  month with each month's total and daily average.
- **App details:** 90 days of daily usage for any app.
- **Made for the remote:** every screen works with the D-pad, and Back always takes you somewhere sensible.
- **Light:** about 2–3% of one CPU core while the dashboard is open, and nothing at all once you leave it.

## Install on Android TV or Google TV

ByteTelly is not on Google Play yet. Install the APK from the
[latest release](https://github.com/PasinduYeshan/bytetelly/releases/latest) in one of two ways.
It needs Android TV 7.0 or newer.

### Option A: on the TV, no computer needed

1. On the TV, install **Downloader** (by AFTVnews) from Google Play.
2. Allow it to install apps: **Settings → Apps → Security & restrictions → Unknown sources →
   Downloader**. The menu names vary a little by TV brand; Downloader also asks for this the first time.
3. Open Downloader and enter:
   `https://github.com/PasinduYeshan/bytetelly/releases/latest/download/ByteTelly.apk`
4. Select **Install**, then **Open**.

### Option B: from a computer with adb

You need the [Android platform tools](https://developer.android.com/tools/releases/platform-tools) (`adb`)
and the TV on the same network as the computer.

1. On the TV, open **Settings → System → About** (older TVs: **Settings → Device Preferences → About**)
   and select **Android TV OS build** seven times until it says you are a developer.
2. In **Developer options**, turn on **USB debugging** (some TVs call it **Network debugging** or
   **Wireless debugging**).
3. Find the TV's IP address under **Settings → Network & Internet →** your network, then:

```bash
adb connect 192.168.1.50:5555
```

Use your TV's IP address. Accept **Allow USB debugging?** on the TV the first time, choosing **Always
allow from this computer**. "Connection refused" means debugging is not on yet. If your TV shows a pairing
code instead, run `adb pair <ip>:<port>` with that code first.

4. Download `ByteTelly.apk` from the latest release and install it:

```bash
adb install -r ByteTelly.apk
```

### First launch: allow Usage Access

Open ByteTelly from the TV's app list (on Google TV: **Apps → See all apps**). Live speed works straight
away. For per-app data, select **Open Usage Access settings** and turn ByteTelly on. Some TVs have no such
screen; then run this from a computer once and reopen the app:

```bash
adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS allow
```

To uninstall, use the TV's app settings or `adb uninstall com.yeshandev.bytetelly`.

## FAQ

**Can ByteTelly show data usage per app on Android TV?**
Yes. It reads the per-app network history Android already keeps, for up to about 90 days.

**Does it need root or a VPN?**
No. It uses Android's own statistics. A Live Mode with per-app live speed, using a local VPN that stays on
the TV, is planned.

**Why is Ethernet usage missing from the per-app numbers?**
Android's public statistics API reports Wi-Fi and mobile data, not Ethernet. On Ethernet, ByteTelly still
shows live speed and tells you per-app history is not available. Details: [docs/monitoring.md](docs/monitoring.md).

**Why do today's per-app numbers lag a little?**
Android saves per-app usage in 2-hour blocks and writes it periodically, so the last few minutes can show
up late.

**Does ByteTelly send my data anywhere?**
No. It has no internet permission, so it cannot. It sees byte counts only, never what you watch.
See the [privacy policy](docs/privacy.md).

**Which TVs does it work on?**
Android TV and Google TV devices running Android 7.0 or newer. It is tested on a TCL Google TV (Android 14).

## Build from source

```bash
cd android && ./gradlew assembleDebug
```

The APK is `android/app/build/outputs/apk/debug/app-debug.apk`. See [CONTRIBUTING.md](CONTRIBUTING.md) for
tests and lint, and [docs/testing-on-tv.md](docs/testing-on-tv.md) for the TV test checklist.

Android compiles a sideloaded app during its first idle maintenance, so ByteTelly can feel slower for the
first day. To compile it straight away: `adb shell cmd package compile -m speed-profile -f com.yeshandev.bytetelly`.

## Documentation

- [Architecture](docs/architecture.md): components, data flow, roadmap
- [Monitoring](docs/monitoring.md): data sources, accuracy and limits
- [Live Mode networking engine](docs/networking-engine.md): research and plan
- [Performance](docs/performance.md): targets, method, measurements
- [Privacy policy and threat model](docs/privacy.md)
- [Architecture decision records](docs/adr/)

## License

[Apache License 2.0](LICENSE)
