# ClipMatrix — Product Requirements & Architecture

**A dynamic, self-rotating Glyph Toy for the Nothing Phone (4a) Pro**

| | |
|---|---|
| **Status** | Draft v1.0 |
| **Target device** | Nothing Phone (4a) Pro only (`Glyph.DEVICE_25111p`) |
| **SDK reference** | [GlyphMatrix-Developer-Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit), `glyph-matrix-sdk-2.0.aar`, release tag `V1.1` |
| **Last updated** | 2026-07-12 |

> **Naming note:** "ClipMatrix" is used throughout as the working title, per your brief. Before a public listing, check Nothing's brand/trademark guidelines on third-party use of "Glyph" in app names and marketing — it's their trademarked term for this subsystem.

---

## 1. Background

The Phone (4a) Pro's Glyph Matrix is a 137-LED circular display, but out of the box it's a **single-purpose picker**: Settings → Glyph Interface → Flip to Glyph → Always-on Glyph Toy lets you choose exactly *one* toy (Digital Clock, Battery, Solar Path, Timer, or Glyph Mirror) to live there permanently. There's no button-driven cycling like on the Phone (3) — this device has **no Glyph Button / Glyph Touch at all**. Notification "rules" exist but only pin a single LED segment per app, which in practice reads as one dim blob rather than useful information.

The result, in your words: it shows a clock, it's "not quite" useful, and you don't end up using it much — despite the hardware clearly having more potential.

## 2. Product Vision

Because the OS only grants third-party developers **one AOD toy slot** on this device, the opportunity isn't "build one more toy to add to the picker" — it's to **build the one toy that behaves like several**. ClipMatrix is a single registered Glyph Toy that internally owns a small state machine: it defaults to a clock face, and *interrupts itself* to show charging status, notification counts, or now-playing info when those states become relevant — then returns to idle rotation. From the OS's perspective it's one toy. From your perspective on the back of the phone, it feels alive.

**One-line pitch:** *A single Glyph Toy that decides what's worth showing you, instead of showing you the same clock forever.*

## 3. Hardware & Platform Facts (verified)

These are pulled directly from your uploaded spec/manifest diagrams (reverse-engineered geometrically) and cross-checked against the official SDK README and Nothing's March 2026 launch materials.

