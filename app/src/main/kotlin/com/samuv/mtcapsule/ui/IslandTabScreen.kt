package com.samuv.mtcapsule.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.ServiceStatus
import com.samuv.mtcapsule.overlay.DynamicCapsuleOverlay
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
import com.samuv.mtcapsule.ui.theme.LocalHigPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IslandTabScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    status: ServiceStatus,
    cutoutMetrics: CutoutMetrics,
    onOpenPermissions: () -> Unit,
    onOpenLookFit: () -> Unit,
) {
    val hig = LocalHigPalette.current
    val pinnedNote by CapsuleHub.pinnedNote.collectAsStateWithLifecycle()
    var showNoteDialog by remember { mutableStateOf(false) }

    val setupReady = status.accessibilityEnabled && status.notificationAccessEnabled

    HigPage(
        title = "Island",
        innerPadding = innerPadding,
    ) {
        item(key = "live_preview", contentType = "preview") {
            LiveIslandPreviewBanner(
                settings = settings,
                cutoutMetrics = cutoutMetrics,
            )
            Spacer(Modifier.height(6.dp))
        }

        item(key = "status_card", contentType = "group") {
            HigSectionHeader(
                title = "Status",
                actionLabel = "Look & fit",
                onAction = onOpenLookFit,
            )
            HigGroupedCard {
                if (!setupReady) {
                    val missing = buildList {
                        if (!status.accessibilityEnabled) add("Accessibility service")
                        if (!status.notificationAccessEnabled) add("Notification access")
                    }.joinToString(" & ")
                    HigNavRow(
                        title = "Finish setup",
                        subtitle = "$missing off — tap for quick setup & restricted unlock",
                        icon = Icons.Rounded.WarningAmber,
                        tileColor = HigTileColor.Orange,
                        onClick = onOpenPermissions,
                    )
                } else {
                    HigSwitchRow(
                        title = "Dynamic Island",
                        subtitle = if (settings.capsuleEnabled) {
                            "Swipe up to tuck · Long-press empty hole for tools"
                        } else {
                            "Paused. Turn on here or from Quick Settings"
                        },
                        checked = settings.capsuleEnabled,
                        onCheckedChange = { enabled ->
                            CapsuleHub.updateSettings { it.copy(capsuleEnabled = enabled) }
                        },
                        leading = {
                            HigTileIcon(Icons.Rounded.PowerSettingsNew, HigTileColor.Black)
                        },
                    )
                }
            }
        }

        item(key = "tools_card", contentType = "group") {
            HigSectionHeader(title = "Tools & Pinned Note")
            HigGroupedCard {
                HigNavRow(
                    title = "Open Quick Sliders",
                    subtitle = "Brightness, media volume, ringer & torch",
                    icon = Icons.Rounded.Tune,
                    tileColor = HigTileColor.Indigo,
                    onClick = { CapsuleHub.openSlidersCard() },
                )
                HigDivider()
                HigNavRow(
                    title = "Open Pinned Apps",
                    subtitle = "Launch favorite apps straight from the island",
                    icon = Icons.Rounded.Apps,
                    tileColor = HigTileColor.Blue,
                    onClick = { CapsuleHub.openShortcutsCard() },
                )
                HigDivider()
                HigNavRow(
                    title = "Pinned Note",
                    value = pinnedNote.ifBlank { "None" },
                    icon = Icons.Rounded.EditNote,
                    tileColor = HigTileColor.Yellow,
                    onClick = { showNoteDialog = true },
                )
            }
            HigSectionFooter("Customize shortcuts and blocked apps under the Cards tab.")
        }

        item(key = "try_it", contentType = "group") {
            HigSectionHeader(title = "Try It Live")
            HigGroupedCard {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TryItPill("Media") { CapsuleHub.triggerDemoCard(CardKind.MEDIA) }
                    TryItPill("Call") { CapsuleHub.triggerDemoCard(CardKind.CALL) }
                    TryItPill("Navigation") { CapsuleHub.triggerDemoCard(CardKind.NAVIGATION) }
                    TryItPill("30s Timer") { CapsuleHub.triggerDemoCard(CardKind.TIMER) }
                    TryItPill("Download") { CapsuleHub.triggerDemoCard(CardKind.PROGRESS) }
                    TryItPill("Message") { CapsuleHub.triggerDemoCard(CardKind.NOTIFICATION) }
                    TryItPill("Charging Ring", icon = Icons.Rounded.BatteryChargingFull) {
                        CapsuleHub.emitEvent(
                            kind = EventKind.CHARGING,
                            title = "Charging",
                            detail = "86%",
                            accentArgb = 0xFF30D158,
                            durationMs = 3200L,
                            progressPercent = 86,
                        )
                    }
                    TryItPill("3 At Once", icon = Icons.Rounded.Layers) {
                        CapsuleHub.triggerThreeAtOnceDemo()
                    }
                    TryItPill("Flashlight") { CapsuleHub.triggerDemoCard(CardKind.FLASHLIGHT) }
                    TryItPill("Clear", icon = Icons.Rounded.ClearAll, destructive = true) {
                        CapsuleHub.clearDemoCards()
                    }
                }
            }
            HigSectionFooter(
                when {
                    !status.accessibilityEnabled -> "Enable Accessibility Service above to project these at the top of your screen."
                    !settings.capsuleEnabled -> "Turn on Dynamic Island above to see the overlay at the camera cutout."
                    else -> "Look at the camera cutout above, or tap the preview wallpaper at the top of this page."
                },
            )
        }
    }

    if (showNoteDialog) {
        var noteDraft by remember(pinnedNote) { mutableStateOf(pinnedNote) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Pin Note to Island") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("e.g. Gate B12 · Boarding 18:40") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        CapsuleHub.setPinnedNote(noteDraft)
                        showNoteDialog = false
                    },
                ) { Text("Pin") }
            },
            dismissButton = {
                Row {
                    if (pinnedNote.isNotBlank()) {
                        TextButton(
                            onClick = {
                                CapsuleHub.setPinnedNote("")
                                showNoteDialog = false
                            },
                        ) { Text("Unpin", color = hig.red) }
                    }
                    TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
fun LiveIslandPreviewBanner(
    settings: CapsuleSettings,
    cutoutMetrics: CutoutMetrics,
) {
    val activeCard by CapsuleHub.activeCard.collectAsStateWithLifecycle()
    val orderedCards by CapsuleHub.orderedCards.collectAsStateWithLifecycle()
    val transientEvent by CapsuleHub.transientEvent.collectAsStateWithLifecycle()
    val displayState by CapsuleHub.displayState.collectAsStateWithLifecycle()
    val isTucked by CapsuleHub.isTucked.collectAsStateWithLifecycle()

    val wallpaperBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF3A2F7A),
                Color(0xFF1B4A8C),
                Color(0xFF0F7C8C),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(wallpaperBrush)
            .padding(top = 12.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (settings.capsuleEnabled) {
                DynamicCapsuleOverlay(
                    settings = settings,
                    displayState = displayState,
                    activeCard = activeCard,
                    orderedCards = orderedCards,
                    transientEvent = transientEvent,
                    cutoutMetrics = cutoutMetrics,
                    isTucked = isTucked && activeCard != null,
                    isOverlayWindow = false,
                )
                if (displayState != CapsuleDisplayState.EXPANDED) {
                    // Simulated front-facing camera aperture for accurate Idle/Compact visual check
                    Box(
                        modifier = Modifier
                            .padding(top = ((settings.miniHeightDp - 16f) / 2f).coerceAtLeast(3f).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF040406))
                            .border(0.75.dp, Color(0xFF1F222A), CircleShape),
                    )
                }
            } else {
                Text(
                    text = "Dynamic Island Off",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PreviewChip(
                label = when (displayState) {
                    CapsuleDisplayState.COLLAPSED -> if (isTucked) "Tucked" else "Idle"
                    CapsuleDisplayState.MINI -> "Compact"
                    CapsuleDisplayState.EXPANDED -> "Expanded"
                },
                active = true,
                onClick = { CapsuleHub.toggleExpand() },
            )
            PreviewChip(
                label = if (displayState == CapsuleDisplayState.MINI) "Tuck" else "Media",
                active = false,
                onClick = {
                    if (displayState == CapsuleDisplayState.MINI) {
                        CapsuleHub.tuckMiniPill()
                    } else {
                        CapsuleHub.triggerDemoCard(CardKind.MEDIA)
                    }
                },
            )
            if (orderedCards.size > 1) {
                PreviewChip(
                    label = "Next (${orderedCards.size})",
                    active = false,
                    onClick = { CapsuleHub.switchNextCard() },
                )
            }
        }
    }
}

@Composable
private fun PreviewChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (active) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f),
        contentColor = Color.White,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun TryItPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val hig = LocalHigPalette.current
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (destructive) hig.red.copy(alpha = 0.14f) else hig.fill,
        contentColor = if (destructive) hig.red else hig.label,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.width(15.dp).height(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
