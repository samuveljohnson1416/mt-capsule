# MT Capsule

A clean-room Kotlin + Jetpack Compose + Material 3 Dynamic Island ("Material Capsule") app built for the **Realme GT Neo 3** (`RMX3561`, Android 12–15, `minSdk 32`, `targetSdk 36`).

## Features (v1)
- **Camera Cutout Overlay (`CapsuleAccessibilityService`)**: Auto-calibrates to the phone's `WindowInsets.displayCutout` (`116×96 px` top-center punch-hole on Realme GT Neo 3) with Collapsed (`None` / `Dot` / `Camera Ring`), Mini Pill, and Expanded Card states.
- **Live Dynamic Cards (`CapsuleNotificationListener`)**:
  - **Media Player**: Real-time `MediaSessionManager` tracking, album artwork, dominant accent extraction, seek bar, animated equalizer bars, and play/pause/next/prev controls.
  - **Notifications, Progress, Timers & Calls**: App alerts with auto-hide delay, download/upload progress bars, active Clock timers, and call cards.
  - **Charging & Flashlight**: Live battery level, charge source, temperature, and torch state.
  - **Quick Sliders & Shortcuts**: Brightness, media volume, sound mode, flashlight toggle, and pinned app launcher shortcuts.
- **Transient Mini Capsule Events (`SystemEventMonitor`)**: Charging plugged/unplugged, low battery, Bluetooth ACL, Wi-Fi connectivity, sound mode, DND, and torch pop-ups.
- **Gesture Engine**: Configurable Single Tap, Double Tap, Long Press, Swipe Left, Swipe Right, and Swipe-Up-to-Collapse.
- **Material You / Monet UI**: 4-tab configuration app (`Home`, `Cards`, `Gestures`, `Cutout`) with System / Day / Night / Black (OLED) themes.

## Build & Run
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.samuv.mtcapsule/.MainActivity
```