| Property | Value |
|---|---|
| Device identifier | `Glyph.DEVICE_25111p` |
| Matrix layout | 13 × 13 addressable grid, circular mask |
| Active LEDs | 137 (confirmed both from SVG reconstruction and Nothing's press materials) |
| Color model | Monochrome / single-channel brightness (0–255), **not RGB** |
| Glyph Touch | Not supported on this device |
| Toy interaction model | **AOD only** — no button-cycled carousel |
| Preview icon canvas | 512×512 px, `#000000` background |
| Preview icon active area | 440×440 px, centered (36 px margin each side) |
| Preview icon LED cell | 30×30 px |
| Preview icon colors | On = `#FFFFFF`, Off = `#1C1C1C` |
| Compared to Phone (3) | Phone (3) = 25×25 grid / 489 LEDs / full button-cycled toy support (`Glyph.DEVICE_23112`) |
| Min OS for app-based matrix control | Nothing OS build ≥ `20250801` |
| Min OS for "Activate Toy" deep link | Nothing OS build ≥ `20250829` |
| Shipping OS | Nothing OS 4.1 (Android 16) |

**Design implication:** every face you design is effectively **pixel art on a 13×13 dot-matrix clock face**, brightness-only. No color to lean on for state — you only have brightness, position, motion, and (via `setText`) the SDK's built-in text renderer.

## 4. The Constraint That Shapes Everything

This is worth stating plainly because it changes what's realistically buildable in v1:

> On `DEVICE_25111p`, the system guarantees your bound Glyph Toy service an update tick (`EVENT_AOD`) **once per minute**. There is no documented guarantee of continuous background execution while the screen is in AOD/off state — and Android's Doze/battery optimizations exist specifically to kill exactly this kind of background loop.

This means two of your original ideas need a feasibility tier, not just a yes/no:

- **Charging %/animation, full-charge flash, notification counts** — all fine. These are *state snapshots* that only need to be correct at whatever moment the display next redraws. A once-a-minute cadence is completely acceptable here.
- **A live music visualizer that pulses with the beat** — this needs sub-second refresh to feel like a visualizer at all. Whether that's achievable depends on whether the service can hold a live render loop while AOD-selected, which isn't documented and needs to be tested on real hardware. I've scoped this as a **Phase 0 spike** below, with a fallback "now-playing snapshot" design that works fine at 1×/minute either way.

## 5. Goals & Non-Goals

**Goals (v1)**
- One Glyph Toy service that defaults to a clock and interrupts itself for charging, notifications, and (snapshot-tier) music.
- User-configurable rotation interval and face priority via a companion settings app.
- Per-app notification allow-list (better than the native single-segment pin).
- Clean, legible 13×13 pixel-art rendering for every face.

**Non-Goals (v1)**
- Phone (3) support (25×25 grid). Architecture is written to *not preclude* this later, but it's out of scope now.
- RGB/color-based UI — hardware is monochrome.
- Guaranteed real-time audio-reactive visualizer — gated behind the Phase 0 spike; snapshot mode is the safe fallback.
- Replacing native "Flip to Glyph" / Essential Notifications — those stay as OS-level features; ClipMatrix is the AOD toy layer on top.

## 6. Core Use Cases (from your brief)

1. **Idle default** — matrix shows a clock face most of the time.
2. **Charging plugged in** — periodically (not constantly) shows charge % or a fill animation instead of the clock, then returns to idle between shows.
3. **Fully charged** — a distinct flash/pulse pattern fires once, independent of the normal rotation, so you notice it without looking at the screen.
4. **Music playing** — a visual (icon, pulse, or snapshot-tier visualizer) surfaces periodically while media is active.
5. **Notifications** *(explicitly lower priority per your note — sequenced as Phase 2, not dropped)* — a count or icon for apps you've opted in, shown in rotation rather than a single pinned segment.
6. **Everything else** — falls back to clock.

## 7. System Architecture

> **Stack decision: native Kotlin, not hybrid.** Three things make this a one-sided call rather than a tradeoff. (1) The vendor SDK is a raw `.aar` — a direct Kotlin/Java dependency, with no existing Flutter or React Native plugin for it anywhere, since it's a brand-new single-vendor SDK. (2) The part of this app that actually matters — a bound `Service` speaking the Glyph Toy `Messenger`/`Handler` IPC contract, potentially running when no "app" is visibly open — is OS-level plumbing that hybrid frameworks themselves implement via native modules. You'd write this in Kotlin either way; a hybrid shell would just add a bridge on top of it. (3) There is zero cross-platform upside: this runs on one Android phone model from one vendor, so hybrid's entire reason to exist (share code with iOS) is worth nothing here. The one piece hybrid could arguably simplify — the settings screen — is also the smallest, easiest part of the whole project; Jetpack Compose does it in less code than standing up an RN/Flutter bridge just to reach it. One Android Studio project, Kotlin throughout, Compose for UI, the AAR as a direct dependency.

```mermaid
flowchart TB
    subgraph App["ClipMatrix Companion App (foreground)"]
        UI["Settings UI — Jetpack Compose\n(faces on/off, rotation interval, notification allow-list)"]
        Prefs[("Preferences store\nDataStore / Room")]
        Activate["Activate Toy button\n→ ToysManagerActivity intent"]
    end

    subgraph OS["Nothing OS / Android System"]
        AODtick["AOD scheduler\nEVENT_AOD, ~1x per minute"]
        PowerBC["Power connected /\ndisconnected broadcast"]
        NLS_sys["NotificationListenerService\ncallback"]
        MediaSys["MediaSessionManager\nactive session change"]
    end

    subgraph Service["ClipMatrixToyService (bound when selected as AOD toy)"]
        Orchestrator["Face Orchestrator\npriority + rotation state machine"]
        ClockFace["Clock Face Renderer"]
        ChargeFace["Charging Face Renderer"]
        NotifFace["Notification Face Renderer"]
        MusicFace["Music Face Renderer"]
        Builder["GlyphMatrixFrame.Builder\n(up to 3 layered objects)"]
    end

    GMM["GlyphMatrixManager (SDK)"]
    Matrix[["Physical 13x13 Glyph Matrix\n137 LEDs"]]

    UI --> Prefs
    Activate -.-> OS
    Prefs --> Orchestrator
    AODtick -->|EVENT_AOD| Orchestrator
    PowerBC --> Orchestrator
    NLS_sys --> NotifFace
    MediaSys --> MusicFace

    Orchestrator --> ClockFace
    Orchestrator --> ChargeFace
    Orchestrator --> NotifFace
    Orchestrator --> MusicFace
    ClockFace --> Builder
    ChargeFace --> Builder
    NotifFace --> Builder
    MusicFace --> Builder
    Builder --> GMM
    GMM --> Matrix
```

### Component responsibilities

| Component | Responsibility |
|---|---|
| **Companion app (Compose)** | Settings surface: enable/disable faces, set rotation interval, pick notification allow-list, style options. Hosts the "Activate Toy" CTA per Nothing's best-practice deep link. |
| **Preferences store** | Room or DataStore, read by the service on each tick — keep this read fast and cheap since it runs on a once-a-minute budget. |
| **ClipMatrixToyService** | The registered `Service` with `com.nothing.glyph.TOY` intent-filter. Owns the `GlyphMatrixManager` lifecycle (`init`/`unInit` in `onBind`/`onUnbind`). |
| **Face Orchestrator** | Small priority-based state machine (see §8). Decides which face renders on each available tick. |
| **Face renderers** | Four independent modules, each producing a `GlyphMatrixObject` (or small set of them across layers) for its state. Kept isolated so adding a fifth face later doesn't touch the others. |
| **NotificationListenerService** (Phase 2) | Separate Android component + separate user-granted permission from the Glyph SDK permission. Required both for notification counts *and* for querying active media sessions (Android ties `MediaSessionManager` access to having a bound notification listener). |
| **GlyphMatrixManager / Frame / Object** | Nothing's SDK layer — see §10 for the exact API surface you're building against. |

### 7.1 Face priority & rotation logic

```mermaid
stateDiagram-v2
    [*] --> Clock
    Clock --> Charging: power connected
    Charging --> FullChargeFlash: battery reaches 100%
    FullChargeFlash --> Clock: flash sequence complete (~5s, one-shot)
    Charging --> Clock: power disconnected
    Clock --> Notification: unread count > 0 AND rotation slot due
    Notification --> Clock: interval elapsed
    Clock --> Music: active media session AND rotation slot due
    Music --> Clock: playback stopped OR interval elapsed
    Charging --> Notification: rotation slot due (charging still dominates re-entry)
```

Priority order, highest first: **Full-charge flash (one-shot interrupt)** → **Charging** → **Notification / Music (time-boxed rotation while idle)** → **Clock (default)**. The orchestrator re-evaluates this on every `EVENT_AOD` tick and on the few event-driven triggers below.

## 8. Trigger Sources

| Trigger | Mechanism | Notes |
|---|---|---|
| Once-a-minute heartbeat | `EVENT_AOD` via the `GlyphToy` `Messenger`/`Handler` contract | Guaranteed baseline; everything must be correct if this is the *only* tick you get. |
| Power connected/disconnected | Manifest-registered `BroadcastReceiver` for `ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED` | These two are exempted from Android's implicit-broadcast manifest restrictions, so a manifest receiver works even if the service isn't currently bound. |
| Battery level / full | `ACTION_BATTERY_CHANGED` (sticky, must be registered at runtime, not manifest) + `BatteryManager.EXTRA_LEVEL` / `EXTRA_STATUS` | Register while the service is bound; re-check level on the next AOD tick as a fallback if the receiver isn't alive. |
| Notification posted/removed | `NotificationListenerService` callbacks | Phase 2. Separate permission grant flow (Settings → Notification access), distinct from the Glyph SDK's `ENABLE` permission. |
| Media session changed | `MediaSessionManager.OnActiveSessionsChangedListener` | Requires an enabled `NotificationListenerService` component to even query sessions — ties Phase 2 and the music face together technically. |

## 9. Feasibility Tiering: Music Face

Given the 1×/minute constraint is the only *documented* guarantee:

- **Tier 1 (safe, ship in Phase 3):** "Now playing" snapshot — a music-note glyph or track-name marquee via `setText()`, refreshed each tick, with a brightness pulse that reflects play/pause state. No audio analysis needed.
- **Tier 2 (stretch, gated by Phase 0):** True amplitude-reactive visualizer using `AudioPlaybackCaptureConfiguration` (the modern, permitted way to capture system audio output on Android, via a `MediaProjection` consent flow — the older system-only `CAPTURE_AUDIO_OUTPUT` permission isn't available to third-party apps). Only pursue this if Phase 0 confirms the service can sustain a short-lived active render loop while AOD-selected without being killed.

## 10. SDK Integration Reference

### 10.1 Manifest — permission

```xml
<uses-permission android:name="com.nothing.ketchum.permission.ENABLE"/>
```

### 10.2 Manifest — toy service registration

Adapted from Nothing's official pattern, with `aod_support` set since this is mandatory on `DEVICE_25111p`:

```xml
<service
    android:name=".glyph.ClipMatrixToyService"
    android:exported="true">
    <intent-filter>
        <action android:name="com.nothing.glyph.TOY"/>
    </intent-filter>

    <!-- Required -->
    <meta-data
        android:name="com.nothing.glyph.toy.name"
        android:resource="@string/clipmatrix_toy_name"/>

    <!-- Required -->
    <meta-data
        android:name="com.nothing.glyph.toy.image"
        android:resource="@drawable/clipmatrix_toy_preview"/>

    <!-- Optional but recommended -->
    <meta-data
        android:name="com.nothing.glyph.toy.summary"
        android:resource="@string/clipmatrix_toy_summary"/>

    <!-- Required on Phone (4a) Pro: this device is AOD-only -->
    <meta-data
        android:name="com.nothing.glyph.toy.aod_support"
        android:value="1"/>
</service>
```

> Long-press (`com.nothing.glyph.toy.longpress`) exists in the SDK but is meaningful on Phone (3)'s Glyph Button — since `DEVICE_25111p` has no Glyph Touch, treat this as inapplicable until confirmed otherwise on real hardware.

### 10.3 API surface you'll actually use

| Class | Method | Use in ClipMatrix |
|---|---|---|
| `GlyphMatrixManager` | `init(Callback)` / `unInit()` | Bind/unbind in the toy service's `onBind`/`onUnbind`. |
| `GlyphMatrixManager` | `register(Glyph.DEVICE_25111p)` | Called in `onServiceConnected`. |
| `GlyphMatrixManager` | `setMatrixFrame(int[])` / `setMatrixFrame(GlyphMatrixFrame)` | Push each face's rendered frame. |
| `GlyphMatrixFrame.Builder` | `addTop/addMid/addLow(GlyphMatrixObject)` → `build(context)` | Compose up to 3 layered objects per frame — e.g. clock digits on `addTop`, a subtle background dot pattern on `addLow`. |
| `GlyphMatrixObject.Builder` | `setText(String)` | Cheapest path for numeric faces (clock, battery %, notification count) — no custom bitmap font needed. |
| `GlyphMatrixObject.Builder` | `setImageSource(Bitmap)` | For icon-style faces (music note, charging bolt) — must be a 1:1 bitmap. |
| `GlyphMatrixObject.Builder` | `setBrightness(0–255)` | Drives the full-charge flash pattern and any pulse/fade effects. |
| `GlyphMatrixObject.Builder` | `setPosition`, `setScale`, `setOrientation` | Layout within the 13×13 canvas. |
| `Common` | `getDeviceMatrixLength()` | Use this at runtime rather than hardcoding 13 — keeps the code portable if you ever add Phone (3) support. |

> **Doc inconsistency to verify empirically:** the README states `setMatrixFrame(int[])` "expects a 25×25 integer array" in one place, but elsewhere confirms matrix size is device-dependent (13×13 here). Confirm the actual expected array length (169 vs. 625) against `Common.getDeviceMatrixLength()` during Phase 0 rather than trusting either statement blindly. Similarly, `setReverse(boolean)` appears in the official example but isn't in the documented method table — verify its effect (likely inverts brightness, akin to a photo negative) before relying on it.

## 11. Phased Roadmap

### Phase 0 — Technical spike (do this before designing further)
- Register a minimal toy service on real Phone (4a) Pro hardware.
- Measure actual wake cadence: is it strictly 1×/minute, or does the service survive longer while bound?
- Confirm whether `ACTION_BATTERY_CHANGED` / power broadcasts reach the app while the toy is AOD-selected but the companion app isn't foregrounded.
- Confirm the `setMatrixFrame` array length and `setReverse` behavior.
- **Exit criterion:** a documented, tested answer to "can this thing update more than once a minute, and under what conditions" — this determines the music face's ceiling.

### Phase 1 — MVP
- Clock face (default) + Charging face + full-charge flash.
- Face Orchestrator with basic priority logic (no rotation yet — charging interrupts, everything else is clock).
- Companion app: minimal settings screen, "Activate Toy" deep link, preview icon per spec in §3.
- Manifest registration, permission handling, install-and-select flow works end to end.

### Phase 2 — Notifications
- `NotificationListenerService` integration + permission request flow.
- Per-app allow-list UI in the companion app.
- Notification face added to rotation.

### Phase 3 — Music
- Tier 1 now-playing snapshot face (always ships).
- Tier 2 visualizer only if Phase 0 supports it.

### Phase 4 — Polish & distribution
- Rotation interval tuning based on real battery-impact testing overnight.
- Pixel-art pass on all faces (see §12).
- Decide distribution: Nothing Community forum (nothing.community/t/glyph-sdk) and/or open-source GitHub release are the natural first channels given the single-device audience; Play Store is optional once stable.

## 12. Design Constraints for 13×13 Monochrome Pixel Art

- No color to encode meaning — only brightness levels (0–255) and on/off states. Reserve full brightness for the thing that most needs attention (e.g., full-charge flash), and keep idle faces at a lower baseline brightness to reduce AOD power draw and visual fatigue.
- 137 active LEDs in a circle is tight for glyphs — test any icon/number set at actual size early; don't design at high resolution and downscale blind.
- Prefer `setText()` for anything numeric (clock, %, counts) — it's SDK-native and won't need a custom bitmap font maintained by hand.
- Motion reads better than detail at this resolution — a slow brightness pulse or a single traveling dot communicates "charging" more clearly than trying to render a battery icon.

## 13. Success Metrics (pragmatic, indie-project scale)

- Toy installs → successfully selected as Always-on Glyph Toy (activation rate) without crash.
- Overnight battery drain with ClipMatrix active vs. native Digital Clock toy, as a direct comparison benchmark.
- Personal daily-use retention (does *you* stop uninstalling it after a week — the actual bar you set at the start).
- If distributed: Nothing Community thread engagement / GitHub stars, in line with how you've gauged interest for other side projects.

## 14. Open Questions

1. Does the AOD-selected service get any execution time beyond the documented 1×/minute tick? *(Phase 0 — this is the single biggest unknown and blocks the music visualizer decision.)*
2. Exact expected length/format of the `int[]` passed to `setMatrixFrame` for a 13×13 device — 169 elements, or something else entirely given the doc's conflicting "25×25" reference.
3. Behavior of `setReverse()` — undocumented in the method table despite appearing in the official example.
4. Whether `com.nothing.glyph.toy.longpress` has any effect at all on a device with no Glyph Button — or whether that meta-data is simply ignored on `DEVICE_25111p`.
5. Real-world battery cost of a manifest-registered power broadcast receiver plus a periodic notification listener callback, measured on-device rather than assumed.

## 15. Glossary

| Term | Meaning |
|---|---|
| Glyph Matrix | The 13×13 circular LED grid on the back of the Phone (4a) Pro. |
| Glyph Toy | A registered `Service` that can be selected to render on the Glyph Matrix. |
| Glyph Button | Physical button on Phone (3) for cycling/interacting with toys — **not present** on Phone (4a) Pro. |
| AOD | Always-On Display — the only mode `DEVICE_25111p` toys support. |
| `EVENT_AOD` | System message sent to a bound AOD toy roughly once per minute. |
| `EVENT_CHANGE` | System message sent on Glyph Button long-press — relevant to Phone (3), status on 4a Pro unconfirmed. |

## 16. References

- [Nothing Glyph Matrix Developer Kit (README, API reference)](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit)
- [GlyphMatrix-Example-Project (demo app)](https://github.com/KenFeng04/GlyphMatrix-Example-Project)
- Nothing Community developer forum: nothing.community/t/glyph-sdk
- Uploaded spec/manifest diagrams (this document's §3 and §10.2 are derived from them, cross-checked against the SDK README)

## Appendix A: Local Setup & Testing Quickstart

There is no emulator with Glyph Matrix hardware — every cycle below is on-device.

**Project setup**
1. `git clone` the [GlyphMatrix-Developer-Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit) repo, copy `glyph-matrix-sdk-2.0.aar` into `app/libs/`.
2. New Android Studio project, Kotlin, Compose, `minSdk`/`targetSdk` ≈ API 36 (Android 16 / Nothing OS 4.1 — confirm exact number in SDK Manager).
3. `app/build.gradle.kts`: `implementation(files("libs/glyph-matrix-sdk-2.0.aar"))`.
4. Before writing imports, unzip the AAR (`unzip -o glyph-matrix-sdk-2.0.aar -d inspect`) and confirm the real package/class names from `classes.jar` — the README never shows a full `import` statement, so don't trust inferred package paths blindly.
5. Manifest: `com.nothing.ketchum.permission.ENABLE` permission + the toy `<service>` block from §10.2, with `aod_support = 1` set.

**First smoke test**
1. Build a `ClipMatrixToyService` that does nothing but render static text (`GlyphMatrixObject.Builder().setText("HI")...`) on `onBind`/`EVENT_AOD`, with a `Log.d` on every event received.
2. `./gradlew installDebug`, then on-phone: Settings → Glyph Interface → Flip to Glyph → Always-on Glyph Toy → select ClipMatrix.
3. Lock the phone, wait for AOD, confirm "HI" renders.

**Phase 0 tick-rate measurement (the most important test in this project)**
```
adb logcat -s ClipMatrixToy:D
```
Leave the phone in AOD for 10–15 minutes, read timestamp deltas between `EVENT_AOD` log lines to empirically confirm the real cadence.

**Testing charging without losing your log stream**
Switch to wireless debugging (Developer Options → Wireless debugging → pair, then `adb pair`/`adb connect`) before unplugging the USB cable, so you can swap in a real charger while logcat keeps streaming over Wi-Fi.

**Faking battery states**
```
adb shell dumpsys battery set level 100
adb shell dumpsys battery set status 5   # FULL
adb shell dumpsys battery reset          # always run after — restores real reporting
```

**Notification access** (unlocks both the notification face and `MediaSessionManager` for the music face): Settings → Apps → Special app access → Notification access → enable for ClipMatrix.

**Smoke-test checklist**
- [ ] Installs without crash
- [ ] Appears correctly in the Always-on Glyph Toy list
- [ ] Selecting it doesn't crash Settings
- [ ] Renders on the physical matrix in AOD
- [ ] `EVENT_AOD` logged, interval recorded
- [ ] Real charger plug/unplug logged over wireless ADB
- [ ] `dumpsys battery` fake-full triggers the flash path
- [ ] `dumpsys battery reset` run afterward
