# Pocket Watchtower

**Know Your Device.**

Pocket Watchtower is a local-first Android device observatory and integrity recorder. It turns the phone's own observable state into a plain-English, timestamped record of what is known, what changed, what requires permission, and what Android does not expose.

> **Evidence before inference.**

Pocket Watchtower does **not** claim to identify who caused a device change merely because a change was observed.

## Current release

**v1.3.0 — Sensor, privilege, package monitoring + evidence correlation**

The v1.3.0 build expands device-side observability across sensors, elevated access, package inventory and Android visibility boundaries. It preserves the evidence-first model while adding conservative event correlation for changes that occur in the same time window. Correlation increases review value; it does not establish causation.

## What it does

Pocket Watchtower is the owner's device observatory. It answers:

- What is inside my phone?
- What is my phone doing?
- What apps are installed and what access do they have?
- Who or what has elevated device access?
- What special access is enabled?
- What changed, and when?
- What can Pocket Watchtower actually see?
- What can Android restrict or hide?

The interface is designed for progressive disclosure: a calm owner-readable summary first, with evidence and technical detail available when wanted.

## Truth-status model

Every observation is explicitly classified. Pocket Watchtower uses statuses such as:

- **KNOWN**
- **OBSERVED**
- **USER-GRANTED**
- **REQUIRES PERMISSION**
- **REQUIRES SPECIAL ACCESS**
- **RESTRICTED BY ANDROID**
- **NOT EXPOSED BY ANDROID**
- **UNKNOWN**

An observation must never silently become an accusation or conclusion.

## Core areas

### Device Observatory

CPU, memory, storage, battery, display, sensors, operating system, network state, Bluetooth, NFC, VPN and other information legitimately exposed by Android.

### Network Operations

A separate owner-operated network diagnostics area adds:
- Android-reported active transport, VPN state, interface addresses, default gateway and DNS servers.
- User-triggered hostname resolution using the DNS configuration currently supplied to Android.
- A browser hand-off to an exposed private/link-local router gateway.
- Shortcuts to Android VPN / Private DNS settings and official Termux, Rethink DNS, WireGuard and OpenWrt resources.

The initial Network Operations release is diagnostic and read-only. It does not scan other devices, capture traffic, collect credentials, exploit systems, silently change VPN settings, or modify router configuration. See [Network Operations architecture and roadmap](./docs/network-operations/README.md).

### Application Observatory

Installed applications to the extent Android permits, including system/user classification and observable permission/access information. Android package-visibility restrictions remain explicit.

### Authority Map

Device administrator, device owner, accessibility services, VPN, notification access, usage access, overlay access, developer/ADB state, and other elevated capabilities exposed by Android.

### Visibility Map

A first-class feature showing:

- 🟢 **CAN SEE**
- 🟡 **NEEDS YOUR PERMISSION**
- 🟠 **ANDROID LIMITS THIS**
- ⚪ **CANNOT DETERMINE**

This prevents the app from pretending it can see information Android does not expose.

### Baseline & Change Detection

The owner can establish a local baseline and later see observable changes in the device state. Changes are recorded with timestamp, before/after state where available, category and a tamper-evident hash chain.

### Event Intelligence

Recorded changes can be grouped into activity bursts and conservative correlation signals. The intelligence layer explains why an observation may matter without turning timing or correlation into a claim of causation. v1.3.0 specifically recognizes package-inventory changes occurring near significant battery-state changes as a **review signal**, while preserving the distinction between temporal association and causation.

### Local Audit History

Pocket Watchtower maintains a local chronological evidence history. The chain can be verified and the current observable snapshot receives a SHA-256 digest. Human-readable reports can be shared without requiring a cloud account.

### Owner Actions

Remediation remains owner-controlled and Android-mediated. Watchtower distinguishes its own limited background-process controls from Android's stronger system Force Stop controls and clearly reports when Android restricts an action.

## Security and privacy principles

- Local-first.
- No required account.
- No telemetry upload by default.
- No sale of device data.
- No silent collection.
- No hidden backend required for core functionality.
- Official Android APIs only.
- No sandbox bypasses, exploits, covert surveillance, or secret privilege escalation.
- Settings changes should use Android's own security UI rather than bypassing it.

## Important limits

Pocket Watchtower cannot reliably determine every form of surveillance, provider-side access, lawful records request, remote provider record, sophisticated network interception, or activity occurring outside the device. **Not visible on the phone does not mean it did not happen.**

If Android does not expose something, Pocket Watchtower must say so plainly:

> **Android doesn't expose this information to Pocket Watchtower.**

It must never represent an unexplained event as proof of law-enforcement activity, spying, compromise, or any other accusation.

## Build

The implementation is native Android using Kotlin, Jetpack Compose and AndroidX. The release workflow builds the release APK with JDK 17 from `main`, derives its artifact name from the application's Gradle version, and publishes the release APK for main-branch builds.

The canonical product specification is [`POCKET_WATCHTOWER_BUILD_SPEC.md`](./POCKET_WATCHTOWER_BUILD_SPEC.md).

## Completion standard

Pocket Watchtower is considered complete when a real Android owner can install it, understand observable device state, inspect access and visibility boundaries, establish a baseline, return later, identify observable changes, verify the local evidence chain, export a human-readable record, and understand exactly where Android prevents the app from knowing more.

**The product's credibility comes from the boundaries it refuses to cross.**
