package com.samuv.mtcapsule.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.ShortcutAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class AppPickerMode(val label: String, val hint: String) {
    SHORTCUTS("Pinned Shortcuts", "Up to 4 quick-launch apps inside the Shortcuts card."),
    MUTE_NOTIFS("Mute Notifications", "Notifications from checked apps will not pop into the capsule."),
    HIDE_IN_APPS("Hide Capsule In App", "Capsule stays hidden while any checked app (games/camera) is open."),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
) {
    val context = LocalContext.current
    val installedApps by produceState(initialValue = emptyList<ShortcutAppInfo>(), context) {
        value = withContext(Dispatchers.IO) {
            CapsuleHub.discoverLauncherPackages(context, limit = 60)
        }
    }
    var pickerMode by rememberSaveable { mutableStateOf(AppPickerMode.SHORTCUTS) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 12.dp,
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "cards_header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Dynamic Cards & Priority",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Toggle cards and reorder priority when multiple events happen at once.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        itemsIndexed(
            items = settings.cardPriorityOrder,
            key = { _, item -> item.name },
            contentType = { _, _ -> "dynamic_card" },
        ) { index, kind ->
            val enabled = kind in settings.enabledDynamicCards
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(kind.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            kind.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = {
                            CapsuleHub.updateSettings { cfg ->
                                val list = cfg.cardPriorityOrder.toMutableList()
                                val prev = list[index - 1]
                                list[index - 1] = list[index]
                                list[index] = prev
                                cfg.copy(cardPriorityOrder = list)
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                    }
                    IconButton(
                        enabled = index < settings.cardPriorityOrder.lastIndex,
                        onClick = {
                            CapsuleHub.updateSettings { cfg ->
                                val list = cfg.cardPriorityOrder.toMutableList()
                                val next = list[index + 1]
                                list[index + 1] = list[index]
                                list[index] = next
                                cfg.copy(cardPriorityOrder = list)
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            CapsuleHub.updateSettings { cfg ->
                                val next = if (checked) {
                                    cfg.enabledDynamicCards + kind
                                } else {
                                    cfg.enabledDynamicCards - kind
                                }
                                cfg.copy(enabledDynamicCards = next)
                            }
                        },
                    )
                }
            }
        }

        item(key = "notif_delay", contentType = "settings") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Multi-card side bubble", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = settings.showSideBubbles,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(showSideBubbles = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Persistent charging pill", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Keep charging visible while plugged in instead of brief iPhone-style popup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.persistentChargingPill,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(persistentChargingPill = checked) }
                            },
                        )
                    }
                    Text("Notification auto-hide delay", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10, 0).forEach { sec ->
                            FilterChip(
                                selected = settings.notificationAutoHideSec == sec,
                                onClick = { CapsuleHub.updateSettings { it.copy(notificationAutoHideSec = sec) } },
                                label = { Text(if (sec == 0) "Manual" else "${sec}s") },
                            )
                        }
                    }
                    Text("Keep paused media in capsule", style = MaterialTheme.typography.titleSmall)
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

        item(key = "app_rules_header", contentType = "header") {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Per-App Rules & Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppPickerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = pickerMode == mode,
                            onClick = { pickerMode = mode },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text(
                    text = pickerMode.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        itemsIndexed(
            items = installedApps,
            key = { _, app -> "${pickerMode.name}_${app.packageName}" },
            contentType = { _, _ -> "shortcut_app" },
        ) { _, app ->
            val selected = when (pickerMode) {
                AppPickerMode.SHORTCUTS -> app.packageName in settings.shortcutPackages
                AppPickerMode.MUTE_NOTIFS -> app.packageName in settings.mutedNotificationPackages
                AppPickerMode.HIDE_IN_APPS -> app.packageName in settings.hiddenAppPackages
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { checked ->
                            CapsuleHub.updateSettings { cfg ->
                                when (pickerMode) {
                                    AppPickerMode.SHORTCUTS -> {
                                        val next = if (checked) {
                                            (cfg.shortcutPackages + app.packageName).distinct().take(4)
                                        } else {
                                            cfg.shortcutPackages - app.packageName
                                        }
                                        cfg.copy(shortcutPackages = next)
                                    }
                                    AppPickerMode.MUTE_NOTIFS -> {
                                        val next = if (checked) {
                                            cfg.mutedNotificationPackages + app.packageName
                                        } else {
                                            cfg.mutedNotificationPackages - app.packageName
                                        }
                                        cfg.copy(mutedNotificationPackages = next)
                                    }
                                    AppPickerMode.HIDE_IN_APPS -> {
                                        val next = if (checked) {
                                            cfg.hiddenAppPackages + app.packageName
                                        } else {
                                            cfg.hiddenAppPackages - app.packageName
                                        }
                                        cfg.copy(hiddenAppPackages = next)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
