# MT Capsule

A clean-room Kotlin + Jetpack Compose + Material 3 Dynamic Island ("Material Capsule") app built for the **Realme GT Neo 3** (`RMX3561`, Android 12–15, `minSdk 32`, `targetSdk 36`).

## Features (v3 / iPhone-Calibrated Edition)
- **Concentric Punch-Hole Alignment & 120 Hz Overlay (`CapsuleOverlayController` / `DisplayRefreshHelper`)**:
  - Zero-inset (`fitInsetsTypes = 0`) `TYPE_ACCESSIBILITY_OVERLAY` calibrated to Realme GT Neo 3's punch-hole optical center (`x = 540 px`, `cameraCenterY ≈ 61.4 px`) across Collapsed, Mini (`180×30 dp`), and Expanded (`348 dp` wide) states.
  - Custom fixed-center `Layout` anchors the main pill on the camera hole even when a secondary side bubble opens on the right.
  - Native `120 Hz` display mode voting (`preferredDisplayModeId`) when the island is active, plus 360 ms delayed window shrinking to prevent mid-spring clipping.
- **iPhone-Level Live Dynamics (`DynamicCapsuleUi` & `CapsuleHub`)**:
  - True `#000000` OLED blending with liquid-glass specular border, sweeping neon border (`Draw`-phase), Draw-phase 5-bar equalizer waveform, Canvas circular progress halo (`MiniProgressHalo`), and camera-clearance header inside expanded cards.
  - **Swipe-up to tuck**: Swipe up on the Mini Pill to tuck active cards behind a subtle glowing camera ring indicator; tap the ring to untuck.
- **Smart Charging & System Events (`SystemEventMonitor`)**:
  - Displays a 3.2 s `TransientEvent` battery ring when plugged in (never keeping USB debugging or chargers permanently pinned unless **Persistent charging pill** is toggled on in Cards).
- **Live Dynamic Cards (`CapsuleNotificationListener`)**:
  - **Media Player**: Real-time `MediaSessionManager` tracking, spinning vinyl album art, cached dominant accent extraction, seek bar, play/pause/next/prev controls, and configurable paused-media timeout.
  - **Turn-by-Turn Navigation**: Live Maps navigation instructions and ETA/distance pill.
  - **Notifications + Inline Quick Reply**: App alerts with `RemoteInput` quick-reply chips & inline reply field, auto-hide delay, and per-app mute filter.
  - **Call, Timer & Progress**: Ongoing calls with live `MM:SS` timer, Clock timers, and download/upload circular progress.
  - **Quick Sliders & Shortcuts**: Brightness, media volume, sound mode, flashlight toggle, and pinned app launcher shortcuts.
- **Smart Visibility & Lock-Screen Privacy**:
  - Auto-hide in landscape / fullscreen apps, hide on lock screen, mask message content while locked, and per-app blocklist ("Hide capsule in app").
- **Quick Settings Tile (`CapsuleTileService`) & JSON Backup/Restore**.

## Performance Optimizations
- Zero-recomposition morphing: `Modifier.layout` (`animateIntAsState` width/height), `graphicsLayer` (`animateFloatAsState` corner radius shape & vinyl spin), and `Canvas` / `drawBehind` / `drawWithContent` (`State<Float>` reads strictly in Layout/Draw phase).
- Fixed per-state `WindowManager` surface bounds + `LayoutParams` diffing + delayed shrink to avoid per-frame `relayoutWindow` IPC jank.
- `AppIconCache` (`LruCache`) and per-track album art / color caching across 1 s media ticks.

## Build & Run
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
android install --apks="app\build\outputs\apk\debug\app-debug.apk" --device=<serial>
adb shell am start -n com.samuv.mtcapsule/.MainActivity
```
