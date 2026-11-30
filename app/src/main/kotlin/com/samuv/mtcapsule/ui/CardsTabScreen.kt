package com.samuv.mtcapsule.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.ui.components.HigDivider
import com.samuv.mtcapsule.ui.components.HigGroupedCard
import com.samuv.mtcapsule.ui.components.HigPage
import com.samuv.mtcapsule.ui.components.HigRow
import com.samuv.mtcapsule.ui.components.HigSectionFooter
import com.samuv.mtcapsule.ui.components.HigSectionHeader
import com.samuv.mtcapsule.ui.components.HigSwitchRow
import com.samuv.mtcapsule.ui.components.HigTileIcon
import com.samuv.mtcapsule.ui.theme.HigTileColor
import com.samuv.mtcapsule.ui.theme.LocalHigPalette
import com.samuv.mtcapsule.util.AppIconCache

private enum class AppRuleMode(val label: String) {
    SHORTCUTS("Pinned Apps"),
    MUTE_NOTIFS("Mute in Island"),
    HIDE_IN_APPS("Hide Island In App"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsTabScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
) {
    val context = LocalContext.current
    val hig = LocalHigPalette.current
    val orderedKinds = settings.cardPriorityOrder
    val allApps = remember(context) { CapsuleHub.discoverLauncherPackages(context) }
    var appRuleMode by remember { mutableStateOf(AppRuleMode.SHORTCUTS) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(allApps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allApps else allApps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }

    HigPage(
        title = "Cards",
        subtitle = "Control stack priority, multi-activity bubbles, events, and per-app rules.",
        innerPadding = innerPadding,
    ) {
        item(key = "cards_priority", contentType = "group") {
            HigSectionHeader(title = "What Shows & Priority")
            HigGroupedCard {
                orderedKinds.forEachIndexed { idx, kind ->
                    if (idx > 0) HigDivider()
                    val enabled = kind in settings.enabledDynamicCards
                    val (icon, tileColor) = cardIconStyle(kind)
                    HigRow(
                        title = kind.title,
                        subtitle = "#${idx + 1} · ${kind.subtitle}",
                        leading = { HigTileIcon(icon = icon, tileColor = tileColor) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        CapsuleHub.updateSettings { cfg ->
                                            val list = cfg.cardPriorityOrder.toMutableList()
                                            if (idx > 0 && idx < list.size) {
                                                list.add(idx - 1, list.removeAt(idx))
                                            }
                                            cfg.copy(cardPriorityOrder = list)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (idx > 0) hig.blue else hig.separator,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    enabled = idx < orderedKinds.lastIndex,
                                    onClick = {
                                        CapsuleHub.updateSettings { cfg ->
                                            val list = cfg.cardPriorityOrder.toMutableList()
                                            if (idx >= 0 && idx < list.lastIndex) {
                                                list.add(idx + 1, list.removeAt(idx))
                                            }
                                            cfg.copy(cardPriorityOrder = list)
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (idx < orderedKinds.lastIndex) hig.blue else hig.separator,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { checked ->
                                        CapsuleHub.updateSettings { cfg ->
                                            val next = if (checked) cfg.enabledDynamicCards + kind else cfg.enabledDynamicCards - kind
                                            cfg.copy(enabledDynamicCards = next)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = hig.green,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = hig.fill,
                                        uncheckedBorderColor = Color.Transparent,
                                    ),
                                )
                            }
                        },
                    )
                }
            }
        }

        item(key = "card_behaviour", contentType = "group") {
            HigSectionHeader(title = "Card Behaviour")
            HigGroupedCard {
                HigSwitchRow(
                    title = "Side activity circle (+N stack)",
                    subtitle = "Tap to swap active card; long-press to list all running",
                    checked = settings.showSideBubbles,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(showSideBubbles = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Persistent charging pill",
                    subtitle = "Off = brief 3.2s iOS charging ring popup instead of permanent notch",
                    checked = settings.persistentChargingPill,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(persistentChargingPill = on) } },
                )
                HigDivider(indented = false)
                HigSwitchRow(
                    title = "Spinning vinyl album art",
                    subtitle = "Off uses iOS-style concentric rounded-square artwork",
                    checked = settings.useVinylStyle,
                    onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(useVinylStyle = on) } },
                )
                HigDivider(indented = false)
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("Notification auto-hide delay", style = MaterialTheme.typography.bodyLarge, color = hig.label)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10, 0).forEach { sec ->
                            FilterChip(
                                selected = settings.notificationAutoHideSec == sec,
                                onClick = { CapsuleHub.updateSettings { it.copy(notificationAutoHideSec = sec) } },
                                label = { Text(if (sec == 0) "Manual" else "${sec}s") },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Keep paused media", style = MaterialTheme.typography.bodyLarge, color = hig.label)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 5, 15).forEach { mins ->
                            FilterChip(
                                selected = settings.keepPausedMediaMinutes == mins,
                                onClick = { CapsuleHub.updateSettings { it.copy(keepPausedMediaMinutes = mins) } },
                                label = { Text(if (mins == 0) "Hide Now" else "${mins}m") },
                            )
                        }
                    }
                }
            }
        }

