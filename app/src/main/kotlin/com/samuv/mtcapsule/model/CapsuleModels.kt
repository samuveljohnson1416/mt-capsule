package com.samuv.mtcapsule.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap

enum class CapsuleDisplayState {
    COLLAPSED,
    MINI,
    EXPANDED,
}

enum class CapsuleMode(val label: String, val description: String) {
    PART_OF_CAMERA(
        label = "Part of camera",
        description = "Wraps directly around the punch-hole camera cutout.",
    ),
    INDEPENDENT(
        label = "Independent capsule",
        description = "Floats just below the status bar so every gesture is unobstructed.",
    ),
}

enum class CollapsedStyle(val label: String) {
    NONE("Seamless (iPhone Idle)"),
    DOT("Subtle Dot"),
    CAMERA_RING("Futuristic Ring"),
}

enum class BounceIntensity(val label: String, val dampingRatio: Float) {
    NONE("Crisp", 1.0f),
    NORMAL("iOS Smooth", 0.80f),
    HIGH("Dynamic Bounce", 0.68f),
    MAX("Elastic", 0.56f),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DAY("Day"),
    NIGHT("Night"),
    OLED("Black (OLED)"),
}

enum class IslandTheme(
    val label: String,
    val bgArgb: Long,
    val fgArgb: Long,
    val secondaryArgb: Long,
    val surfaceArgb: Long,
    val strokeArgb: Long,
    val bgAlpha: Float = 1f,
    val isLight: Boolean = false,
) {
    IPHONE_BLACK(
        label = "iPhone Black",
        bgArgb = 0xFF000000L,
        fgArgb = 0xFFFFFFFFL,
        secondaryArgb = 0xFFAEAEB2L,
        surfaceArgb = 0xFF2C2C2EL,
        strokeArgb = 0x16FFFFFFL,
    ),
    IPHONE_GLASS(
        label = "iPhone Glass",
        bgArgb = 0xFF1C1C1EL,
        fgArgb = 0xFFFFFFFFL,
        secondaryArgb = 0xFFD1D1D6L,
        surfaceArgb = 0x33FFFFFFL,
        strokeArgb = 0x48FFFFFFL,
        bgAlpha = 0.72f,
    ),
    GRAPHITE(
        label = "Graphite",
        bgArgb = 0xFF1C1C1EL,
        fgArgb = 0xFFFFFFFFL,
        secondaryArgb = 0xFFAEAEB2L,
        surfaceArgb = 0xFF3A3A3CL,
        strokeArgb = 0x33FFFFFFL,
    ),
    OCEAN(
        label = "Ocean",
        bgArgb = 0xFF04213AL,
        fgArgb = 0xFFE0F2FFL,
        secondaryArgb = 0xFF9FD3F5L,
        surfaceArgb = 0xFF0B3A5CL,
        strokeArgb = 0x446FA9CFL,
    ),
    ROSE(
        label = "Rose",
        bgArgb = 0xFF2B0A16L,
        fgArgb = 0xFFFFE4ECL,
        secondaryArgb = 0xFFF7B6C8L,
        surfaceArgb = 0xFF4A1426L,
        strokeArgb = 0x44F7B6C8L,
    ),
    LAVENDER(
        label = "Lavender",
        bgArgb = 0xFF1E1433L,
        fgArgb = 0xFFEEE6FFL,
        secondaryArgb = 0xFFCDBAF5L,
        surfaceArgb = 0xFF33255AL,
        strokeArgb = 0x44CDBAF5L,
    ),
    LIGHT(
        label = "Light",
        bgArgb = 0xFFF2F2F7L,
        fgArgb = 0xFF000000L,
        secondaryArgb = 0xFF48484AL,
        surfaceArgb = 0xFFE0E0E6L,
        strokeArgb = 0x26000000L,
        isLight = true,
    ),
}

enum class CardKind(val title: String, val subtitle: String) {
    CALL("Call", "Incoming or ongoing phone and messenger calls with live timer"),
    NAVIGATION("Navigation", "Turn-by-turn directions & ETA from Google Maps"),
    MEDIA("Media Player", "Now playing music with artwork, seek bar & controls"),
    TIMER("Timer & Stopwatch", "Active Clock timers and stopwatches"),
    PROGRESS("Progress & Downloads", "Live progress bars from downloads and updates"),
    NOTIFICATION("Notifications", "App text notifications with inline quick reply"),
    CHARGING("Charging", "AC, USB, or wireless charging battery pill"),
    FLASHLIGHT("Flashlight", "Quick indicator and toggle while torch is on"),
    SLIDERS("Sliders", "Brightness, volume, sound mode & torch card"),
    SHORTCUTS("Shortcuts", "Pinned app quick launcher card"),
}

