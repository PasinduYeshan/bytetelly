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

### Compilation matters more than code

Same scripted path (`benchmarks/tv-ui-bench.sh`: Dashboard idle, scroll Applications, History,
Settings), release build, same TV:

| How Android compiled the app | Janky frames | Median / p99 frame | Cold start |
|---|---|---|---|
| Not compiled (a sideloaded app before idle maintenance) | 3.3% | 18 / 77 ms | 1143 ms |
| Profile-guided (`speed-profile`, what Android does by itself later) | 1.2% | 8 / 44 ms | 616 ms |
| Fully ahead of time (`speed`) | 0.9% | 18 / 36 ms | 816 ms |

Cold-start numbers vary by a few hundred milliseconds between runs. A baseline profile covering all
of ByteTelly's own classes was also tried: after a fresh install and one idle compile it made no
measurable difference (1.2% vs 1.4% janky frames), because the profiles Compose ships already cover
the hot code. It was not kept. Play Store installs are compiled at install time; sideloaders can
run `adb shell cmd package compile -m speed-profile -f com.yeshandev.bytetelly`.

There is no Rust in the app yet. Passive Mode spends its time drawing the UI, not computing, so a
native engine would not make it faster; Rust is reserved for Live Mode's packet forwarding.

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

`benchmarks/tv-ui-bench.sh <adb-serial> <label>` runs the UI benchmark above. Live Mode benchmarks will join it in Phase 2.
