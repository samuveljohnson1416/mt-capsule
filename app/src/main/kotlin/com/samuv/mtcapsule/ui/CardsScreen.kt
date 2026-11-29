package com.samuv.mtcapsule.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.ShortcutAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CardsScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
) {
    val context = LocalContext.current
    val installedApps by produceState(initialValue = emptyList<ShortcutAppInfo>(), context) {
        value = withContext(Dispatchers.IO) {
            CapsuleHub.discoverLauncherPackages(context, limit = 40)
        }
    }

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
                    Text("Notification auto-hide delay", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10, 0).forEach { sec ->
                            FilterChip(
                                selected = settings.notificationAutoHideSec == sec,
                                onClick = { CapsuleHub.updateSettings { it.copy(notificationAutoHideSec = sec) } },
                                label = { Text(if (sec == 0) "Manual" else "${sec}s") },
                            )
                        }
                    }
                }
            }
        }

        item(key = "shortcuts_header", contentType = "header") {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = "Pinned Shortcut Apps (up to 4)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Shown when opening the Shortcuts card (${settings.shortcutPackages.size}/4 selected).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        itemsIndexed(
            items = installedApps,
            key = { _, app -> app.packageName },
            contentType = { _, _ -> "shortcut_app" },
        ) { _, app ->
            val selected = app.packageName in settings.shortcutPackages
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
                                val next = if (checked) {
                                    (cfg.shortcutPackages + app.packageName).distinct().take(4)
                                } else {
                                    cfg.shortcutPackages - app.packageName
                                }
                                cfg.copy(shortcutPackages = next)
                            }
                        },
                    )
                }
            }
        }
    }
}
