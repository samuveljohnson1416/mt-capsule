package com.samuv.mtcapsule.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.ServiceStatus
import com.samuv.mtcapsule.model.TransientEvent
import com.samuv.mtcapsule.overlay.DynamicCapsuleOverlay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    status: ServiceStatus,
    displayState: CapsuleDisplayState,
    activeCard: DynamicCard?,
    orderedCards: List<DynamicCard>,
    transientEvent: TransientEvent?,
    cutoutMetrics: CutoutMetrics,
) {
    val context = LocalContext.current

    val btLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { CapsuleHub.refreshServiceStatus(context) }

    val camLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { CapsuleHub.refreshServiceStatus(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(CapsuleHub.exportSettingsJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "Settings exported", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val json = input.bufferedReader().readText()
                    CapsuleHub.importSettingsJson(json)
                } ?: false
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (imported) "Settings restored" else "Invalid backup file",
                Toast.LENGTH_SHORT,
            ).show()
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "master_toggle", contentType = "hero") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (settings.capsuleEnabled && status.accessibilityEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.capsuleEnabled) "Material Capsule Active" else "Capsule Paused",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (status.accessibilityEnabled) {
                                "Overlay live on your Realme GT Neo 3"
                            } else {
                                "Enable Accessibility permission below to draw above status bar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.capsuleEnabled,
                        onCheckedChange = { enabled ->
                            CapsuleHub.updateSettings { it.copy(capsuleEnabled = enabled) }
                        },
                    )
                }
            }
        }

        item(key = "live_preview", contentType = "preview") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Interactive Preview (${displayState.name.lowercase()})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (orderedCards.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { CapsuleHub.clearDemoCards() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF16181F))
                            .padding(vertical = 18.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DynamicCapsuleOverlay(
                            settings = settings,
                            displayState = displayState,
                            activeCard = activeCard,
                            orderedCards = orderedCards,
                            transientEvent = transientEvent,
                            cutoutMetrics = cutoutMetrics,
                        )
                    }

                    Text(
                        text = "Tap a demo trigger (also renders live on top of your screen once Accessibility is enabled):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.MEDIA) },
                            label = { Text("Music") },
                            leadingIcon = { Icon(Icons.Rounded.MusicNote, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.NOTIFICATION) },
                            label = { Text("Message") },
                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.CHARGING) },
                            label = { Text("Charging") },
                            leadingIcon = { Icon(Icons.Rounded.Bolt, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.PROGRESS) },
                            label = { Text("Download") },
                            leadingIcon = { Icon(Icons.Rounded.Download, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.TIMER) },
                            label = { Text("Timer") },
                            leadingIcon = { Icon(Icons.Rounded.Timer, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.NAVIGATION) },
                            label = { Text("Maps Nav") },
                            leadingIcon = { Icon(Icons.Rounded.Navigation, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.CALL) },
                            label = { Text("Call") },
                            leadingIcon = { Icon(Icons.Rounded.Call, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = { CapsuleHub.triggerDemoCard(CardKind.SLIDERS) },
                            label = { Text("Sliders") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null, Modifier.size(16.dp)) },
                        )
                        AssistChip(
                            onClick = {
                                CapsuleHub.emitEvent(
                                    kind = EventKind.BLUETOOTH,
                                    title = "Buds Connected",
                                    detail = "95%",
                                    accentArgb = 0xFF42A5F5,
                                )
                            },
                            label = { Text("BT Pop-up") },
                            leadingIcon = { Icon(Icons.Rounded.Bluetooth, null, Modifier.size(16.dp)) },
                        )
                    }
                }
            }
        }

        item(key = "permissions_header", contentType = "header") {
            Text(
                text = "Device Permissions & Realme Setup",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item(key = "perm_accessibility", contentType = "perm") {
            PermissionRowCard(
                icon = Icons.Rounded.AccessibilityNew,
                title = "Accessibility Service (Required)",
                description = "Draws the Dynamic Island above the status bar and enables tap/swipe gestures.",
                granted = status.accessibilityEnabled,
                actionLabel = if (status.accessibilityEnabled) "Manage" else "Enable",
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
            )
        }

        item(key = "perm_notifications", contentType = "perm") {
            PermissionRowCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notification Access (Required for Media & Alerts)",
                description = "Reads active music players, downloads, timers, calls, and text notifications.",
                granted = status.notificationAccessEnabled,
                actionLabel = if (status.notificationAccessEnabled) "Manage" else "Allow",
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
            )
        }

        item(key = "perm_write_settings", contentType = "perm") {
            PermissionRowCard(
                icon = Icons.Rounded.Brightness6,
                title = "Modify System Settings",
                description = "Needed for the Brightness slider inside the expanded capsule.",
                granted = status.writeSettingsGranted,
                actionLabel = if (status.writeSettingsGranted) "Allowed" else "Allow",
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    )
                    context.startActivity(intent)
                },
            )
        }

        item(key = "perm_battery", contentType = "perm") {
            PermissionRowCard(
                icon = Icons.Rounded.BatterySaver,
                title = "Unrestricted Battery (Realme UI)",
                description = "Prevents Realme UI from killing the capsule overlay in the background.",
                granted = status.batteryOptimizationIgnored,
                actionLabel = if (status.batteryOptimizationIgnored) "Unrestricted" else "Disable Opt.",
                onClick = {
                    @SuppressLint("BatteryLife")
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    )
                    runCatching { context.startActivity(intent) }.onFailure {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                },
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item(key = "perm_bt", contentType = "perm") {
                PermissionRowCard(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Bluetooth Connect",
                    description = "Shows connected headphone/earbud names in Mini Capsule events.",
                    granted = status.bluetoothPermissionGranted,
                    actionLabel = if (status.bluetoothPermissionGranted) "Allowed" else "Grant",
                    onClick = { btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                )
            }
        }

        item(key = "perm_camera", contentType = "perm") {
            PermissionRowCard(
                icon = Icons.Rounded.FlashlightOn,
                title = "Camera (Torch Control)",
                description = "Allows toggling and detecting the phone flashlight from the capsule.",
                granted = status.cameraPermissionGranted,
                actionLabel = if (status.cameraPermissionGranted) "Allowed" else "Grant",
                onClick = { camLauncher.launch(Manifest.permission.CAMERA) },
            )
        }

        item(key = "backup_restore", contentType = "backup") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Export or restore your Realme GT Neo 3 cutout, gesture, and card setup as JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = { exportLauncher.launch("mt_capsule_backup.json") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Backup, null, Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Import")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (granted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (granted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (granted) {
                FilledTonalButton(onClick = onClick) {
                    Text(actionLabel)
                }
            } else {
                Button(onClick = onClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}
