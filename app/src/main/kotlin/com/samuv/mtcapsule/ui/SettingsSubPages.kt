package com.samuv.mtcapsule.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.BounceIntensity
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.GestureAction
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.IslandTheme
import com.samuv.mtcapsule.model.ServiceStatus
import com.samuv.mtcapsule.model.ThemeMode
import com.samuv.mtcapsule.service.CapsuleNotificationListener
import com.samuv.mtcapsule.ui.components.HigActionRow
import com.samuv.mtcapsule.ui.components.HigDivider
import com.samuv.mtcapsule.ui.components.HigGroupedCard
import com.samuv.mtcapsule.ui.components.HigRow
import com.samuv.mtcapsule.ui.components.HigSectionFooter
import com.samuv.mtcapsule.ui.components.HigSectionHeader
import com.samuv.mtcapsule.ui.components.HigSliderRow
import com.samuv.mtcapsule.ui.components.HigSwitchRow
import com.samuv.mtcapsule.ui.components.HigTileIcon
import com.samuv.mtcapsule.ui.theme.HigTileColor
import com.samuv.mtcapsule.ui.theme.LocalHigPalette
import com.samuv.mtcapsule.util.DisplayRefreshHelper
import kotlin.math.roundToInt

enum class SettingsPage(val title: String) {
    LOOK_AND_FIT("Look and fit"),
    GESTURES("Gestures & haptics"),
    PERMISSIONS_KEEP_ALIVE("Setup & keep running"),
    PRIVACY_DISPLAY("Display & lock privacy"),
    DIAGNOSTICS("Diagnostics"),
}

@Composable
private fun HigSubPage(
    title: String,
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    BackHandler(onBack = onBack)
    val hig = LocalHigPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(hig.bg)
            .consumeWindowInsets(innerPadding)
            .padding(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding(),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = hig.blue)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = hig.label,
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        ) {
            content()
        }
    }
}

