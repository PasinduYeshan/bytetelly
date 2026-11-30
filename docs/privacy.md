# Privacy policy and threat model

## Privacy policy

ByteTelly runs entirely on your TV.

- **What it reads:** how many bytes each app sent and received, from Android's own statistics, and
  whether you are on Wi-Fi or Ethernet.
- **What it never reads:** the content of any traffic, the websites or servers apps contact, what you
  watch, or anything typed.
- **What it stores:** nothing yet. Phase 1 keeps no database; it reads Android's statistics when a
  screen is open. Later versions will store per-app byte totals on the device, never packet contents
  and never destinations by default, and will let you clear them.
- **What it sends:** nothing. This version does not even have the Internet permission, so Android will
  not let it connect to the network. There are no accounts, ads, analytics, crash reporters or tracking.
- **Backups:** Android backup is turned off, so nothing is copied to a cloud backup.

### Permissions

| Permission | Why | When |
|---|---|---|
| Usage Access (`PACKAGE_USAGE_STATS`) | Read per-app network history from Android | Asked for on first use. Optional: live device speed works without it |
| `ACCESS_NETWORK_STATE` | Show whether you are on Wi-Fi or Ethernet | Granted at install |
| Package queries for launcher apps | Show app names and icons | Granted at install. No `QUERY_ALL_PACKAGES` |

Live Mode, when it ships, will add the VPN permission (requested with a full explanation and only when
you turn Live Mode on), `INTERNET` (to forward traffic for the VPN) and a foreground-service
notification while it runs.

## Threat model (lightweight)

| Asset | Threat | Mitigation |
|---|---|---|
| User's traffic contents | Monitoring app becomes a surveillance tool | No TLS interception or certificates; payloads never persisted; destinations not stored by default; open source |
| Usage history on the device | Another app reads it | Private app storage only; no exported components except the launcher activity; backup disabled |
| Connectivity (Live Mode) | Engine crash leaves the TV offline | VPN torn down on any engine failure; fall back to Passive Mode; a stop action always visible |
| Device memory and CPU (Live Mode) | Malformed or hostile packets exhaust resources | Bounded flow tables and queues; fuzzed parsers; per-flow idle expiry |
| Native code | Memory safety bugs at the JNI boundary | Rust; `unsafe` limited to JNI and fd handling and each block documented and reviewed |
| Supply chain | Malicious dependency | Few dependencies, each justified; pinned versions; Gradle and Cargo lockfiles in CI |
| Users | Misleading numbers | Every number labelled with its source; unsupported transports shown, not hidden; no estimates presented as measurements |
