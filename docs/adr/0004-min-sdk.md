# ADR 0004: minSdk 24; Live Mode requires API 29

Status: accepted, 2026-11-30

## Context
Many inexpensive Android TV boxes still run Android 7–9. `getConnectionOwnerUid`, needed for Live Mode
attribution, is API 29+. NetworkStatsManager and the APIs Passive Mode uses exist on API 24.

## Decision
minSdk 24, targetSdk and compileSdk 36. Live Mode is enabled only on API 29+, checked at runtime. Date
handling uses `java.util.Calendar` instead of `java.time` to avoid core library desugaring.

## Consequences
Passive Mode reaches older TVs at no real cost. Older devices never offer Live Mode, and Settings says why.
