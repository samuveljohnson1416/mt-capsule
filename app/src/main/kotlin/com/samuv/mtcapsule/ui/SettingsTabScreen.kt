package com.samuv.mtcapsule.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.ServiceStatus
import com.samuv.mtcapsule.ui.components.HigDivider
import com.samuv.mtcapsule.ui.components.HigGroupedCard
import com.samuv.mtcapsule.ui.components.HigNavRow
import com.samuv.mtcapsule.ui.components.HigPage
import com.samuv.mtcapsule.ui.components.HigRow
import com.samuv.mtcapsule.ui.components.HigSectionFooter
import com.samuv.mtcapsule.ui.components.HigSectionHeader
import com.samuv.mtcapsule.ui.components.HigSwitchRow
import com.samuv.mtcapsule.ui.components.HigTileIcon
import com.samuv.mtcapsule.ui.theme.HigTileColor
import kotlin.math.roundToInt

@Composable
fun SettingsTabScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    status: ServiceStatus,
    cutoutMetrics: CutoutMetrics,
    activeSubPage: SettingsPage?,
    onNavigate: (SettingsPage?) -> Unit,
) {
    when (activeSubPage) {
        SettingsPage.LOOK_AND_FIT -> {
            LookAndFitPage(
                innerPadding = innerPadding,
                settings = settings,
                cutoutMetrics = cutoutMetrics,
                onBack = { onNavigate(null) },
            )
            return
        }
        SettingsPage.GESTURES -> {
            GesturesPage(
                innerPadding = innerPadding,
                settings = settings,
                onBack = { onNavigate(null) },
            )
            return
        }
        SettingsPage.PERMISSIONS_KEEP_ALIVE -> {
            PermissionsKeepRunningPage(
                innerPadding = innerPadding,
                status = status,
                onBack = { onNavigate(null) },
            )
            return
        }
        SettingsPage.PRIVACY_DISPLAY -> {
            DisplayPrivacyPage(
                innerPadding = innerPadding,
                settings = settings,
                onBack = { onNavigate(null) },
            )
            return
        }
        SettingsPage.DIAGNOSTICS -> {
            DiagnosticsPage(
                innerPadding = innerPadding,
                status = status,
                cutoutMetrics = cutoutMetrics,
                onBack = { onNavigate(null) },
            )
            return
        }
        null -> Unit
    }

    val context = LocalContext.current
    val setupReady = status.accessibilityEnabled && status.notificationAccessEnabled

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
                    CapsuleHub.importSettingsJson(input.bufferedReader().readText())
                } ?: false
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (imported) "Settings restored" else "Invalid backup file",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    HigPage(
        title = "Settings",
        innerPadding = innerPadding,
    ) {
        if (setupReady) {
            item(key = "settings_master") {
                HigGroupedCard {
                    HigSwitchRow(
                        title = "Dynamic Island",
                        checked = settings.capsuleEnabled,
                        onCheckedChange = { on -> CapsuleHub.updateSettings { it.copy(capsuleEnabled = on) } },
                        leading = { HigTileIcon(Icons.Rounded.PowerSettingsNew, HigTileColor.Black) },
                    )
                }
                HigSectionFooter("Add the MT Capsule Quick Settings tile to toggle the island from anywhere.")
            }
        }

        item(key = "island_group") {
            HigSectionHeader("Island")
            HigGroupedCard {
                HigNavRow(
                    title = "Look and fit",
                    icon = Icons.Rounded.Palette,
                    tileColor = HigTileColor.Purple,
                    value = settings.islandTheme.label,
                    onClick = { onNavigate(SettingsPage.LOOK_AND_FIT) },
                )
                HigDivider()
                HigNavRow(
                    title = "Gestures & haptics",
                    icon = Icons.Rounded.TouchApp,
                    tileColor = HigTileColor.Orange,
                    value = settings.gestureBindings[com.samuv.mtcapsule.model.GestureType.TAP]?.label,
                    onClick = { onNavigate(SettingsPage.GESTURES) },
                )
                HigDivider()
                HigNavRow(
                    title = "Display & lock privacy",
                    icon = Icons.Rounded.Visibility,
                    tileColor = HigTileColor.Blue,
                    value = if (settings.highRefreshRate120Hz) "120 Hz" else settings.themeMode.label,
                    onClick = { onNavigate(SettingsPage.PRIVACY_DISPLAY) },
                )
            }
        }

        item(key = "setup_group") {
            HigSectionHeader("Setup & Help")
            HigGroupedCard {
                HigNavRow(
                    title = "Permissions & keep running",
                    icon = Icons.Rounded.Shield,
                    tileColor = HigTileColor.Green,
                    value = if (setupReady) "Ready" else "Needs setup",
                    onClick = { onNavigate(SettingsPage.PERMISSIONS_KEEP_ALIVE) },
                )
                HigDivider()
                HigNavRow(
                    title = "Diagnostics",
                    icon = Icons.Rounded.Info,
                    tileColor = HigTileColor.Gray,
                    value = if (cutoutMetrics.detected) "${cutoutMetrics.widthPx}×${cutoutMetrics.heightPx}" else null,
                    onClick = { onNavigate(SettingsPage.DIAGNOSTICS) },
                )
            }
        }

        item(key = "backup_group") {
            HigSectionHeader("Backup & About")
            HigGroupedCard {
                HigNavRow(
                    title = "Export JSON Settings",
                    icon = Icons.Rounded.Backup,
                    tileColor = HigTileColor.Teal,
                    onClick = { exportLauncher.launch("mtcapsule-settings.json") },
                )
                HigDivider()
                HigNavRow(
                    title = "Import JSON Settings",
                    icon = Icons.Rounded.Restore,
                    tileColor = HigTileColor.Indigo,
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                )
                HigDivider()
                HigRow(
                    title = "MT Capsule · Clean-Room Edition",
                    subtitle = "v3.0 · 120 Hz Compose · Cutout center=${cutoutMetrics.centerXFraction} · radius=${settings.cornerRadiusDp.roundToInt()}dp",
                    leading = { HigTileIcon(Icons.Rounded.BatterySaver, HigTileColor.Black) },
                )
            }
            HigSectionFooter("Runs offline on your Realme GT Neo 3 with zero internet permission.")
        }
    }
}
