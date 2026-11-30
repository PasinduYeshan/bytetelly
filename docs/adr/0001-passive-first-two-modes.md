# ADR 0001: Ship Passive Mode first; Live Mode only after forwarding is proven

Status: accepted, 2026-11-30

## Context
Real-time per-app speed needs a local VPN that forwards all traffic. A forwarding bug can take a TV
offline or degrade 4K streaming. Android's statistics APIs give per-app history with no such risk,
but they are delayed, bucketed and (for Ethernet) unavailable.

## Decision
Passive Mode is the default and the only mode in the first release. Live Mode is built behind a
developer flag in Phase 2 and exposed only after it passes the gates in `networking-engine.md`. Both
modes implement one `UsageMonitor` interface, and every result carries its `DataSource`.

## Consequences
The first release cannot show per-app live speed or any Ethernet per-app data, and says so. The UI
and storage do not need to change when Live Mode arrives.
