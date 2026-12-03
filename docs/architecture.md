# Architecture

ByteTelly has two monitoring modes behind one interface. Passive Mode (shipped) reads Android's own
network statistics. Live Mode (planned) will run a local `VpnService` with a Rust forwarding engine.
The UI depends only on the interface, so it does not know which mode produced a number. It does see
each number's `DataSource`, so it can label it.

```mermaid
flowchart TD
    Apps[Apps on the TV]
    subgraph Android
        NSM[NetworkStatsManager<br/>per-app history]
        TS[TrafficStats<br/>device counters]
        CM[ConnectivityManager<br/>transport]
        VPN[VpnService<br/>Live Mode only]
    end
    subgraph ByteTelly
        PM[PassiveMonitor]
        LM[LiveMonitor<br/>planned]
        R[Rust engine<br/>planned]
        UM{{UsageMonitor interface}}
        VM[ViewModels]
        UI[Compose for TV]
        DB[(Room<br/>planned, Phase 3)]
    end
    Net[(Internet)]

    Apps --> NSM & TS
    NSM --> PM
    TS --> PM
    CM --> VM
    Apps -. Live Mode .-> VPN
    VPN <-.-> R
    R <-.-> Net
    R -.-> LM
    PM --> UM
    LM -.-> UM
    UM --> VM --> UI
    LM -.-> DB -.-> VM
```

## Code layout (Phase 1)

One Gradle module, `android/app`, split into packages:

| Package | Contents | Android dependency |
|---|---|---|
| `core` | Models, `UsageMonitor` interface, unit formatting, time ranges, rate calculation, UID attribution and aggregation | None, so it runs in plain JVM unit tests |
| `data` | `SystemUsageReader` (NetworkStatsManager), `DeviceThroughputSampler` (TrafficStats), `NetworkStateMonitor`, `UsageAccess`, `AppCatalog`, `PassiveMonitor` | Yes |
| `ui` | Theme, components, Canvas charts, one package per screen with its ViewModel | Yes |

`AppContainer` in `ByteTellyApp.kt` wires the dependencies by hand. With five classes, a DI framework
would cost more than it saves. The reasons for a single module are in [ADR 0002](adr/0002-single-module-no-database-in-phase-1.md).

## Data flow and cost control

- **Live speed:** `DeviceThroughputSampler.samples()` is a cold flow. The dashboard collects it with
  `collectAsStateWithLifecycle` and `WhileSubscribed(5 s)`, so the 1 Hz sampling stops 5 s after the
  screen is hidden. On the emulator, the process's CPU time stopped increasing once the app was in the
  background (see [performance.md](performance.md)).
- **History:** each screen loads Android history on start, every 5 minutes while visible, and on
  **Refresh**. Android itself persists stats about every 30 minutes, and each query triggers a fresh
  poll that is rate-limited to once per 15 s for normal apps, so polling faster would not show newer data.
- **Network type:** a `ConnectivityManager` default-network callback, with no polling.
- **No background work:** Phase 1 has no service, no WorkManager job and no wake locks.

## Focus and D-pad

- Top tabs (`TabRow`) select on focus, which is the TV convention. Focus starts on the open tab.
- Moving up into the tab bar always lands on the open tab (`focusProperties { onEnter }`). Without
  this, focus search picks the nearest title, and because tabs select on focus, the screen would switch.
- **Back** in a screen moves focus to the tab bar. **Back** on the tab bar asks "Exit ByteTelly?". Exit
  finishes the activity, which cancels all ViewModel work and unregisters the network callback.
- After App details, focus returns once to the row that was opened. If that row is gone, it goes to
  the tab bar. Screens never take focus on their own, so moving across tabs never jumps into a list.
- Lists use stable keys (`owner-<uid>`), so refreshing data does not move focus. The order changes only
  when the data or the user's sort choice changes.
- Information panels are focusable so the D-pad can scroll long pages.

## Phase plan

| Phase | Deliverable | Status |
|---|---|---|
| 0 | Research, architecture, ADRs, threat model | Done (this folder) |
| 1 | Passive MVP: dashboard, apps, details, history, settings, Usage Access onboarding | Done; tested on an emulator and a TCL Google TV (Android 14) |
| 2 | Rust forwarding proof of concept behind a developer flag; benchmarks | Not started |
| 3 | Live per-app speed, sessions, Room persistence, foreground service, mode switching | Not started |
| 4 | Quotas, billing cycle, overlay, retention, start on boot | Not started |
| 5 | Hardening, Play compliance, release automation | CI build only |
