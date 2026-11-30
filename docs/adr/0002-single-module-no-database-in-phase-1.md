# ADR 0002: One Gradle module and no database in Phase 1

Status: accepted, 2026-11-30

## Context
The proposed structure has about ten Gradle modules and Room from day one. In Phase 1 all data is
Android's own history, which Android already stores for 90 days.

## Decision
- One `app` module with `core`, `data` and `ui` packages. `core` has no Android imports, so it is
  unit-tested on the JVM. A `native-bridge` module and `rust/` workspace are added in Phase 2, when there
  is code to put in them.
- No Room or DataStore yet. Copying Android's history into our own database would duplicate it, open
  double-counting risks and add I/O for nothing. Room arrives in Phase 3 for Live Mode measurements, which
  only ByteTelly has. DataStore arrives with the first persisted setting (billing cycle, Phase 4).

## Consequences
Faster builds and fewer dependencies now. Splitting modules later is a mechanical move.
