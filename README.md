# ByteTelly

**Know every byte your TV uses.**

ByteTelly is an open-source, privacy-first network usage monitor for Android TV and Google TV. It
shows how much data each app uses and how fast the TV is downloading right now. It runs entirely on
the device with no accounts, ads, analytics or servers.

| Dashboard | Applications | App details |
|---|---|---|
| ![Dashboard](docs/screenshots/dashboard-emulator.png) | ![Applications](docs/screenshots/applications-emulator.png) | ![Details](docs/screenshots/details-emulator.png) |

<sub>Screenshots from an emulator; TV-hardware screenshots will replace them.</sub>

## Status

**Phase 1: Passive Mode MVP.** Builds and passes unit tests and lint. Verified on an Android 14 emulator;
not yet tested on TV hardware.

What works:

- Live download and upload speed for the whole device, with a 60-second activity graph.
- Per-app data use for today, 7 days and 30 days, sortable and filterable, with icons.
- App details with daily usage for 30 days.
- History: today, yesterday, 7 and 30 days, and a daily chart.
- Usage Access onboarding, including an adb fallback for TVs without the settings screen.
- Full D-pad navigation with focus that survives data refreshes.

What Passive Mode cannot do (Android limits, explained in [docs/monitoring.md](docs/monitoring.md)):

- **Per-app live speed.** That needs Live Mode (local VPN), planned for Phase 2–3.
- **Ethernet per-app history.** Android's public statistics API only reports Wi-Fi and mobile. On
  Ethernet, ByteTelly shows live device speed and says per-app history is not exposed.
- Per-app numbers are delayed and recorded in 2-hour blocks.

## Build

```bash
cd android && ./gradlew assembleDebug
```

See [CONTRIBUTING.md](CONTRIBUTING.md) for tests, install and the Usage Access adb command.

## Documentation

- [Architecture](docs/architecture.md): components, data flow, phase plan
- [Monitoring](docs/monitoring.md): data sources, accuracy and limits
- [Live Mode networking engine](docs/networking-engine.md): research and spike plan
- [Performance](docs/performance.md): targets, method, measurements
- [Privacy policy and threat model](docs/privacy.md)
- [Architecture decision records](docs/adr/)

## License

[Apache License 2.0](LICENSE)
