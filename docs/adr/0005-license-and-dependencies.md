# ADR 0005: Apache-2.0, few dependencies, no GPL code

Status: accepted, 2026-11-30

## Decision
ByteTelly is Apache-2.0. Reference projects PCAPdroid and NetGuard (GPL-3.0) and zdtun (LGPL-3.0) are
studied for design only; none of their code is copied. Every dependency must be justified by size and
runtime cost. Phase 1 runtime dependencies: AndroidX core, activity-compose, lifecycle (ViewModel,
runtime-compose), Compose UI and foundation, tv-material, kotlinx-coroutines. No DI framework, no
navigation library, no image loader, no analytics.

## Consequences
The release APK is about 1 MB. Rust crates in Phase 2 must be MIT, Apache-2.0, BSD, 0BSD or similarly permissive.
