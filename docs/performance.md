# Performance

Performance is a product requirement. Claims here are limited to what has been measured.

## Targets (provisional, to be checked on TV hardware)

| Metric | Target |
|---|---|
| Idle background CPU | about 1% or lower |
| Background memory | under 40 MB PSS where practical |
| Throughput loss (Live Mode) | under 5% |
| Dashboard refresh | 1 s |
| Background UI rendering | none |
| 4K streaming | no noticeable impact |

## Measured so far

Phase 1 (Passive Mode), **debug build on an arm64 phone emulator (API 34)**, measured 2026-11-30. An
emulator is not a TV and a debug build is slower and larger than release, so these numbers are only a
baseline. They are not results.

| Measurement | Value | How |
|---|---|---|
| Release APK size (unsigned, R8 + resource shrinking) | 1.05 MB | `./gradlew assembleRelease` |
| PSS, dashboard visible | 69 MB | `dumpsys meminfo` |
| CPU, dashboard visible (1 Hz sampling and graph) | 2–3% of one core | `top -d 5` |
| CPU, app in background | 0 (process CPU time unchanged over 15 s) | `top -d 5` |

### Android TV hardware

TCL Smart TV Pro (Google TV, Android 14 / API 34, 4-core 32-bit ARM, 2.4 GB RAM, 960×540 dp),
measured 2026-12-03 over Wi-Fi.

| Measurement | Debug build | Release build |
|---|---|---|
| Janky frames (`dumpsys gfxinfo`, about a minute of navigating every screen) | 42% | 12% |
| Frame time median / p90 / p99 | 34 / 125 / 750 ms | 10 / 32 / 150 ms |
| PSS, app in foreground | 105 MB | 75–79 MB (27 MB of it is graphics buffers) |
| CPU, Dashboard visible | | 2–3% of one core (the TV has four) |
| CPU, other tabs or app in background | | 0 |
| After **Exit** | | No activity left; process cached by Android with 0 CPU; every network callback released |

The release build was measured in its first minutes after install, before Android had compiled it
ahead of time, so frame times should improve with use. A baseline profile would make the first run
fast as well; it is the next step if the remaining jank is noticeable.

The emulator result confirms the design: sampling stops when the dashboard is not visible. The
foreground PSS is mostly the Compose runtime and debug overhead. It must be measured again with a
release build on TV hardware before it is compared with the 40 MB target, which is a background
(Live Mode service) target anyway.

## Method (for every phase)

1. Device: one low-end TV (for example a 2 GB Android TV box) and one Google TV device. Record the model,
   Android version and build.
2. Build: release, R8 on, installed from the APK.
3. Scenarios: monitoring off; Passive Mode with the dashboard visible; Passive Mode in background; Live
   Mode (Phase 2+); PCAPdroid with the same workload for comparison.
4. Tools: `dumpsys meminfo <pkg>` (PSS, native heap) every minute; `dumpsys cpuinfo` and `top`;
   Perfetto traces for frame timing and scheduling; `iperf3` against a LAN server for throughput, latency
   and loss; a 12-hour soak for memory growth.
5. Report the median and p95 of at least three runs, with the commands used, in this file.

`benchmarks/` will hold the scripts once Phase 2 starts.
