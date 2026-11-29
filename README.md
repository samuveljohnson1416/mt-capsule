# MT Capsule

A clean-room Kotlin + Jetpack Compose + Material 3 Dynamic Island ("Material Capsule") app built for the **Realme GT Neo 3** (`RMX3561`, Android 12–15, `minSdk 32`, `targetSdk 36`).

## Features (v2.0)
- **Camera Cutout Overlay (`CapsuleAccessibilityService`)**: Auto-calibrates to the phone's `WindowInsets.displayCutout` (`116×96 px` top-center punch-hole on Realme GT Neo 3) with Collapsed (`Hidden` / `Subtle Dot` / `Camera Ring`), Mini Pill, and Expanded Card states.
- **Live Dynamic Cards (`CapsuleNotificationListener`)**:
  - **Media Player**: Real-time `MediaSessionManager` tracking, spinning vinyl album art, cached dominant accent extraction, seek bar, animated equalizer bars, play/pause/next/prev controls, and configurable paused-media timeout.
  - **Turn-by-Turn Navigation**: Live Maps navigation instructions and ETA/distance pill.
  - **Notifications + Inline Quick Reply**: App alerts with `RemoteInput` quick-reply chips & inline reply field, auto-hide delay, and per-app mute filter.
  - **Call, Timer & Progress**: Ongoing calls with live `MM:SS` timer, Clock timers, and download/upload progress bars.
  - **Charging & Flashlight**: Live battery level, charge source, temperature, and torch state.
  - **Quick Sliders & Shortcuts**: Brightness, media volume, sound mode, flashlight toggle, and pinned app launcher shortcuts.
- **Smart Visibility & Lock-Screen Privacy**:
  - Auto-hide in landscape / fullscreen apps, hide on lock screen, mask message content while locked, and per-app blocklist ("Hide capsule in app").
- **Quick Settings Tile (`CapsuleTileService`)**: Toggle MT Capsule directly from the notification shade.
- **Gestures & Mini Capsule Events (`SystemEventMonitor`)**: Tap, Double Tap, Long Press, Swipe Left/Right/Down (Back, Home, Recents, Shade, Quick Settings, Auto-Rotate, Lock, Screenshot, Sliders, Shortcuts) + Charging, Low Battery, Bluetooth, Wi-Fi, Sound Mode, DND, and Torch pop-ups.
- **Backup & Restore**: Export/import complete settings as JSON.

## Performance Optimizations
- Layout-phase size morphing (`Modifier.layout` + `animateIntAsState`) and draw-phase `Modifier.graphicsLayer` / `Modifier.drawWithCache` neon borders to avoid per-frame recomposition.
- `WindowManager.LayoutParams` diffing to eliminate redundant IPC updates.
- Screen-off animation suspension (`ACTION_SCREEN_OFF`) and Reduced Motion mode.
- `AppIconCache` (`LruCache`) and per-track album art / color caching across 1s media ticks.

## Build & Run
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
android install --apks="app\build\outputs\apk\debug\app-debug.apk" --device=<serial>
adb shell am start -n com.samuv.mtcapsule/.MainActivity
```