enum class GestureType(val label: String) {
    TAP("Single Tap"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    SWIPE_DOWN("Swipe Down"),
}

enum class GestureAction(val label: String) {
    OPEN_ACTIVE_CARD("Expand / Collapse Card"),
    SWITCH_NEXT_CARD("Switch Next Card"),
    OPEN_SLIDERS("Open Quick Sliders"),
    OPEN_SHORTCUTS("Open App Shortcuts"),
    MEDIA_PLAY_PAUSE("Media Play / Pause"),
    MEDIA_NEXT("Media Next Track"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    TOGGLE_AUTO_ROTATE("Toggle Auto-Rotate"),
    SCROLL_TO_TOP("Scroll to Top"),
    NAV_BACK("System Back"),
    NAV_HOME("System Home"),
    NAV_RECENTS("Recent Apps"),
    OPEN_NOTIFICATIONS("Notification Shade"),
    OPEN_QUICK_SETTINGS("Quick Settings"),
    LOCK_SCREEN("Lock Screen"),
    TAKE_SCREENSHOT("Take Screenshot"),
    NONE("Do Nothing"),
}

enum class EventKind(val label: String, val description: String) {
    CHARGING("Charging", "Charger connected or disconnected"),
    LOW_BATTERY("Low Battery", "Battery drops to 15% or below"),
    BLUETOOTH("Bluetooth", "Headphones or Bluetooth devices connect/disconnect"),
    WIFI("Wi-Fi", "Wi-Fi network connects or disconnects"),
    SOUND_MODE("Sound Mode", "Ring, Vibrate, or Silent mode changes"),
    DND("Do Not Disturb", "Do Not Disturb turns on or off"),
    FLASHLIGHT("Flashlight", "Flashlight turns on or off"),
}

data class CutoutMetrics(
    val detected: Boolean = false,
    val centerXFraction: Float = 0.5f,
    val topPx: Int = 0,
    val widthPx: Int = 116,
    val heightPx: Int = 96,
    val screenWidthPx: Int = 1080,
)

data class ServiceStatus(
    val accessibilityEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
)

data class CapsuleSettings(
    val capsuleEnabled: Boolean = true,
    val capsuleMode: CapsuleMode = CapsuleMode.PART_OF_CAMERA,
    val collapsedStyle: CollapsedStyle = CollapsedStyle.NONE,
    val collapsedAlpha: Float = 0.85f,
    val collapsedBorderDp: Float = 1.0f,
    val autoDetectCutout: Boolean = true,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val miniWidthDp: Float = 158f,
    val miniHeightDp: Float = 30f,
    val expandedWidthDp: Float = 344f,
    val cornerRadiusDp: Float = 38f,
    val bounceIntensity: BounceIntensity = BounceIntensity.HIGH,
    val animationSpeed: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val islandTheme: IslandTheme = IslandTheme.IPHONE_BLACK,
    val calibrateCutout: Boolean = false,
    val holeSizeDeltaDp: Float = 0f,
    val useMonetColors: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showSideBubbles: Boolean = true,
    val notificationAutoHideSec: Int = 4,
    val hideInLandscape: Boolean = true,
    val hideOnLockScreen: Boolean = false,
    val hideMessageContentOnLockScreen: Boolean = true,
    val hideOwnAppActivity: Boolean = false,
    val rotateAlbumCover: Boolean = true,
    val useVinylStyle: Boolean = false,
    val neonBorderEnabled: Boolean = false,
    val keylineTintEnabled: Boolean = false,
    val reducedMotionMode: Boolean = false,
    val highRefreshRate120Hz: Boolean = true,
    val persistentChargingPill: Boolean = false,
    val keepPausedMediaMinutes: Int = 0,
    val hiddenAppPackages: Set<String> = emptySet(),
    val mutedNotificationPackages: Set<String> = emptySet(),
    val enabledDynamicCards: Set<CardKind> = setOf(
        CardKind.CALL,
        CardKind.NAVIGATION,
        CardKind.MEDIA,
        CardKind.TIMER,
        CardKind.PROGRESS,
        CardKind.NOTIFICATION,
        CardKind.CHARGING,
        CardKind.FLASHLIGHT,
    ),
    val cardPriorityOrder: List<CardKind> = listOf(
        CardKind.CALL,
        CardKind.NAVIGATION,
        CardKind.TIMER,
        CardKind.MEDIA,
        CardKind.PROGRESS,
        CardKind.NOTIFICATION,
        CardKind.CHARGING,
        CardKind.FLASHLIGHT,
    ),
    val enabledEvents: Set<EventKind> = EventKind.entries.toSet(),
    val gestureBindings: Map<GestureType, GestureAction> = mapOf(
        GestureType.TAP to GestureAction.OPEN_ACTIVE_CARD,
        GestureType.DOUBLE_TAP to GestureAction.MEDIA_PLAY_PAUSE,
        GestureType.LONG_PRESS to GestureAction.OPEN_SLIDERS,
        GestureType.SWIPE_LEFT to GestureAction.SWITCH_NEXT_CARD,
        GestureType.SWIPE_RIGHT to GestureAction.OPEN_SHORTCUTS,
        GestureType.SWIPE_DOWN to GestureAction.OPEN_NOTIFICATIONS,
    ),
    val shortcutPackages: List<String> = emptyList(),
)

data class InlineReplySpec(
    val actionTitle: String,
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
    val choices: List<String>,
)

enum class CardActionStyle {
    NORMAL,
    POSITIVE,
    NEGATIVE,
}

data class CardActionButton(
    val title: String,
    val pendingIntent: PendingIntent,
    val style: CardActionStyle = CardActionStyle.NORMAL,
)

sealed interface DynamicCard {
    val id: String
    val kind: CardKind

