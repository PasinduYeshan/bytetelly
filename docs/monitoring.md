# Monitoring: what is measured and how accurate it is

ByteTelly labels every number with its source (`DataSource` in code) and never adds totals from
different sources together.

## Passive Mode (current)

| Shown as | Source | Scope | Freshness |
|---|---|---|---|
| Download / Upload speed | `TrafficStats.getTotalRx/TxBytes`, sampled every second | Whole device, all interfaces | Live |
| Today, per-app totals, history | `NetworkStatsManager.querySummary`, `querySummaryForDevice` and `queryDetailsForUid` | Per UID, **Wi-Fi only** (see Ethernet) | Delayed, bucketed |
| Network type | `ConnectivityManager` default-network callback | Default network | Live |

### Known limits

- **Ethernet.** The public `NetworkStatsManager` queries accept only `TYPE_MOBILE` and `TYPE_WIFI`.
  For `TYPE_ETHERNET`, Android 12 and earlier throw `IllegalArgumentException`, while Android 13+
  (checked in AOSP for 13, 14 and 16) make `querySummary` and `querySummaryForDevice` return `null`.
  ByteTelly treats both as "not available". An early build treated the `null` as zero bytes and
  wrongly labelled the total "Wi-Fi + Ethernet"; this was found on the Android 14 test TV. The `NetworkTemplate` overloads that support Ethernet are hidden system APIs. On an
  Ethernet-connected TV, Passive Mode therefore shows live device speed but **no per-app or daily
  history for Ethernet traffic**. ByteTelly still tries Ethernet and, when Android refuses, shows
  "Ethernet not exposed" instead of a misleading total. Live Mode is the only way to attribute
  Ethernet traffic to apps.
- **Retention.** Android, not ByteTelly, decides how long history lasts. AOSP defaults: per-app
  history in 2-hour buckets kept for 90 days; device history in 1-hour buckets kept for 90 days;
  stats saved about every 30 minutes. Manufacturers can change these through the global settings
  `netstats_uid_delete_age`, `netstats_uid_bucket_duration` and `netstats_dev_delete_age`; the test TCL
  TV leaves all of them at the defaults. ByteTelly offers periods up to 90 days to match. The first days of a 90-day range may already be
  partly deleted by Android. Clearing data in Android
  or a factory reset deletes this history.
- **Per-app live speed is not possible in Passive Mode.** Since Android 7, `TrafficStats.getUidRxBytes`
  returns `UNSUPPORTED` for other apps. ByteTelly does not estimate per-app speed from history.
- **History is bucketed.** Per-UID history uses 2-hour buckets (kept for 90 days); device history uses
  1-hour buckets. Daily charts assign each bucket to the day it starts in, so traffic shortly before
  midnight can land on the previous day. "Last activity" is accurate only to about 2 hours.
- **The bucket in progress.** `queryDetailsForUid` returns only buckets that end before the query's end
  time. Querying up to "now" therefore misses today's most recent traffic. The details screen queries
  six hours past now to include it. This was found on the emulator, where an app showed 0 B "today" on
  its details page but 51 MB on the dashboard.
- **App identity.** On Android 11+, package visibility limits which UIDs can be named. ByteTelly
  declares `<queries>` for `LAUNCHER` and `LEANBACK_LAUNCHER` apps, which covers what a user would
  recognise. It does not request `QUERY_ALL_PACKAGES`. Other UIDs appear as "Unknown app · UID n".
  UIDs below 10000 are grouped as "Android system". Android's own `UID_REMOVED` and `UID_TETHERING`
  buckets are shown as "Removed apps" and "Tethering".
- **Shared UIDs.** Packages sharing a UID cannot be separated, by Android or by ByteTelly. The row is
  named after the launchable package and says "+N shared".
- **VPNs.** While another VPN is active, `TrafficStats` sums both the tunnel and the underlying
  interface, so device speed can be up to double. The dashboard says so when the default network is a VPN.
- **Units.** Sizes use decimal units (1 GB = 10^9 bytes), as Android Settings does. Speeds are in bits per second.
- **Clocks.** Rates use `SystemClock.elapsedRealtimeNanos` (monotonic) and divide by the real elapsed
  time. Days and periods use wall-clock time in the device time zone, so DST days are 23 or 25 hours long.

### Usage Access on TVs

NetworkStatsManager needs the `GET_USAGE_STATS` app-op. AOSP TvSettings includes the Usage Access
screen, but the platform documents that "a matching Activity may not exist", and OEM builds vary. If
the screen cannot be opened, ByteTelly says so and shows the adb command:

```bash
adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS allow
```

ByteTelly checks the grant again every time it returns to the foreground.

## Live Mode (planned)

See [networking-engine.md](networking-engine.md). Live Mode will record its own measurements per UID.
Those are stored and labelled separately from Android history, and the two are never summed for the
same period (no double counting).
