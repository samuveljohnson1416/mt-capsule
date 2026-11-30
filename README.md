# MT Capsule

A clean-room Kotlin + Jetpack Compose Dynamic Island app inspired by **Apple's Dynamic Island Human Interface Guidelines** and **`ajitpal/dynamic-island-android`** styling, calibrated specifically for the **Realme GT Neo 3** (`RMX3561`, Android 12–15, `minSdk 32`, `targetSdk 36`, `120 Hz`).

## Apple HIG + Dynamic Island Style Architecture
- **Streamlined 3-Tab iOS Settings UI (`Island`, `Cards`, `Settings`)**:
  - **Island Tab**: Screen-top gradient wallpaper preview with live compact/expanded/tucked states, master switch / setup alert banner, Quick Sliders, Pinned Apps Launcher, **Pinned Note** dialog, and interactive `"Try It Live"` demo triggers (*Media*, *Call*, *Navigation*, *30s Timer*, *Download*, *Message*, *Charging Ring*, *3 At Once (`+1` Stack)*, *Flashlight*).
  - **Cards Tab**: Priority-ordered live activity switches, side activity circle (`+N` stack) toggle, opt-in **Persistent charging pill** toggle (default is brief 3.2 s iOS charging ring popup), album art shape toggle (*Concentric Rounded Square* vs *Spinning Vinyl*), notification timeouts, System Glimpses, and full searchable App Rules (*Pinned Apps*, *Mute*, *Hide In App*) with real icons.
  - **Settings Tab & Drill-Down Pages**:
    - **Look and fit**: **7 Island Themes** (*iPhone Black*, *iPhone Glass*, *Graphite*, *Ocean*, *Rose*, *Lavender*, *Light*), idle appearance (*Seamless*, *Dot*, *Camera Ring*), **Crimson Calibrate Mode** (`#FF3B30` camera aligner + hole fine-tune & offsets), concentric corner radius, bounce physics, neon & keyline glow.
    - **Setup & keep running**: 6 permission health checks + one-tap **Unlock Restricted Settings** (Android 13/14 APK sideload helper) + ColorOS/Realme background autostart guidance.
    - **Diagnostics**: Live service telemetry, hidden reason, foreground package, last captured notification classification, cutout geometry, native peak Hz (`modeId 2 @ 120 Hz`), active stack, and copy-all export.
    - **Gestures, Display & Lock Privacy, JSON Backup/Restore**.
- **Apple 4-Region Overlay & Multi-Activity Stack (`CapsuleOverlayController` + `DynamicCapsuleUi`)**:
  - `fitInsetsTypes = 0` & optical punch-hole alignment (`cameraCenterY = cutout.heightPx * 0.64f` on top-edge rects) with symmetric side-bubble layout keeping the `180×30 dp` pill pixel-centered at `x = 540 px`.
  - Concentric rounded corners (`38 dp` outer -> proportional inner radii), crisp `#000000` / themed surface with keyline accent glow, 6-bar Draw-phase audio spectrum, thin `SleekScrubber` with `tnum` elapsed/`-remaining`, live-ticking `ChronometerText` timers, Call avatar + Accept/Decline action buttons, Navigation maneuver glyphs, detached `+N` activity bubble (tap to swap, long-press for `StackCard`), and swipe-up-to-tuck.

## Performance Optimizations
- Zero-recomposition morphing: `Modifier.layout` (`animateIntAsState` width/height), `graphicsLayer` (`animateFloatAsState` corner radius shape & optional vinyl rotation), and Draw-phase `Canvas` / `drawBehind` / `drawWithContent` animations.
- Fixed per-state + per-card `WindowManager` surface bounds with `360 ms` delayed shrink and native `120 Hz` `Display.Mode` voting (`DisplayRefreshHelper`).
- `AppIconCache` (`LruCache`) and per-track album art / accent caching.

## Build & Verify
```powershell
# Offline cached Gradle 9.3.1 build + unit tests
& "C:\Users\samuv\.gradle\wrapper\dists\gradle-9.3.1-all\9ot9r568e8zfvvd4mn8rbu1j0\gradle-9.3.1\bin\gradle.bat" testDebugUnitTest assembleDebug --offline --no-daemon
android install --apks="app\build\outputs\apk\debug\app-debug.apk" --device=<serial>
adb shell am start -n com.samuv.mtcapsule/.MainActivity
```