        item(key = "system_events", contentType = "group") {
            HigSectionHeader(title = "System Glimpses")
            HigGroupedCard {
                EventKind.entries.forEachIndexed { idx, kind ->
                    if (idx > 0) HigDivider()
                    val (icon, tileColor) = eventIconStyle(kind)
                    HigSwitchRow(
                        title = kind.label,
                        subtitle = kind.description,
                        checked = kind in settings.enabledEvents,
                        onCheckedChange = { checked ->
                            CapsuleHub.updateSettings { cfg ->
                                val next = if (checked) cfg.enabledEvents + kind else cfg.enabledEvents - kind
                                cfg.copy(enabledEvents = next)
                            }
                        },
                        leading = { HigTileIcon(icon = icon, tileColor = tileColor) },
                    )
                }
            }
        }

        item(key = "app_rules", contentType = "group") {
            HigSectionHeader(title = "Apps & Shortcuts")
            HigGroupedCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppRuleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = appRuleMode == mode,
                                onClick = { appRuleMode = mode },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search ${allApps.size} installed apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                filteredApps.take(40).forEach { app ->
                    HigDivider()
                    val iconBmp = remember(app.packageName) {
                        AppIconCache.getIcon(context, app.packageName, 72)
                    }
                    val checked = when (appRuleMode) {
                        AppRuleMode.SHORTCUTS -> app.packageName in settings.shortcutPackages
                        AppRuleMode.MUTE_NOTIFS -> app.packageName in settings.mutedNotificationPackages
                        AppRuleMode.HIDE_IN_APPS -> app.packageName in settings.hiddenAppPackages
                    }
                    HigSwitchRow(
                        title = app.label,
                        subtitle = app.packageName,
                        checked = checked,
                        onCheckedChange = { on ->
                            CapsuleHub.updateSettings { cfg ->
                                when (appRuleMode) {
                                    AppRuleMode.SHORTCUTS -> {
                                        val next = if (on) {
                                            (cfg.shortcutPackages + app.packageName).distinct().take(6)
                                        } else {
                                            cfg.shortcutPackages - app.packageName
                                        }
                                        cfg.copy(shortcutPackages = next)
                                    }
                                    AppRuleMode.MUTE_NOTIFS -> cfg.copy(
                                        mutedNotificationPackages = if (on) cfg.mutedNotificationPackages + app.packageName
                                        else cfg.mutedNotificationPackages - app.packageName,
                                    )
                                    AppRuleMode.HIDE_IN_APPS -> cfg.copy(
                                        hiddenAppPackages = if (on) cfg.hiddenAppPackages + app.packageName
                                        else cfg.hiddenAppPackages - app.packageName,
                                    )
                                }
                            }
                        },
                        leading = {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp)),
                                )
                            } else {
                                HigTileIcon(Icons.Rounded.Notifications, HigTileColor.Gray)
                            }
                        },
                    )
                }
            }
            HigSectionFooter(
                if (filteredApps.size > 40) "Showing first 40 matches. Type above to filter all ${allApps.size} apps."
                else "Up to 6 pinned shortcut apps fit in the Shortcuts card.",
            )
        }
    }
}

private fun cardIconStyle(kind: CardKind): Pair<ImageVector, Color> = when (kind) {
    CardKind.CALL -> Icons.Rounded.Call to HigTileColor.Green
    CardKind.NAVIGATION -> Icons.Rounded.Navigation to HigTileColor.Blue
    CardKind.MEDIA -> Icons.Rounded.MusicNote to HigTileColor.Pink
    CardKind.TIMER -> Icons.Rounded.Timer to HigTileColor.Orange
    CardKind.PROGRESS -> Icons.Rounded.Download to HigTileColor.Indigo
    CardKind.NOTIFICATION -> Icons.Rounded.Notifications to HigTileColor.Red
    CardKind.CHARGING -> Icons.Rounded.BatteryChargingFull to HigTileColor.Green
    CardKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn to HigTileColor.Yellow
    CardKind.SLIDERS -> Icons.AutoMirrored.Rounded.VolumeUp to HigTileColor.Teal
    CardKind.SHORTCUTS -> Icons.Rounded.Notifications to HigTileColor.Gray
}

private fun eventIconStyle(kind: EventKind): Pair<ImageVector, Color> = when (kind) {
    EventKind.CHARGING -> Icons.Rounded.BatteryChargingFull to HigTileColor.Green
    EventKind.LOW_BATTERY -> Icons.Rounded.BatteryChargingFull to HigTileColor.Red
    EventKind.BLUETOOTH -> Icons.Rounded.BluetoothConnected to HigTileColor.Blue
    EventKind.WIFI -> Icons.Rounded.Wifi to HigTileColor.Teal
    EventKind.SOUND_MODE -> Icons.AutoMirrored.Rounded.VolumeUp to HigTileColor.Purple
    EventKind.DND -> Icons.Rounded.DoNotDisturbOn to HigTileColor.Indigo
    EventKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn to HigTileColor.Orange
}
