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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.BounceIntensity
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.ThemeMode
import com.samuv.mtcapsule.util.DisplayRefreshHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    innerPadding: PaddingValues,
    settings: CapsuleSettings,
    cutoutMetrics: CutoutMetrics,
) {
    val context = LocalContext.current
    val peakMode = DisplayRefreshHelper.resolvePeakMode(context)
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
        item(key = "cutout_card", contentType = "section") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Realme GT Neo 3 Camera Cutout Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (cutoutMetrics.detected) {
                            "Detected top punch-hole: ${cutoutMetrics.widthPx}×${cutoutMetrics.heightPx} px at y=${cutoutMetrics.topPx} px"
                        } else {
                            "Using centered top punch-hole defaults (enable Accessibility to auto-read hardware cutout)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Auto-align to camera cutout", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.autoDetectCutout,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(autoDetectCutout = checked) }
                            },
                        )
                    }

                    Text("Capsule Mode", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CapsuleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.capsuleMode == mode,
                                onClick = { CapsuleHub.updateSettings { it.copy(capsuleMode = mode) } },
                                label = { Text(mode.label) },
                            )
                        }
                    }

                    LabeledSlider(
                        label = "Horizontal Offset (X)",
                        valueText = "${settings.offsetXDp.roundToInt()} dp",
                        value = settings.offsetXDp,
                        range = -60f..60f,
                        onValueChange = { x -> CapsuleHub.updateSettings { it.copy(offsetXDp = x) } },
                    )
                    LabeledSlider(
                        label = "Vertical Offset (Y)",
                        valueText = "${settings.offsetYDp.roundToInt()} dp",
                        value = settings.offsetYDp,
                        range = 0f..40f,
                        onValueChange = { y -> CapsuleHub.updateSettings { it.copy(offsetYDp = y) } },
                    )
                    LabeledSlider(
                        label = "Mini Capsule Width",
                        valueText = "${settings.miniWidthDp.roundToInt()} dp",
                        value = settings.miniWidthDp,
                        range = 140f..280f,
                        onValueChange = { w -> CapsuleHub.updateSettings { it.copy(miniWidthDp = w) } },
                    )
                    LabeledSlider(
                        label = "Mini Pill Height",
                        valueText = "${settings.miniHeightDp.roundToInt()} dp",
                        value = settings.miniHeightDp,
                        range = 26f..38f,
                        onValueChange = { h -> CapsuleHub.updateSettings { it.copy(miniHeightDp = h) } },
                    )
                    LabeledSlider(
                        label = "Expanded Card Width",
                        valueText = "${settings.expandedWidthDp.roundToInt()} dp",
                        value = settings.expandedWidthDp,
                        range = 280f..390f,
                        onValueChange = { w -> CapsuleHub.updateSettings { it.copy(expandedWidthDp = w) } },
                    )
                    LabeledSlider(
                        label = "Corner Radius",
                        valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                        value = settings.cornerRadiusDp,
                        range = 14f..40f,
                        onValueChange = { r -> CapsuleHub.updateSettings { it.copy(cornerRadiusDp = r) } },
                    )

                    OutlinedButton(
                        onClick = {
                            CapsuleHub.updateSettings {
                                it.copy(
                                    autoDetectCutout = true,
                                    offsetXDp = 0f,
                                    offsetYDp = 0f,
                                    miniWidthDp = 180f,
                                    miniHeightDp = 30f,
                                    expandedWidthDp = 348f,
                                    cornerRadiusDp = 34f,
                                )
                            }
                        },
                    ) {
                        Text("Reset Cutout Profile")
                    }
                }
            }
        }

        item(key = "idle_style_card", contentType = "section") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Collapsed Style & Motion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollapsedStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.collapsedStyle == style,
                                onClick = { CapsuleHub.updateSettings { it.copy(collapsedStyle = style) } },
                                label = { Text(style.label) },
                            )
                        }
                    }

                    Text("Spring Bounce", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BounceIntensity.entries.forEach { bounce ->
                            FilterChip(
                                selected = settings.bounceIntensity == bounce,
                                onClick = { CapsuleHub.updateSettings { it.copy(bounceIntensity = bounce) } },
                                label = { Text(bounce.label) },
                            )
                        }
                    }

                    LabeledSlider(
                        label = "Animation Speed",
                        valueText = "${"%.2fx".format(settings.animationSpeed)}",
                        value = settings.animationSpeed,
                        range = 0.7f..1.7f,
                        onValueChange = { s -> CapsuleHub.updateSettings { it.copy(animationSpeed = s) } },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("High Refresh Rate (${peakMode.refreshRateHz.roundToInt()} Hz)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Locks app scrolling and active notch animations to peak panel rate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.highRefreshRate120Hz,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(highRefreshRate120Hz = checked) }
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Haptic feedback on gestures", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(hapticsEnabled = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Neon glow border", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.neonBorderEnabled,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(neonBorderEnabled = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Spinning vinyl album cover", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.rotateAlbumCover,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(rotateAlbumCover = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Reduced motion (battery saver)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.reducedMotionMode,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(reducedMotionMode = checked) }
                            },
                        )
                    }
                }
            }
        }

        item(key = "visibility_card", contentType = "section") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Smart Visibility & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hide in landscape / fullscreen", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.hideInLandscape,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(hideInLandscape = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hide completely on lock screen", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.hideOnLockScreen,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(hideOnLockScreen = checked) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mask message content while locked", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.hideMessageContentOnLockScreen,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(hideMessageContentOnLockScreen = checked) }
                            },
                        )
                    }
                }
            }
        }

        item(key = "theme_card", contentType = "section") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Material You & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { CapsuleHub.updateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use Monet wallpaper colors", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.useMonetColors,
                            onCheckedChange = { checked ->
                                CapsuleHub.updateSettings { it.copy(useMonetColors = checked) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}