@Composable
fun LookAndFitPage(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    cutoutMetrics: CutoutMetrics,
    onBack: () -> Unit,
) {
    val hig = LocalHigPalette.current
    HigSubPage(title = SettingsPage.LOOK_AND_FIT.title, innerPadding = innerPadding, onBack = onBack) {
        item(key = "preview_top") {
            LiveIslandPreviewBanner(settings = settings, cutoutMetrics = cutoutMetrics)
            Spacer(Modifier.height(4.dp))
        }

        item(key = "island_themes") {
            HigSectionHeader("Island Theme")
            HigGroupedCard {
                IslandTheme.entries.forEachIndexed { idx, theme ->
                    if (idx > 0) HigDivider()
                    HigRow(
                        title = theme.label,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.bgArgb))
                                    .border(1.dp, hig.separator, CircleShape),
                            )
                        },
                        selected = settings.islandTheme == theme,
                        onClick = { CapsuleHub.updateSettings { it.copy(islandTheme = theme) } },
                    )
                }
            }
        }

        item(key = "when_idle") {
            HigSectionHeader("When Idle")
            HigGroupedCard {
                CollapsedStyle.entries.forEachIndexed { idx, style ->
                    if (idx > 0) HigDivider(indented = false)
                    HigRow(
                        title = style.label,
                        selected = settings.collapsedStyle == style,
                        onClick = { CapsuleHub.updateSettings { it.copy(collapsedStyle = style) } },
                    )
                }
            }
            HigSectionFooter(
                when (settings.collapsedStyle) {
                    CollapsedStyle.NONE -> "Completely invisible at rest. Swiping up on an active card leaves a tiny indicator to bring it back."
                    CollapsedStyle.DOT -> "Renders a subtle minimal dot near the camera hole when nothing is active."
                    CollapsedStyle.CAMERA_RING -> "Draws an atmospheric hardware ring framing your Realme punch-hole camera."
                },
            )
        }

        item(key = "calibrate_cutout") {
            HigSectionHeader("Camera Cutout & Calibration")
            HigGroupedCard {
                HigSwitchRow(
                    title = "Calibrate camera hole",
                    subtitle = "Turns the resting hole bright red so you can align it visually",
                    checked = settings.calibrateCutout,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(calibrateCutout = on) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Hole size fine-tune",
                    valueText = "${settings.holeSizeDeltaDp.roundToInt()} dp",
                    value = settings.holeSizeDeltaDp,
                    range = -12f..20f,
                    onValueChange = { d -> CapsuleHub.updateSettings { it.copy(holeSizeDeltaDp = d) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Horizontal offset",
                    valueText = "${settings.offsetXDp.roundToInt()} dp",
                    value = settings.offsetXDp,
                    range = -60f..60f,
                    onValueChange = { x -> CapsuleHub.updateSettings { it.copy(offsetXDp = x) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Vertical offset",
                    valueText = "${settings.offsetYDp.roundToInt()} dp",
                    value = settings.offsetYDp,
                    range = -20f..40f,
                    onValueChange = { y -> CapsuleHub.updateSettings { it.copy(offsetYDp = y) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Auto-detect cutout",
                    subtitle = if (cutoutMetrics.detected) {
                        "Detected ${cutoutMetrics.widthPx}×${cutoutMetrics.heightPx}px"
                    } else {
                        "Fallback Realme top-center profile"
                    },
                    checked = settings.autoDetectCutout,
                    onCheckedChange = { auto -> CapsuleHub.updateSettings { it.copy(autoDetectCutout = auto) } },
                )
                HigDivider(indented = false)
                CapsuleMode.entries.forEachIndexed { idx, mode ->
                    if (idx > 0) HigDivider(indented = false)
                    HigRow(
                        title = mode.label,
                        subtitle = mode.description,
                        selected = settings.capsuleMode == mode,
                        onClick = { CapsuleHub.updateSettings { it.copy(capsuleMode = mode) } },
                    )
                }
            }
        }

        item(key = "size_shape") {
            HigSectionHeader("Size, Corners & Physics")
            HigGroupedCard {
                HigSliderRow(
                    title = "Compact pill width",
                    valueText = "${settings.miniWidthDp.roundToInt()} dp",
                    value = settings.miniWidthDp,
                    range = 140f..250f,
                    onValueChange = { w -> CapsuleHub.updateSettings { it.copy(miniWidthDp = w) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Compact pill height",
                    valueText = "${settings.miniHeightDp.roundToInt()} dp",
                    value = settings.miniHeightDp,
                    range = 26f..38f,
                    onValueChange = { h -> CapsuleHub.updateSettings { it.copy(miniHeightDp = h) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Expanded width",
                    valueText = "${settings.expandedWidthDp.roundToInt()} dp",
                    value = settings.expandedWidthDp,
                    range = 280f..380f,
                    onValueChange = { w -> CapsuleHub.updateSettings { it.copy(expandedWidthDp = w) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Concentric corner radius",
                    valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                    value = settings.cornerRadiusDp,
                    range = 18f..42f,
                    onValueChange = { r -> CapsuleHub.updateSettings { it.copy(cornerRadiusDp = r) } },
                )
                HigDivider(indented = false)
                HigSliderRow(
                    title = "Animation speed",
                    valueText = "${(settings.animationSpeed * 100).roundToInt()}%",
                    value = settings.animationSpeed,
                    range = 0.6f..1.8f,
                    onValueChange = { sp -> CapsuleHub.updateSettings { it.copy(animationSpeed = sp) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Dynamic neon sweep outline",
                    checked = settings.neonBorderEnabled,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(neonBorderEnabled = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Keyline tint & top radial glow",
                    checked = settings.keylineTintEnabled,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(keylineTintEnabled = on) } },
                )
                HigDivider(indented = false)
                BounceIntensity.entries.forEach { bounce ->
                    HigDivider(indented = false)
                    HigRow(
                        title = "Spring: ${bounce.label}",
                        selected = settings.bounceIntensity == bounce,
                        onClick = { CapsuleHub.updateSettings { it.copy(bounceIntensity = bounce) } },
                    )
                }
            }
        }

        item(key = "reset_look") {
            Spacer(Modifier.height(14.dp))
            HigGroupedCard {
                HigActionRow(
                    title = "Reset Look & Cutout Position",
                    destructive = true,
                ) {
                    CapsuleHub.updateSettings {
                        it.copy(
                            autoDetectCutout = true,
                            calibrateCutout = false,
                            holeSizeDeltaDp = 0f,
                            offsetXDp = 0f,
                            offsetYDp = 0f,
                            miniWidthDp = 158f,
                            miniHeightDp = 30f,
                            expandedWidthDp = 344f,
                            cornerRadiusDp = 38f,
                            islandTheme = IslandTheme.IPHONE_BLACK,
                            collapsedStyle = CollapsedStyle.NONE,
                            bounceIntensity = BounceIntensity.HIGH,
                            animationSpeed = 1.0f,
                            neonBorderEnabled = false,
                            keylineTintEnabled = false,
                            reducedMotionMode = false,
                            keepPausedMediaMinutes = 0,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GesturesPage(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    onBack: () -> Unit,
) {
    val hig = LocalHigPalette.current
    HigSubPage(title = SettingsPage.GESTURES.title, innerPadding = innerPadding, onBack = onBack) {
        item(key = "gesture_rows") {
            HigSectionHeader("Touch & Swipe Bindings")
            HigGroupedCard {
                GestureType.entries.forEachIndexed { idx, gesture ->
                    if (idx > 0) HigDivider()
                    var menuOpen by remember { mutableStateOf(false) }
                    val current = settings.gestureBindings[gesture] ?: GestureAction.NONE
                    Box {
                        HigRow(
                            title = gesture.label,
                            leading = { HigTileIcon(Icons.Rounded.TouchApp, HigTileColor.Orange) },
                            value = current.label,
                            chevron = true,
                            onClick = { menuOpen = true },
                        )
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            GestureAction.entries.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.label) },
                                    onClick = {
                                        menuOpen = false
                                        CapsuleHub.updateSettings { cfg ->
                                            cfg.copy(gestureBindings = cfg.gestureBindings + (gesture to action))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                HigDivider()
                HigRow(
                    title = "Swipe Up",
                    subtitle = "Always tucks the Mini pill behind the cutout or collapses Expanded",
                    leading = { HigTileIcon(Icons.Rounded.Tune, HigTileColor.Gray) },
                    value = "Tuck / Collapse",
                )
            }
        }
        item(key = "haptics_row") {
            HigSectionHeader("Feedback")
            HigGroupedCard {
                HigSwitchRow(
                    title = "Haptic feedback",
                    subtitle = "Tactile vibration when tapping, switching, or tucking",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(hapticsEnabled = on) } },
                )
            }
            HigSectionFooter(
                "Tip: Set Single Tap to \"Expand / Collapse Card\" for classic iPhone Dynamic Island behaviour.",
            )
        }
    }
}

@SuppressLint("BatteryLife")
@Composable
fun PermissionsKeepRunningPage(
    innerPadding: PaddingValues,
    status: ServiceStatus,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val hig = LocalHigPalette.current
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        CapsuleHub.refreshServiceStatus(context)
    }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        CapsuleHub.refreshServiceStatus(context)
    }

    HigSubPage(title = SettingsPage.PERMISSIONS_KEEP_ALIVE.title, innerPadding = innerPadding, onBack = onBack) {
        item(key = "required_access") {
            HigSectionHeader("Required Access")
            HigGroupedCard {
                HigRow(
                    title = "Accessibility Service",
                    subtitle = "Draws the Dynamic Island over status bar & lock screen",
                    leading = { HigTileIcon(Icons.Rounded.AccessibilityNew, HigTileColor.Blue) },
                    value = if (status.accessibilityEnabled) "On" else "Off",
                    valueColor = if (status.accessibilityEnabled) hig.green else hig.orange,
                    chevron = true,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                )
                HigDivider()
                HigRow(
                    title = "Notification Access",
                    subtitle = "Reads live media, calls, timers, navigation & quick replies on device",
                    leading = { HigTileIcon(Icons.Rounded.NotificationsActive, HigTileColor.Red) },
                    value = if (status.notificationAccessEnabled) "On" else "Off",
                    valueColor = if (status.notificationAccessEnabled) hig.green else hig.orange,
                    chevron = true,
                    onClick = {
                        val detail = Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS").putExtra(
                            "android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME",
                            ComponentName(context, CapsuleNotificationListener::class.java).flattenToString(),
                        )
                        runCatching { context.startActivity(detail) }.onFailure {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    },
                )
            }
            HigSectionFooter(
                "Android 13/14 Sideloaded APKs: If either toggle says \"Controlled by restricted setting\", tap Unlock Restricted Settings below → ⋮ top right → Allow restricted settings.",
            )
        }

        item(key = "restricted_helper") {
            HigSectionHeader("Restricted Settings & ColorOS Keep-Alive")
            HigGroupedCard {
                HigRow(
                    title = "Unlock Restricted Settings (App Info)",
                    subtitle = "Tap App Info → ⋮ (top right) → Allow restricted settings",
                    leading = { HigTileIcon(Icons.Rounded.Settings, HigTileColor.Gray) },
                    chevron = true,
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                )
                HigDivider()
                HigRow(
                    title = "Battery Optimization",
                    subtitle = "Realme / ColorOS: Allow background activity & auto-launch",
                    leading = { HigTileIcon(Icons.Rounded.BatterySaver, HigTileColor.Green) },
                    value = if (status.batteryOptimizationIgnored) "Unrestricted" else "Restricting",
                    valueColor = if (status.batteryOptimizationIgnored) hig.green else hig.orange,
                    chevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}"),
                                ),
                            )
                        }.onFailure {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    },
                )
            }
        }

        item(key = "optional_access") {
            HigSectionHeader("Optional Hardware & Controls")
            HigGroupedCard {
                HigRow(
                    title = "Modify System Settings",
                    subtitle = "Allows brightness slider & auto-rotate toggle in Quick Sliders",
                    leading = { HigTileIcon(Icons.Rounded.Tune, HigTileColor.Orange) },
                    value = if (status.writeSettingsGranted) "On" else "Off",
                    chevron = true,
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                )
                HigDivider()
                HigRow(
                    title = "Bluetooth Connect",
                    subtitle = "Displays connected headphones & earbuds",
                    leading = { HigTileIcon(Icons.Rounded.Bluetooth, HigTileColor.Blue) },
                    value = if (status.bluetoothPermissionGranted) "On" else "Allow",
                    chevron = !status.bluetoothPermissionGranted,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    },
                )
                HigDivider()
                HigRow(
                    title = "Camera (Torch Control)",
                    leading = { HigTileIcon(Icons.Rounded.CameraAlt, HigTileColor.Yellow) },
                    value = if (status.cameraPermissionGranted) "On" else "Allow",
                    chevron = !status.cameraPermissionGranted,
                    onClick = { camLauncher.launch(Manifest.permission.CAMERA) },
                )
            }
        }
    }
}

@Composable
fun DisplayPrivacyPage(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    onBack: () -> Unit,
) {
    HigSubPage(title = SettingsPage.PRIVACY_DISPLAY.title, innerPadding = innerPadding, onBack = onBack) {
        item(key = "app_appearance") {
            HigSectionHeader("App Theme")
            HigGroupedCard {
                ThemeMode.entries.forEachIndexed { idx, mode ->
                    if (idx > 0) HigDivider(indented = false)
                    HigRow(
                        title = mode.label,
                        selected = settings.themeMode == mode,
                        onClick = { CapsuleHub.updateSettings { it.copy(themeMode = mode) } },
                    )
                }
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Dynamic Monet accents",
                    subtitle = "Blend Material You wallpaper accent on top of HIG surfaces",
                    checked = settings.useMonetColors,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(useMonetColors = on) } },
                )
            }
        }

        item(key = "display_perf") {
            HigSectionHeader("Smoothness & Display")
            HigGroupedCard {
                HigSwitchRow(
                    title = "Native 120 Hz Refresh Lock",
                    subtitle = "Votes highest hardware display mode while animating or inside app",
                    checked = settings.highRefreshRate120Hz,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(highRefreshRate120Hz = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Reduced motion mode",
                    subtitle = "Removes bouncy overshoot springs & infinite sweeps",
                    checked = settings.reducedMotionMode,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(reducedMotionMode = on) } },
                )
            }
        }

        item(key = "privacy_hide") {
            HigSectionHeader("Privacy & Visibility")
            HigGroupedCard {
                HigSwitchRow(
                    title = "Hide in landscape",
                    subtitle = "Auto-hides overlay during fullscreen video & gaming",
                    checked = settings.hideInLandscape,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(hideInLandscape = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Hide on lock screen",
                    checked = settings.hideOnLockScreen,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(hideOnLockScreen = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Mask message text when locked",
                    subtitle = "Shows only sender app icon and lock icon on lock screen",
                    checked = settings.hideMessageContentOnLockScreen,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(hideMessageContentOnLockScreen = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Hide app's own card while open",
                    subtitle = "Hides notification/media card while that app is foregrounded",
                    checked = settings.hideOwnAppActivity,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(hideOwnAppActivity = on) } },
                )
            }
        }
    }
}

@Composable
fun DiagnosticsPage(
    innerPadding: PaddingValues,
    status: ServiceStatus,
    cutoutMetrics: CutoutMetrics,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val orderedCards by CapsuleHub.orderedCards.collectAsStateWithLifecycle()
    val displayState by CapsuleHub.displayState.collectAsStateWithLifecycle()
    val isTucked by CapsuleHub.isTucked.collectAsStateWithLifecycle()
    val hiddenReason by CapsuleHub.hiddenReason.collectAsStateWithLifecycle()
    val fgPkg by CapsuleHub.foregroundPackage.collectAsStateWithLifecycle()
    val listenerBound by CapsuleHub.notificationListenerBound.collectAsStateWithLifecycle()
    val lastNotif by CapsuleHub.lastNotificationLog.collectAsStateWithLifecycle()
    val peakMode = remember(context) { DisplayRefreshHelper.resolvePeakMode(context) }

    val diagRows: List<Pair<String, String>> = listOf(
        "Accessibility enabled" to status.accessibilityEnabled.toString(),
        "Listener connected" to "${status.notificationAccessEnabled} (bound=$listenerBound)",
        "Overlay state" to "${displayState.name} (tucked=$isTucked)",
        "Hidden reason" to hiddenReason,
        "Foreground package" to (fgPkg ?: "Unknown"),
        "Cutout detected" to "${cutoutMetrics.detected} · ${cutoutMetrics.widthPx}×${cutoutMetrics.heightPx}px @ top=${cutoutMetrics.topPx}",
        "Screen / CenterX" to "${cutoutMetrics.screenWidthPx}px · fraction=${cutoutMetrics.centerXFraction}",
        "Peak Display Mode" to "modeId=${peakMode.modeId} @ ${peakMode.refreshRateHz.roundToInt()} Hz",
        "Last Notification" to lastNotif,
        "Active Stack (${orderedCards.size})" to orderedCards.joinToString { it.kind.name }.ifEmpty { "None" },
        "Device" to "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
    )

    HigSubPage(title = SettingsPage.DIAGNOSTICS.title, innerPadding = innerPadding, onBack = onBack) {
        item(key = "diag_list") {
            HigSectionHeader("Live Telemetry")
            HigGroupedCard {
                diagRows.forEachIndexed { idx, (k, v) ->
                    if (idx > 0) HigDivider(indented = false)
                    HigRow(title = k, subtitle = v)
                }
            }
        }
        item(key = "diag_actions") {
            Spacer(Modifier.height(14.dp))
            HigGroupedCard {
                HigActionRow(title = "Copy All Diagnostics") {
                    val clip = diagRows.joinToString("\n") { "${it.first}: ${it.second}" }
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("mtcapsule_diagnostics", clip))
                    Toast.makeText(context, "Copied diagnostics to clipboard", Toast.LENGTH_SHORT).show()
                }
                HigDivider(indented = false)
                HigActionRow(title = "Clear Active Cards", destructive = true) {
                    CapsuleHub.clearDemoCards()
                    Toast.makeText(context, "Cleared active demo cards", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
