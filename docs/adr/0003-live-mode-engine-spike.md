# ADR 0003: Choose the forwarding engine by spike, not by preference

Status: proposed, 2026-11-30

## Context
Candidates are netstack-smoltcp or ipstack on tokio (vetted TCP, more memory per flow) and a minimal
zdtun-style splicer in Rust (less state, more of our own code). See `networking-engine.md`.

## Decision
Build the smallest version of both that forwards TCP/UDP over IPv4/IPv6, and measure throughput,
memory with 500 flows, CPU and binary size on a low-end TV. Pick the one that meets the gates with the
least code we own. Record results in `performance.md` and amend this ADR.

## Consequences
Phase 2 takes longer than picking a crate directly, but the choice will rest on measurements.
