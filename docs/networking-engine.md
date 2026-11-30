# Live Mode networking engine: research and plan

Status: research done, no code yet. The decision is deferred to a Phase 2 spike with measurable
gates ([ADR 0003](adr/0003-live-mode-engine-spike.md)). Facts below were checked on 2026-11-30; the
source for each is linked.

## What Live Mode must do

A local `VpnService` captures every app's packets from a TUN interface. The engine must forward them
to their real destinations on ordinary sockets and count bytes per connection. Kotlin then attributes
each connection to an app UID and sums the bytes. There is no remote server, no TLS interception, no
certificate, and payloads are never stored.

## Reference implementations (architecture only, no code reuse)

| Project | License | Lesson |
|---|---|---|
| [PCAPdroid](https://github.com/emanuele-f/PCAPdroid) | GPL-3.0 | Calls `getConnectionOwnerUid` on Android 10+ and parses `/proc/net/*` before that ([uid_resolver.c](https://github.com/emanuele-f/PCAPdroid/blob/master/app/src/main/jni/common/uid_resolver.c)). |
| [zdtun](https://github.com/emanuele-f/zdtun) | LGPL-3.0 | Not a full TCP stack. It tracks sequence numbers and the window, splices each flow onto a kernel socket, and relies on the kernel for retransmission. TUN-side state stays small. |
| [NetGuard](https://github.com/M66B/NetGuard) | GPL-3.0 | Excludes its own package with `addDisallowedApplication(getPackageName())` so its sockets bypass the VPN ([ServiceSinkhole.java](https://github.com/M66B/NetGuard/blob/master/app/src/main/java/eu/faircode/netguard/ServiceSinkhole.java)). |

ByteTelly is Apache-2.0. GPL code cannot be copied in, and LGPL code would need to stay a separately
replaceable library. We take ideas only.

## Rust and C candidates

| Option | License | Runtime | Notes |
|---|---|---|---|
| [smoltcp](https://github.com/smoltcp-rs/smoltcp) 0.14 | 0BSD | None (no_std capable) | Full TCP state machine with per-socket buffers. Used by shadowsocks-rust `local-tun`. We would write our own event loop. |
| [netstack-smoltcp](https://github.com/cavivie/netstack-smoltcp) 0.2.5 | MIT OR Apache-2.0 | tokio | Gives a TCP listener and UDP socket over smoltcp. README lists Android aarch64 and x86_64 as tested. |
| [ipstack](https://github.com/narrowlink/ipstack) 1.0.1 | Apache-2.0 | tokio | Active. tun2proxy builds on it and ships Android JNI. |
| [tun2proxy](https://github.com/tun2proxy/tun2proxy) 0.8.7 | MIT | tokio | Proxy client (SOCKS/HTTP), not direct forwarding. A useful reference for JNI and Android packaging. |
| [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) (C) | MIT | none | Fast, but SOCKS-oriented and in C. Only as a benchmark baseline. |
| netstack-lwip | No license file | tokio | Excluded. |

### Leading candidate for the spike

**netstack-smoltcp or ipstack on a single-threaded tokio runtime, versus a minimal zdtun-style splicer
written in Rust.** The first reuses a vetted TCP implementation. The second may use much less memory
per connection, because the TUN side is lossless and the kernel socket already handles congestion
and retransmission. We will build the smallest version of each that passes the correctness gates
below, then measure. The spec forbids writing a full TCP/IP stack from scratch without justification,
and a splicer is not one; the spike must show whether it is worth having.

## Design decisions already made

- **Loop prevention:** `Builder.addDisallowedApplication(ownPackage)` sends all of ByteTelly's own
  sockets around the VPN, the way NetGuard does. That avoids a JNI upcall to `protect()` for every new
  socket. `protect()` stays available as a fallback if a device misbehaves. This cannot be combined with
  `addAllowedApplication`, which we do not need.
- **Attribution stays in Kotlin.** `ConnectivityManager.getConnectionOwnerUid` (API 29+, TCP and UDP
  only) works only for the active VPN app and returns `Process.INVALID_UID` once the kernel socket is
  gone. The engine queues new flow tuples, and Kotlin resolves them in batches about every 100 ms and
  sends a flow-to-UID map back. This keeps the Rust engine Android-agnostic and avoids calling Java from
  engine threads. Open question for the spike: how many short UDP flows (DNS) close before they are
  resolved? Those are counted under "Unknown", never guessed.
- **JNI boundary:** a handful of calls: `start(tunFd, config)`, `stop()`, `poll_stats(buffer)` about
  once a second, and `resolve(batch)`. Never per packet. The engine takes ownership of the TUN fd and
  closes it on stop.
- **IPv6:** route `::/0` only when the underlying network has IPv6. Otherwise apps that try IPv6 first
  would wait for timeouts before falling back.
- **DNS:** keep the system resolvers and forward UDP/TCP 53 like any other flow. Private DNS (DoT, TCP
  853) is just TCP.
- **QUIC / HTTP/3:** a UDP flow table keyed by 5-tuple with idle expiry. No inspection.
- **Failure safety:** if the engine exits, the service tears down the VPN interface immediately so the
  device is never left without connectivity, then falls back to Passive Mode and tells the user.
- **Android 10 minimum for Live Mode,** because of `getConnectionOwnerUid`. Older TVs stay on Passive Mode.

## Spike gates (all must pass before Live Mode is exposed)

1. Correct forwarding of TCP, UDP, DNS and QUIC over IPv4 and IPv6. A YouTube 4K stream and a Play
   Store update run concurrently without errors.
2. Throughput loss under 5% against no VPN (iperf3 TCP and UDP) on a low-end TV device.
3. Memory under 40 MB PSS with 500 concurrent flows; no growth over a 12-hour soak.
4. Stopping the service, Wi-Fi/Ethernet switches and sleep/wake all restore normal connectivity.
5. Fuzzed packet parser (cargo-fuzz) with no panics or unbounded allocation.

## Platform and policy facts

- **Google Play.** Every `VpnService` app must submit the VPN declaration. The permitted core
  functionality includes "app usage tracking" and "network-related tools"; network monitoring is not
  named outright, so the declaration must frame Live Mode as per-app data usage tracking
  ([policy](https://support.google.com/googleplay/android-developer/answer/12564964)).
- **Foreground service type** on Android 14+: `systemExempted` with `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`,
  which is allowed for VPN apps ([docs](https://developer.android.com/develop/background-work/services/fgs/service-types)).
- **16 KB pages.** From 1 February 2027, Play requires 16 KB page support for updates of apps targeting
  API 35+. NDK r28+ aligns to 16 KB by default. Whether cargo-ndk output inherits this is unverified, so
  CI will check `llvm-readelf -l` for `align 2**14` and run `zipalign -c -P 16`
  ([docs](https://developer.android.com/guide/practices/page-sizes)).
- **Live Mode needs the `INTERNET` permission.** Passive Mode does not have it. Adding it is a visible
  privacy change and will be called out in the release notes.