    data class MediaCard(
        override val id: String = "media",
        val packageName: String,
        val appName: String,
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val albumArt: Bitmap? = null,
        val accentArgb: Int? = null,
        val sessionActivity: PendingIntent? = null,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.MEDIA
    }

    data class NotificationCard(
        override val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val timestampMs: Long,
        val contentIntent: PendingIntent? = null,
        val inlineReply: InlineReplySpec? = null,
        val largeIcon: Bitmap? = null,
        val actions: List<CardActionButton> = emptyList(),
        val isDemo: Boolean = false,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.NOTIFICATION
    }

    data class NavigationCard(
        override val id: String,
        val packageName: String,
        val appName: String,
        val instruction: String,
        val etaOrDistance: String,
        val contentIntent: PendingIntent? = null,
        val maneuverIcon: Bitmap? = null,
        val actions: List<CardActionButton> = emptyList(),
    ) : DynamicCard {
        override val kind: CardKind = CardKind.NAVIGATION
    }

    data class ChargingCard(
        override val id: String = "charging",
        val level: Int,
        val isCharging: Boolean,
        val chargeSource: String,
        val temperatureC: Float,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.CHARGING
    }

    data class ProgressCard(
        override val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val subtitle: String,
        val progress: Int,
        val maxProgress: Int,
        val indeterminate: Boolean,
        val contentIntent: PendingIntent? = null,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.PROGRESS
    }

    data class TimerCard(
        override val id: String,
        val appName: String,
        val label: String,
        val remainingText: String,
        val isPaused: Boolean,
        val chronoBaseElapsedMs: Long = 0L,
        val isCountdown: Boolean = true,
        val contentIntent: PendingIntent? = null,
        val actions: List<CardActionButton> = emptyList(),
    ) : DynamicCard {
        override val kind: CardKind = CardKind.TIMER
    }

    data class CallCard(
        override val id: String,
        val packageName: String = "",
        val callerName: String,
        val statusText: String,
        val isIncoming: Boolean,
        val startedAtElapsedMs: Long,
        val contentIntent: PendingIntent? = null,
        val avatar: Bitmap? = null,
        val actions: List<CardActionButton> = emptyList(),
    ) : DynamicCard {
        override val kind: CardKind = CardKind.CALL
    }

    data class FlashlightCard(
        override val id: String = "flashlight",
        val isEnabled: Boolean,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.FLASHLIGHT
    }

    data class SlidersCard(
        override val id: String = "sliders",
        val brightnessPercent: Int,
        val volumePercent: Int,
        val ringerModeLabel: String,
        val torchEnabled: Boolean,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.SLIDERS
    }

    data class ShortcutsCard(
        override val id: String = "shortcuts",
        val apps: List<ShortcutAppInfo>,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.SHORTCUTS
    }

    data class StackCard(
        override val id: String = "stack",
        val cards: List<DynamicCard>,
    ) : DynamicCard {
        override val kind: CardKind = CardKind.SHORTCUTS
    }
}

data class ShortcutAppInfo(
    val packageName: String,
    val label: String,
)

data class TransientEvent(
    val id: Long = System.currentTimeMillis(),
    val kind: EventKind,
    val title: String,
    val detail: String,
    val accentArgb: Long,
    val progressPercent: Int? = null,
)
