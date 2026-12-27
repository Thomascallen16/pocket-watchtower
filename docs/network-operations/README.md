# Pocket Watchtower — Network Operations Foundation

## Purpose

Network Operations extends Pocket Watchtower from a device observatory into an owner-operated network diagnostics station. It remains local-first and evidence-led. It is not a covert monitoring tool, a general-purpose attack framework, or a replacement for a router operating system.

## Foundation delivered in this change

- Android-reported active transport, validated connectivity, metered status and VPN transport state.
- Android-reported interface name, local link addresses, default gateway and DNS servers.
- Owner-triggered DNS hostname resolution using the DNS configuration currently supplied to Android.
- A browser hand-off to a detected private/link-local default gateway, including RFC1918 IPv4, IPv4 link-local, IPv6 Unique Local and IPv6 link-local addresses. IPv6 zone identifiers are escaped when formatted for URLs.
- HTTPS-first router hand-off with a clear warning; HTTP is available only after the user explicitly chooses the unencrypted option.
- Shortcuts to official Termux, Rethink DNS, WireGuard and OpenWrt resources.
- Shortcuts to Android VPN and Private DNS settings. The Private DNS deep link is best-effort because OEM settings apps may not expose the same screen; the app falls back to Android's wireless settings.
- Explicit capability and visibility boundaries.

## Architecture

The Network Operations screen is a separate activity and feature boundary. It does not alter the existing Device Observatory, event store, baseline, hash chain, or owner-remediation model.

Android's ConnectivityManager and LinkProperties are the source of network facts. A missing active network is described as unavailable to the app, not proof that the device has no connectivity. DNS resolution is user-triggered, runs in an interruptible IO coroutine, is cancelled with the screen, and has an eight-second timeout. Values unavailable from Android are displayed as unavailable rather than inferred.

Pure gateway classification and hostname validation are covered by local JUnit tests for private/public IPv4, IPv6 ULA/link-local, loopback rejection, IPv6 URL formatting and malformed hostnames.

External tools remain independently installed and permissioned:
- Termux provides a user-managed Linux command-line environment.
- Rethink DNS can provide DNS filtering and firewall-style controls through Android's VPN facilities.
- WireGuard manages VPN tunnels.
- OpenWrt runs on supported routers, not as a replacement Android phone operating system.

## Safety and privacy boundaries

- Only assess networks and devices you own or have explicit authorization to test.
- The first release performs no LAN host scan, port scan, packet capture, credential collection, exploit, deauthentication, or traffic interception.
- No background DNS collection or network telemetry upload.
- No router configuration write operation.
- No silent VPN changes. Android settings and third-party VPN apps remain the authority.
- Android's ordinary application sandbox and wireless hardware limitations are respected.
- Observations are not findings of compromise. Missing visibility is recorded as a limitation.

## Next implementation stages

### N1 — Network diagnostics
- Add structured diagnostic results with timestamp, source API, truth status and evidence references.
- Add connectivity checks with clear disclosure of any external endpoint contacted.
- Add safe interface and route comparison across network changes.

### N2 — Authorized local-network inventory
- Prefer router-provided client inventories through documented, authenticated interfaces where available.
- If a user-requested active discovery method is added, require an explicit target scope, show the exact range before execution, default to read-only discovery, rate-limit requests, and record the authorization context and results.
- Never scan public or third-party ranges by default.

### N3 — Privacy and VPN guidance
- Explain Private DNS, DNS-over-HTTPS, VPN routing and split tunneling.
- Observe active VPN state without claiming to inspect encrypted tunnel contents.
- Provide user-controlled hand-offs to Android settings and supported VPN apps.

### N4 — OpenWrt integration
- Add optional, user-configured router profiles.
- Use documented, authenticated router APIs only.
- Keep credentials in Android Keystore-backed storage if credential storage is ever introduced.
- Separate read-only router inspection from configuration changes; require a review screen and explicit confirmation for every change.

### N5 — Field service reports
- Produce a customer-readable report separating observed facts, recommendations, user-approved changes and unresolved questions.
- Preserve a local evidence record and hashes for exported diagnostic artifacts.
